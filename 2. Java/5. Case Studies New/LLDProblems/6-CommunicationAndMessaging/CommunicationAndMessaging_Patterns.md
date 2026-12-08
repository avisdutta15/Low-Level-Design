# Communication & Messaging -- Interview Revision Notes

Quick-reference patterns, approaches, and concurrency techniques extracted from:
NotificationSystem (V1/V2/V3), PubSubSystem (V1/V2/V3), ChatApplication (V1/V2).

---

## Table of Contents

- [1. Three Problems, Three Routing Models](#1-three-problems-three-routing-models)
- [2. Push vs Pull Delivery](#2-push-vs-pull-delivery)
- [3. Factory Pattern -- Channel Creation](#3-factory-pattern----channel-creation)
- [4. Strategy Pattern -- Retry Policies](#4-strategy-pattern----retry-policies)
- [5. Log-Based Consumption (Kafka-Inspired)](#5-log-based-consumption-kafka-inspired)
- [6. Offset Management](#6-offset-management)
- [7. Filtering and ACK/Retry](#7-filtering-and-ackretry)
- [8. Chat -- Abstract Base with Concrete Types](#8-chat----abstract-base-with-concrete-types)
- [9. Immutable Messages -- The Universal Rule](#9-immutable-messages----the-universal-rule)
- [10. Concurrency Patterns](#10-concurrency-patterns)
- [11. Observer List Safety -- CopyOnWriteArraySet / ImmutableHashSet](#11-observer-list-safety----copyonwritearrayset--immutablehashset)
- [12. ReadWriteLock -- Concurrent Reads](#12-readwritelock----concurrent-reads)
- [13. Version Progression Pattern](#13-version-progression-pattern)
- [14. Cross-Problem Comparison Matrix](#14-cross-problem-comparison-matrix)
- [15. Interview Approach (5-minute plan)](#15-interview-approach-5-minute-plan)

---

## 1. Three Problems, Three Routing Models

```
Notification:  userId -> channels (Email, SMS, Push)
               Per-user, per-channel. No topics. Dispatcher routes based on preferences.

PubSub:        topicName -> all subscribers
               Topic-based broadcast. Publisher doesn't know subscribers.

Chat:          chatId -> participants
               Per-chat (1:1 or group). Direct user-to-user delivery via callbacks.
```

| Aspect | Notification | PubSub | Chat |
|--------|-------------|--------|------|
| Routing key | userId | topicName | chatId |
| Audience | User's active channels | All topic subscribers | Chat participants |
| Who decides targets? | User preferences | Subscription registry | Chat membership |
| Message history? | No (fire-and-forget) | V2+ (append-only log) | Yes (append-only list) |

---

## 2. Push vs Pull Delivery

### Push (Notification, Chat, PubSub V1)

```java
// PubSub V1 -- immediate delivery to all subscribers
public void publish(Message message) {
    for (Subscriber sub : subscribers) {   // snapshot-safe iteration
        sub.onMessage(message);            // synchronous push
    }
}

// Chat -- immediate delivery to all participants
public void sendMessage(User sender, String content) {
    Message message = new Message(sender.getId(), content);
    synchronized (lock) { history.add(message); }
    for (User participant : participants) {
        participant.onMessageReceived(chatId, message);
    }
}
```

**Pros:** Simple, real-time. **Cons:** Slow subscriber blocks others, no replay.

### Pull (PubSub V2+)

```java
// PubSub V2 -- publisher just appends, subscriber polls
public void publish(String topicName, Message message) {
    getTopic(topicName).append(message);   // just store, no delivery
}

public void poll(String topicName, Subscriber subscriber) {
    int offset = offsets.get(subscriber).get(topicName);
    var result = getTopic(topicName).read(offset);  // read from offset
    subscriber.onMessages(result.messages());       // deliver batch
    offsets.get(subscriber).put(topicName, result.newOffset());
}
```

**Pros:** Decoupled pace, replay, batch processing. **Cons:** More complex, subscriber must poll.

---

## 3. Factory Pattern -- Channel Creation

Used in Notification to create channel instances from an enum:

```java
public class NotificationChannelFactory {
    public static NotificationChannel getChannel(ChannelType type) {
        return switch (type) {
            case EMAIL -> new EmailChannel();
            case SMS   -> new SmsChannel();
            case PUSH  -> new PushChannel();
        };
    }
}

// Dispatcher doesn't know which channel it's using
for (ChannelType type : preference.getActiveChannels()) {
    NotificationChannel channel = NotificationChannelFactory.getChannel(type);
    retryPolicy.execute(() -> channel.send(notification));
}
```

New channel type (WhatsApp, Slack) = new class + one factory case. Zero changes to dispatcher.

---

## 4. Strategy Pattern -- Retry Policies

Used in Notification V2+ -- different retry behavior per channel:

```java
public interface RetryPolicy {
    boolean execute(Supplier<Boolean> action, String context);
}

// Email -- transient failures, back off
public class ExponentialBackoffRetry implements RetryPolicy {
    public boolean execute(Supplier<Boolean> action, String context) {
        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            if (action.get()) return true;
            Thread.sleep(baseDelayMs * (long) Math.pow(2, attempt - 1));
        }
        return false;
    }
}

// Push -- real-time, stale push is worse than no push
public class NoRetryPolicy implements RetryPolicy {
    public boolean execute(Supplier<Boolean> action, String context) {
        return action.get();  // one shot
    }
}

// Wiring: each channel type gets its own policy
Map<ChannelType, RetryPolicy> policies = Map.of(
    EMAIL, new ExponentialBackoffRetry(4, 50),
    SMS,   new SimpleRetry(3),
    PUSH,  new NoRetryPolicy()
);
```

---

## 5. Log-Based Consumption (Kafka-Inspired)

PubSub V2 replaces push with an append-only log per topic:

```java
public class Topic {
    private final List<Message> log = new ArrayList<>();
    private final Object lock = new Object();

    public void append(Message message) {
        synchronized (lock) { log.add(message); }
    }

    public ReadResult read(int offset) {
        synchronized (lock) {
            List<Message> slice = log.subList(offset, log.size());
            return new ReadResult(new ArrayList<>(slice), log.size());
        }
    }
}
```

**Key insight:** The list index IS the offset. `read(3)` returns messages from index 3 onward.

---

## 6. Offset Management

Per-subscriber, per-topic offset tracking:

```java
// Broker tracks: subscriber -> topic -> offset
ConcurrentHashMap<Subscriber, ConcurrentHashMap<String, Integer>> offsets;

// Subscribe: start at offset 0
offsets.computeIfAbsent(subscriber, k -> new ConcurrentHashMap<>())
       .put(topicName, 0);

// Poll: read from offset, advance after delivery
int offset = offsets.get(subscriber).get(topicName);
var result = topic.read(offset);
subscriber.onMessages(result.messages());
offsets.get(subscriber).put(topicName, result.newOffset());

// Replay: reset to 0 (V3)
offsets.get(subscriber).put(topicName, 0);

// Seek: jump to arbitrary position (V3)
offsets.get(subscriber).put(topicName, targetOffset);
```

```
Topic "Sports" log:  [0: "Match started"] [1: "Goal!"] [2: "Half time"] [3: "Full time"]
S1 offset = 3  → next poll returns [3: "Full time"]
S2 offset = 1  → next poll returns [1: "Goal!", 2: "Half time", 3: "Full time"]
Each subscriber moves independently through the same log.
```

---

## 7. Filtering and ACK/Retry

PubSub V3 adds broker-side filtering and delivery guarantees:

```java
// Filter applied at poll time, between read and delivery
var allMessages = topic.read(offset);
var filtered = allMessages.stream()
    .filter(m -> subscriber.getFilter().matches(m))
    .toList();

// Offset advances past ALL messages (including filtered-out)
// Otherwise filtered messages reappear on every poll

// ACK/NACK: subscriber returns boolean
boolean ack = subscriber.onMessages(filtered);
if (ack) {
    offsets.get(subscriber).put(topicName, newOffset);  // advance
} else {
    // Retry up to 3 times, offset stays on failure
    for (int i = 0; i < maxRetries && !ack; i++) {
        ack = subscriber.onMessages(filtered);
    }
    if (ack) offsets.get(subscriber).put(topicName, newOffset);
    // else: offset stays -- re-attempt on next poll
}
```

---

## 8. Chat -- Abstract Base with Concrete Types

```java
public abstract class Chat {
    protected final List<User> participants;    // V1: ArrayList, V2: CopyOnWriteArrayList
    private final List<Message> history;
    private final Object lock;

    // Template method: subclasses define membership, base handles messaging
    public void sendMessage(User sender, String content) {
        if (!participants.contains(sender)) throw ...;
        Message message = new Message(sender.getId(), content);
        synchronized (lock) { history.add(message); }
        for (User p : participants) p.onMessageReceived(chatId, message);
    }
}

public class OneOnOneChat extends Chat {
    // Fixed 2 participants. Deterministic chatId: "dm:alice:bob" (sorted IDs)
}

public class GroupChat extends Chat {
    public void addMember(User user) { participants.add(user); }
    public void removeMember(User user) { participants.remove(user); }
}
```

**Deterministic DM chatId:** Sort the two user IDs → ensures one chat per pair, idempotent creation.

---

## 9. Immutable Messages -- The Universal Rule

All three systems use immutable messages. No setters, no modification after creation:

```java
public class Message {
    private final String id;
    private final String senderId;
    private final String content;
    private final LocalDateTime timestamp;

    public Message(String senderId, String content) {
        this.id = UUID.randomUUID().toString().substring(0, 8);
        this.senderId = senderId;
        this.content = content;
        this.timestamp = LocalDateTime.now();
    }
    // Only getters, no setters
}
```

**Why:** Thread-safe by nature. Can be shared across threads without synchronization. Satisfies "no edit/delete" for chat. Safe for append-only logs (PubSub).

---

## 10. Concurrency Patterns

### ConcurrentHashMap at the registry level (all three)

```java
// Users, topics, chats, preferences -- always ConcurrentHashMap
private final Map<String, User> users = new ConcurrentHashMap<>();
private final Map<String, Chat> chats = new ConcurrentHashMap<>();
private final Map<String, Topic> topics = new ConcurrentHashMap<>();
```

### CopyOnWriteArraySet / ImmutableHashSet for subscriber/participant lists

```java
// Java (PubSub V1): CopyOnWriteArraySet
private final Set<Subscriber> subscribers = new CopyOnWriteArraySet<>();

// Java (Chat V2): CopyOnWriteArrayList / CopyOnWriteArraySet
protected final Set<User> participants = new CopyOnWriteArraySet<>();
```

```csharp
// C# (PubSub V1, Chat V2): ImmutableHashSet + ImmutableInterlocked
private ImmutableHashSet<Subscriber> _subscribers = ImmutableHashSet<Subscriber>.Empty;

public void Subscribe(Subscriber sub) {
    ImmutableInterlocked.Update(ref _subscribers, set => set.Add(sub));
}
```

**Why:** Safe iteration during concurrent add/remove. See section 11.

### synchronized per topic (PubSub V2+)

```java
// Topic's append-only log needs serialized access
public void append(Message message) {
    synchronized (lock) { log.add(message); }
}
```

### ReaderWriterLock for history (Chat V2)

```java
// Java: ReentrantReadWriteLock
private final ReadWriteLock historyLock = new ReentrantReadWriteLock();

public List<Message> getHistory() {
    historyLock.readLock().lock();      // multiple readers OK
    try { return new ArrayList<>(history); }
    finally { historyLock.readLock().unlock(); }
}

public void sendMessage(...) {
    historyLock.writeLock().lock();     // exclusive writer
    try { history.add(message); }
    finally { historyLock.writeLock().unlock(); }
}
```

```csharp
// C#: ReaderWriterLockSlim
private readonly ReaderWriterLockSlim _historyLock = new();

_historyLock.EnterReadLock();   // concurrent reads
_historyLock.EnterWriteLock();  // exclusive writes
```

---

## 11. Observer List Safety -- CopyOnWriteArraySet / ImmutableHashSet

The same problem appears in all three systems: someone subscribes/joins while delivery is iterating.

```
Thread A: delivering messages -- iterating subscriber list
Thread B: new subscriber joins -- adds to subscriber list
Plain ArrayList/HashSet → ConcurrentModificationException
```

**Java -- CopyOnWriteArraySet:**
- Writes copy the internal array atomically
- Iterators work on a snapshot at time of iteration
- Thread B's add creates a new array; Thread A's iterator still walks the old one
- Perfect for rare writes (subscribe) + frequent reads (delivery)

**C# -- ImmutableHashSet + ImmutableInterlocked.Update:**
```csharp
private ImmutableHashSet<User> _participants = ImmutableHashSet<User>.Empty;

public void AddMember(User user) {
    ImmutableInterlocked.Update(ref _participants, set => set.Add(user));
}

public void SendMessage(User sender, string content) {
    var snapshot = _participants;  // immutable -- safe to iterate
    foreach (var p in snapshot) p.OnMessageReceived(chatId, message);
}
```
- Atomic reference swap. Old set untouched during iteration.

---

## 12. ReadWriteLock -- Concurrent Reads

Chat V2 upgrades from `synchronized` to `ReadWriteLock` for history:

```
synchronized (V1):
  getHistory() → takes lock → blocks other readers AND writers
  sendMessage() → takes lock → blocks everyone

ReadWriteLock (V2):
  getHistory() → read lock → allows OTHER readers concurrently
  sendMessage() → write lock → exclusive, blocks readers and writers

10 users calling getHistory() at once:
  V1: serial (one at a time)
  V2: parallel (all 10 read concurrently)
```

**When to use:** Read-heavy workloads where multiple threads need concurrent reads but writes are infrequent. Chat history is a perfect example — many reads, few writes.

---

## 13. Version Progression Pattern

All three problems follow the same theme:

```
V1: Basic working pipeline (push, synchronous, no storage)
V2: Address the main architectural limitation
    - PubSub: push → pull (log-based, offsets, replay)
    - Chat: thread-safe (ImmutableHashSet, ReaderWriterLock)
    - Notification: hardcoded retry → Strategy Pattern
V3: Layer features on top of V2 architecture
    - PubSub: filtering, ACK/retry, seek
    - Notification: templates, opt-out
    - Chat: (no V3)
```

---

## 14. Cross-Problem Comparison Matrix

```
                        Notification    PubSub-V1    PubSub-V3    Chat-V1    Chat-V2
Routing                 per-user        per-topic    per-topic    per-chat   per-chat
Delivery                push            push         pull         push       push
History                 no              no           yes (log)    yes        yes
Retry                   V1+(hardcoded)  no           V3(ACK)      no         no
Filtering               no              no           V3(keyword)  no         no
Templates               V3              no           no           no         no
User Preferences        yes             no           no           no         no
Factory Pattern         yes             no           no           no         no
Strategy Pattern        V2+(retry)      no           V3(filter)   no         no
Singleton               implied         yes          yes          no         no
ConcurrentHashMap       yes             yes          yes          yes        yes
CopyOnWriteArraySet     no              yes          no           no         yes
ImmutableHashSet(C#)    no              yes          yes          no         yes
ReaderWriterLock        no              no           no           no         yes
synchronized per entity no              no           yes          yes        no
```

---

## 15. Interview Approach (5-minute plan)

```
1. Clarify the system type:
   - "Send notifications to users" → Notification System (per-user, multi-channel)
   - "Publish to topics, subscribers consume" → PubSub (topic-based broadcast)
   - "Users chat 1:1 and in groups" → Chat (per-chat, direct delivery)

2. Draw the core entities:
   - Notification: Notification, Channel, Preference, Dispatcher, Factory
   - PubSub: Message, Topic, Subscriber, Broker, Publisher
   - Chat: Message, User, Chat (abstract), OneOnOneChat, GroupChat, ChatService

3. Start with V1 (push, synchronous):
   - Notification: Factory creates channels, dispatcher loops and sends
   - PubSub: Topic iterates subscribers, calls onMessage()
   - Chat: Chat creates message, appends to history, delivers to participants

4. Identify V1 limitations:
   - "What if a channel keeps failing?" → Strategy for retry (Notification V2)
   - "What if a subscriber is slow?" → Pull model with offsets (PubSub V2)
   - "What about concurrent add + iteration?" → CopyOnWriteArraySet (Chat V2)

5. Add concurrency:
   - ConcurrentHashMap for registries
   - CopyOnWriteArraySet / ImmutableHashSet for subscriber/participant lists
   - synchronized per topic or ReadWriteLock for history
   - Immutable messages (no synchronization needed)

6. Mention V3 evolution:
   - PubSub: "Add broker-side filtering, ACK/retry, replay/seek"
   - Notification: "Add templates with placeholders, user opt-out"
```

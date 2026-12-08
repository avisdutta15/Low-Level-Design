# Social Network — LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Domain Notes](#2-domain-notes)
- [3. Requirements](#3-requirements)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Feed — Push vs Pull vs Hybrid](#6-feed--push-vs-pull-vs-hybrid)
- [7. Feed Strategy](#7-feed-strategy)
- [8. Observer](#8-observer)
- [9. Interaction Flows](#9-interaction-flows)
- [10. Design Patterns](#10-design-patterns)
- [11. Concurrency](#11-concurrency)
- [12. Scaling Thought Process](#12-scaling-thought-process)
- [13. Quick Reference — Interview Flow](#13-quick-reference--interview-flow)
- [14. Comparison with Previous Systems](#14-comparison-with-previous-systems)

---

## 1. Problem Statement

Design a social network (Facebook/Twitter/Instagram) with user profiles, connections (follow/friend), posts with visibility controls, likes, comments, a news feed with pluggable ranking strategies, and push-based feed generation — with discussion of scaling approaches (push vs pull vs hybrid).

---

## 2. Domain Notes

```
A SocialNetwork manages Users, their Connections, Posts, and Feeds.
A User has a profile, following/followers sets, posts, and a feedInbox.
Connections can be:
  - Unidirectional (follow): A follows B → A sees B's posts, B doesn't see A's
  - Bidirectional (friend): addFriend = mutual follow → both see each other's posts

A Post has content, author, timestamp, visibility, likes (Set — no duplicates), and comments.
Visibility: PUBLIC (anyone), FRIENDS_ONLY (mutual followers), PRIVATE (only author).
A Comment is a simplified Post attached to a parent Post.
A Like is a userId in a Set on the Post — Set prevents duplicates automatically.

Feed Generation — PUSH model (fan-out on write):
  When a user creates a post → push to every follower's feedInbox.
  canView() filters by visibility during push AND on feed read (re-check, connections may change).
  FeedInbox has a max size (200) — oldest posts trimmed.

FeedStrategy is pluggable:
  ChronologicalFeed: sort by timestamp (newest first)
  RankedFeed: sort by engagement score (likes×2 + comments×3)

Observer: push notifications on follow, new post, like, comment.
```

---

## 3. Requirements

### Functional
1. Register users with profile (name, bio)
2. Follow/unfollow (unidirectional), friend/unfriend (bidirectional)
3. Create posts with visibility (PUBLIC, FRIENDS_ONLY, PRIVATE)
4. Like/unlike posts (no duplicate likes)
5. Comment on posts
6. News feed — see posts from people you follow
7. Pluggable feed ranking (chronological, engagement-based)
8. Push notifications on follow, new post, like, comment
9. View user profile (posts, follower/following count)

### Non-Functional
1. Thread-safe: concurrent likes, follows, posts
2. Feed generation doesn't block post creation
3. Extensible: new feed strategies, visibility types, notification channels
4. Inbox size limited to prevent unbounded memory growth

---

## 4. Core Entities (Top-Down)

```
SocialNetwork (orchestrator)
  ├── Map<String, User> users
  ├── Map<String, Post> allPosts
  ├── List<SocialObserver> observers
  ├── FeedStrategy (pluggable)
  │
  ├── User (id, name, bio)
  │     ├── Set<String> following      (who I follow)
  │     ├── Set<String> followers      (who follows me)
  │     ├── List<Post> posts           (my posts)
  │     └── List<Post> feedInbox       (pushed posts — PUSH model, max 200)
  │
  ├── Post (id, author, content, timestamp, visibility, likes, comments)
  │     └── List<Comment> comments
  │
  └── Comment (id, author, content, timestamp)
```

---

## 5. Entity Details

### SocialNetwork

| Field/Method | Description |
|---|---|
| `registerUser(User)` | Add user |
| `follow(userId, targetId)` | A follows B: A.following + B.followers |
| `unfollow(userId, targetId)` | Reverse of follow |
| `addFriend(userId, targetId)` | Mutual follow (bidirectional) |
| `removeFriend(userId, targetId)` | Mutual unfollow |
| `createPost(userId, content, visibility) → Post` | Create + PUSH to followers' inboxes |
| `likePost(userId, postId)` | Set.add — no duplicate likes |
| `commentOnPost(userId, postId, text) → Comment` | Add comment to post |
| `getFeed(userId, count) → List<Post>` | Read inbox → filter visibility → apply FeedStrategy |
| `getProfile(userId) → User` | View profile |

### User

| Field/Method | Description |
|---|---|
| `String id, name, bio` | Profile |
| `Set<String> following` | ConcurrentHashMap.newKeySet() — who I follow |
| `Set<String> followers` | ConcurrentHashMap.newKeySet() — who follows me |
| `List<Post> posts` | CopyOnWriteArrayList — my posts |
| `List<Post> feedInbox` | CopyOnWriteArrayList — PUSH inbox, max 200 |
| `isFollowing(userId) → boolean` | Check if I follow someone |
| `isFriend(userId) → boolean` | Both follow each other (mutual) |
| `addToInbox(Post)` | Push to front, trim to max size |

### Post

| Field/Method | Description |
|---|---|
| `String id` | UUID |
| `User author` | Who posted |
| `String content` | Text |
| `LocalDateTime timestamp` | When |
| `Visibility visibility` | PUBLIC, FRIENDS_ONLY, PRIVATE |
| `Set<String> likes` | ConcurrentHashMap.newKeySet() — no duplicates |
| `List<Comment> comments` | CopyOnWriteArrayList |
| `like(userId)` | Set.add — idempotent |
| `getLikeCount() → int` | likes.size() |

### Comment

| Field/Method | Description |
|---|---|
| `String id, User author, String content, LocalDateTime timestamp` | Attached to a Post |

### Visibility (enum)

```
PUBLIC        — anyone can see
FRIENDS_ONLY  — only mutual followers (isFriend) can see
PRIVATE       — only the author can see
```

---

## 6. Feed — Push vs Pull vs Hybrid

### PUSH Model (Fan-out on write) — implemented

```
When user creates a post:
  for each follower:
    if canView(follower, post) → follower.feedInbox.add(post)

When user reads feed:
  return feedInbox → re-filter visibility → apply strategy
```

Pros: Fast read (inbox is pre-computed). Simple.
Cons: Write amplification (celebrity with 10M followers → 10M inbox writes).

### PULL Model (Fan-out on read) — not implemented, described

```
When user reads feed:
  for each person I follow:
    fetch their recent posts
  merge + sort → return top N
```

Pros: No write amplification.
Cons: Slow read (must query all following), repeated computation.

### HYBRID Model — described for scaling discussion

```
On post creation:
  if author.followers.size() <= CELEBRITY_THRESHOLD (e.g., 10000) → PUSH
  else → skip (celebrity, too expensive to push)

On feed read:
  Start with feedInbox (pushed posts from regular users)
  PULL recent posts from celebrities I follow
  Merge + rank → return
```

Best of both — used by Twitter/Instagram at scale.

---

## 7. Feed Strategy

```
FeedStrategy (interface)
├── List<Post> generate(List<Post> candidates, int count)
│
├── ChronologicalFeed    — sort by timestamp desc, return top N
├── RankedFeed           — score = likes×2 + comments×3, sort by score desc
```

```java
// Chronological
candidates.sort((a, b) -> b.getTimestamp().compareTo(a.getTimestamp()));

// Ranked
int scoreA = a.getLikeCount() * 2 + a.getComments().size() * 3;
int scoreB = b.getLikeCount() * 2 + b.getComments().size() * 3;
```

Pluggable — swap at network creation time. Add new strategies (time-decay, friend-priority) without modifying existing code.

---

## 8. Observer

```
SocialObserver (interface)
├── onEvent(SocialNotification)

SocialNotification
├── SocialEvent event        — NEW_POST, NEW_FOLLOWER, POST_LIKED, POST_COMMENTED
├── String targetUserId      — who gets notified
├── String message

Concrete:
├── PushNotificationObserver — prints push notifications

Fires on:
├── follow → NEW_FOLLOWER to target
├── createPost → NEW_POST to each follower
├── like → POST_LIKED to post author
├── comment → POST_COMMENTED to post author
```

---

## 9. Interaction Flows

### Follow / Friend

```
follow(A, B):
  A.following.add(B)
  B.followers.add(A)
  notify(B, NEW_FOLLOWER, "A started following you")

addFriend(A, B):
  follow(A, B) + follow(B, A)  // mutual

unfollow(A, B):
  A.following.remove(B)
  B.followers.remove(A)
```

### Create Post (PUSH fan-out)

```
createPost(userId, content, visibility):
  1. Create Post(author, content, visibility, timestamp)
  2. author.posts.add(post)
  3. allPosts.put(post.id, post)
  4. Fan-out to followers:
     for each followerId in author.followers:
       if canView(follower, post) → follower.addToInbox(post)
  5. Notify followers: NEW_POST
  6. Return post
```

### Visibility Check

```
canView(viewer, post):
  PUBLIC        → true
  PRIVATE       → viewer.id == author.id
  FRIENDS_ONLY  → viewer.isFollowing(author) && author.isFollowing(viewer)
```

### Like / Comment

```
likePost(userId, postId):
  post.likes.add(userId)   // Set — idempotent, no duplicates
  notify(author, POST_LIKED)

commentOnPost(userId, postId, text):
  comment = new Comment(user, text)
  post.comments.add(comment)
  notify(author, POST_COMMENTED)
```

### Get Feed

```
getFeed(userId, count):
  1. Get user.feedInbox (pre-computed via PUSH)
  2. Re-filter by visibility (connections may have changed since push)
  3. feedStrategy.generate(filtered, count)
  4. Return sorted list
```

### Unfollow — stops new posts

```
After unfollow(Bob, Alice):
  - Alice's new posts won't be pushed to Bob's inbox
  - Bob's existing inbox still has old posts (stale but acceptable)
  - getFeed re-filters visibility → if needed, old posts are excluded
```

---

## 10. Design Patterns

| Pattern | Where | Why |
|---------|-------|-----|
| **Strategy** | FeedStrategy (chronological, ranked) | Pluggable feed algorithm |
| **Observer** | SocialObserver — follow/like/comment notifications | Decouple notifications from core |
| **Push model** | Fan-out on write to feedInbox | Pre-computed feed, fast reads |

---

## 11. Concurrency

| Component | Mechanism | Why |
|---|---|---|
| `User.following, followers` | `ConcurrentHashMap.newKeySet()` | Thread-safe add/remove |
| `User.posts` | `CopyOnWriteArrayList` | Rare writes, frequent reads |
| `User.feedInbox` | `CopyOnWriteArrayList` | Push writes, feed reads |
| `Post.likes` | `ConcurrentHashMap.newKeySet()` | Concurrent likes, no duplicates |
| `Post.comments` | `CopyOnWriteArrayList` | Concurrent comments |
| `users, allPosts` | `ConcurrentHashMap` | Thread-safe |
| `observers` | `CopyOnWriteArrayList` | Safe iteration |

### Fan-out concurrency
```
10 users post simultaneously → 10 fan-outs running in parallel.
Each fan-out writes to different followers' inboxes.
CopyOnWriteArrayList handles concurrent adds to the same inbox.
No cross-user locking needed — each inbox is independent.
```

### Like idempotency
```
post.likes is a Set — calling like("bob") twice has no effect.
Set.add is thread-safe (ConcurrentHashMap.newKeySet).
No explicit duplicate check needed.
```

---

## 12. Scaling Thought Process

### Feed — Push vs Pull vs Hybrid

```
              Push              Pull              Hybrid
Write cost:  O(followers)       O(1)              O(non-celeb followers)
Read cost:   O(1)               O(following)      O(celebrities I follow)
Best for:    Most users         Celebrities       Real-world scale

Celebrity problem:
  10M followers → 10M inbox writes per post
  Solution: don't push for celebrities, pull at read time

Hybrid threshold: followers > 10000 → celebrity → pull at read
```

### Async fan-out

```
Post creation returns immediately.
Fan-out happens in background via queue:
  queue.offer(new FanOutTask(post, followers))
  Worker threads process batches.

In our LLD: synchronous fan-out (simple, interview-appropriate).
Mention async as a scaling improvement.
```

### Inbox size limit

```
User.feedInbox capped at 200 posts.
Oldest posts trimmed on new push.
Older posts → paginate via PULL from authors' post lists.
```

### Data structures at scale

```
In-memory (our LLD):
  User.feedInbox = CopyOnWriteArrayList<Post> (max 200)
  User.following/followers = ConcurrentHashSet

At scale (mention in interview):
  Feed inbox → Redis sorted set (score = timestamp or rank score)
  Posts → distributed store (Cassandra/DynamoDB)
  Fan-out → async message queue (Kafka/SQS)
  Celebrity detection → follower count check before fan-out
  Connections → graph database (Neo4j) or adjacency list
  Feed read → merge inbox (Redis) + celebrity posts (PULL) + rank
```

### Graph storage

```
In-memory: Set<String> following/followers per User
At scale: graph DB for:
  "Who does A follow?" → fast lookup
  "Mutual friends of A and B?" → set intersection
  "Suggested friends?" → friends-of-friends query
```

---

## 13. Quick Reference — Interview Flow

```
1. "Social network: users, connections, posts, feed"
2. Entities: User, Post, Comment, Visibility
3. Connections: follow (unidirectional) + friend (mutual follow)
4. Post: content + visibility (PUBLIC/FRIENDS_ONLY/PRIVATE)
5. canView: PUBLIC=true, PRIVATE=author only, FRIENDS_ONLY=mutual follow
6. Feed — explain Push vs Pull vs Hybrid:
   - Push: fan-out on write → fast read, write amplification
   - Pull: fan-out on read → slow read, no write amplification
   - Hybrid: push for regular users, pull for celebrities
7. Implement Push: post → push to followers' feedInbox (capped at 200)
8. FeedStrategy: chronological (timestamp) vs ranked (likes×2 + comments×3)
9. Like: Set<String> — no duplicates, thread-safe
10. Observer: notify on follow/like/comment
11. Scaling: async fan-out, Redis inbox, Kafka queue, celebrity threshold, graph DB
```

---

## PlantUML Class Diagram

```plantuml
@startuml
skinparam classAttributeIconSize 0

class SocialNetwork {
    - users : ConcurrentHashMap
    - allPosts : ConcurrentHashMap
    - observers : CopyOnWriteArrayList
    - feedStrategy : FeedStrategy
    + follow(userId, targetId)
    + unfollow(userId, targetId)
    + addFriend(userId, targetId)
    + createPost(userId, content, visibility) : Post
    + likePost(userId, postId)
    + commentOnPost(userId, postId, text) : Comment
    + getFeed(userId, count) : List<Post>
}

class User {
    - id : String
    - name : String
    - bio : String
    - following : Set<String>
    - followers : Set<String>
    - posts : List<Post>
    - feedInbox : List<Post>
    + isFollowing(userId) : boolean
    + isFriend(userId) : boolean
    + addToInbox(Post)
}

class Post {
    - id : String
    - author : User
    - content : String
    - timestamp : LocalDateTime
    - visibility : Visibility
    - likes : Set<String>
    - comments : List<Comment>
    + like(userId)
    + unlike(userId)
    + getLikeCount() : int
}

class Comment {
    - id : String
    - author : User
    - content : String
    - timestamp : LocalDateTime
}

interface FeedStrategy {
    + generate(candidates, count) : List<Post>
}
class ChronologicalFeed implements FeedStrategy
class RankedFeed implements FeedStrategy

interface SocialObserver {
    + onEvent(SocialNotification)
}
class PushNotificationObserver implements SocialObserver

class SocialNotification {
    - event : SocialEvent
    - targetUserId : String
    - message : String
}

enum Visibility {
    PUBLIC
    FRIENDS_ONLY
    PRIVATE
}

enum SocialEvent {
    NEW_POST
    NEW_FOLLOWER
    POST_LIKED
    POST_COMMENTED
}

SocialNetwork --> User : manages
SocialNetwork --> Post : tracks
SocialNetwork --> FeedStrategy : uses
SocialNetwork --> SocialObserver : notifies
User --> Post : creates
User --> Post : feedInbox (PUSH)
Post --> Comment : has
Post --> User : author

@enduml
```

---

## 14. Comparison with Previous Systems

| Concept | Source | Social Network |
|---------|--------|----------------|
| Observer | All systems | Follow/like/comment notifications |
| Strategy | Feed (Restaurant: kitchen), Amazon (search) | FeedStrategy (chronological, ranked) |
| Set for uniqueness | Inventory (processed requests) | likes Set — no duplicate likes |
| State machine | Food Delivery, Ride Hailing | N/A (posts don't have lifecycle) |
| Visibility/Access | Meeting Scheduler (room features) | Visibility enum + canView() |
| Fan-out | Ride Hailing V2 (fan-out to drivers) | Fan-out on write to followers' inboxes |
| New concepts | — | Push/Pull/Hybrid feed, engagement ranking, graph (connections), inbox size limit, visibility re-check on read |

### Project Structure
```
_11_SocialNetwork/
├── entities/
│   ├── SocialNetwork.java    (follow, post, like, comment, feed, visibility)
│   ├── User.java             (following/followers sets, posts, feedInbox max 200)
│   ├── Post.java             (likes Set, comments, visibility)
│   └── Comment.java
├── feed/
│   ├── FeedStrategy.java     (interface)
│   ├── ChronologicalFeed.java (sort by timestamp)
│   └── RankedFeed.java       (score = likes×2 + comments×3)
├── observer/
│   ├── SocialObserver.java
│   ├── SocialNotification.java
│   └── PushNotificationObserver.java
├── enums/
│   ├── Visibility.java       (PUBLIC, FRIENDS_ONLY, PRIVATE)
│   └── SocialEvent.java      (NEW_POST, NEW_FOLLOWER, POST_LIKED, POST_COMMENTED)
├── Main.java
└── SocialNetwork_Design.md
```

# Social & Content Platforms -- Interview Revision Notes

Quick-reference patterns, approaches, and concurrency techniques extracted from:
SocialNetwork, Cricinfo, Spotify.

---

## Table of Contents

- [1. Social Graph -- Modeling Connections](#1-social-graph----modeling-connections)
- [2. Feed Generation -- Push vs Pull vs Hybrid](#2-feed-generation----push-vs-pull-vs-hybrid)
- [3. Feed Strategy -- Pluggable Ranking](#3-feed-strategy----pluggable-ranking)
- [4. Visibility Controls](#4-visibility-controls)
- [5. Event Sourcing -- Cricinfo's BallLog](#5-event-sourcing----cricinfos-balllog)
- [6. Single Entry Point -- processEvent()](#6-single-entry-point----processevent)
- [7. Rich Observer -- Multiple Callback Methods](#7-rich-observer----multiple-callback-methods)
- [8. Analytics Aggregation (Spotify)](#8-analytics-aggregation-spotify)
- [9. Set-Based Deduplication](#9-set-based-deduplication)
- [10. Concurrency Toolkit](#10-concurrency-toolkit)
- [11. Cross-Problem Pattern Matrix](#11-cross-problem-pattern-matrix)
- [12. Interview Approach (5-minute plan)](#12-interview-approach-5-minute-plan)

---

## 1. Social Graph -- Modeling Connections

```java
public class User {
    // Two sets per user: who I follow, who follows me
    private final Set<String> following = ConcurrentHashMap.newKeySet();
    private final Set<String> followers = ConcurrentHashMap.newKeySet();

    public boolean isFollowing(String userId) { return following.contains(userId); }
    public boolean isFriend(String userId) {
        return following.contains(userId) && followers.contains(userId); // mutual
    }
}

// Follow (unidirectional): A follows B
user.getFollowing().add(targetId);
target.getFollowers().add(userId);

// Friend (bidirectional): mutual follow
follow(A, B); follow(B, A);
```

Thread-safe via `ConcurrentHashMap.newKeySet()` -- concurrent follow/unfollow without locks.

---

## 2. Feed Generation -- Push vs Pull vs Hybrid

### PUSH (implemented -- fan-out on write)

```java
public Post createPost(String userId, String content, Visibility visibility) {
    Post post = new Post(author, content, visibility);
    author.getPosts().add(post);

    // Fan-out: push to every follower's inbox
    for (String followerId : author.getFollowers()) {
        User follower = users.get(followerId);
        if (canView(follower, post)) {
            follower.addToInbox(post);  // CopyOnWriteArrayList, capped at 200
        }
    }
    return post;
}

// On read: re-filter + apply strategy
public List<Post> getFeed(String userId, int count) {
    List<Post> inbox = user.getFeedInbox();
    List<Post> visible = inbox.stream().filter(p -> canView(user, p)).toList();
    return feedStrategy.generate(visible, count);
}
```

### Trade-offs

```
         Push                Pull               Hybrid
Write:   O(followers)        O(1)               O(non-celeb followers)
Read:    O(1)                O(following)        O(celebrities I follow)
Best:    Most users          Celebrities         Real-world scale

Celebrity problem: 10M followers = 10M inbox writes per post.
Hybrid threshold: followers > 10K -> celebrity -> pull at read time.
```

---

## 3. Feed Strategy -- Pluggable Ranking

```java
public interface FeedStrategy {
    List<Post> generate(List<Post> candidates, int count);
}

// Chronological -- newest first
candidates.sort((a, b) -> b.getTimestamp().compareTo(a.getTimestamp()));

// Ranked -- engagement score
int score = post.getLikeCount() * 2 + post.getComments().size() * 3;
// Sort by score descending, return top N
```

New strategy (time-decay, friend-priority) = new class. Zero changes to existing code.

---

## 4. Visibility Controls

```java
public enum Visibility { PUBLIC, FRIENDS_ONLY, PRIVATE }

public boolean canView(User viewer, Post post) {
    return switch (post.getVisibility()) {
        case PUBLIC -> true;
        case PRIVATE -> viewer.getId().equals(post.getAuthor().getId());
        case FRIENDS_ONLY -> viewer.isFollowing(post.getAuthor().getId())
                          && post.getAuthor().isFollowing(viewer.getId()); // mutual
    };
}
// Checked on PUSH (fan-out) AND on READ (re-filter, connections may have changed)
```

---

## 5. Event Sourcing -- Cricinfo's BallLog

```java
public class Innings {
    private final List<BallEvent> ballLog = new CopyOnWriteArrayList<>();  // source of truth

    public void processEvent(BallEvent event) {
        ballLog.add(event);  // append-only log
        // ... update pre-computed stats from this event
    }
}
// Replaying all events reconstructs the exact match state.
// Pre-computed battingCard/bowlingCard are maintained for fast access but are derivable.
```

**BallEvent** is the atomic command:

```java
// Static factories for clean creation
BallEvent.normal(4, "kohli", "starc")     // 4 runs
BallEvent.wide(0, "rohit", "starc")       // wide, no extra runs
BallEvent.wicket("smith", "bumrah", BOWLED)
```

---

## 6. Single Entry Point -- processEvent()

Cricinfo's core: ALL state changes flow from one method:

```
processEvent(BallEvent):
  NORMAL:   runs += runs, batsman stats, bowler stats, balls++, swap on odd runs
  WIDE:     runs += 1+extra, extras++, bowler stats, balls stays (illegal delivery)
  NO_BALL:  runs += 1+extra, extras++, bowler stats, balls stays
  WICKET:   wickets++, batsman out, bowler wicket (unless RUN_OUT), balls++

  After every ball:
    balls % 6 == 0 -> end of over (swap strike, change bowler)
    wickets >= 10 -> innings complete (all out)
    balls >= totalOvers x 6 -> innings complete (overs done)
    2nd innings && runs >= target -> innings complete (chased)
```

---

## 7. Rich Observer -- Multiple Callback Methods

Cricinfo uses a multi-method observer (vs single `onEvent` in other systems):

```java
public interface MatchObserver {
    void onBallEvent(BallEvent event, Innings innings);  // every ball
    void onWicket(BallEvent event, Innings innings);     // dismissals
    void onOverComplete(Innings innings);                 // end of over
    void onInningsComplete(Innings innings);              // innings done
    void onMatchComplete(Match match);                    // match result
}
```

**Why multi-method?** Different events need different display logic. A scoreboard reacts differently to a wicket vs a normal ball. A single `onEvent(type)` would need a switch/case inside every observer.

---

## 8. Analytics Aggregation (Spotify)

```java
// PlayRecord is the atomic unit (like BallEvent for Cricinfo)
public class PlayRecord {
    String userId, songId;
    LocalDateTime timestamp;
}

// Queries: filter by TimeWindow -> count -> sort -> top N
public List<String> getTopSongs(int n, TimeWindow window) {
    LocalDateTime cutoff = getCutoff(window);
    return records.stream()
        .filter(r -> r.getTimestamp().isAfter(cutoff))
        .collect(Collectors.groupingBy(PlayRecord::getSongId, Collectors.counting()))
        .entrySet().stream()
        .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
        .limit(n)
        .map(Map.Entry::getKey)
        .toList();
}
```

At scale: Redis ZINCRBY per day, ZUNIONSTORE for aggregation.

---

## 9. Set-Based Deduplication

```java
// Likes -- Set guarantees no duplicates
private final Set<String> likes = ConcurrentHashMap.newKeySet();
post.getLikes().add(userId);  // idempotent -- second add is a no-op

// Liked songs (Spotify) -- same pattern
private final Set<String> likedSongs = ConcurrentHashMap.newKeySet();

// Following/Followers -- same Set semantics
private final Set<String> following = ConcurrentHashMap.newKeySet();
```

No explicit duplicate check needed -- `Set.add()` handles it.

---

## 10. Concurrency Toolkit

```
ConcurrentHashMap.newKeySet()  Sets: likes, following, followers, likedSongs
CopyOnWriteArrayList           Posts, feedInbox, comments, ballLog, observers, playRecords
ConcurrentHashMap              Entity maps (users, matches, songs)
synchronized (queueLock)       Spotify play queue (LinkedList shuffle/poll)
No explicit locks              Social graph relies entirely on concurrent data structures
```

---

## 11. Cross-Problem Pattern Matrix

```
                 SocialNetwork   Cricinfo        Spotify
Strategy           Y(feed)        -              -
Observer           Y              Y(5 methods)   -
Event Sourcing     -              Y(ballLog)     -
Command            -              Y(BallEvent)   -
Fan-out/Push       Y              -              -
Set dedup          Y(likes)       -              Y(liked)
Analytics          -              Y(stats)       Y(top-N)
Visibility         Y              -              Y(public playlist)
```

---

## 12. Interview Approach (5-minute plan)

```
1. Identify the domain:
   - "Social network" -> graph (follow/friend), feed (push/pull), posts with visibility
   - "Live scoring" -> event sourcing (ballLog), single processEvent(), rich observer
   - "Music streaming" -> playlists, play queue, analytics (top-N by time window)

2. Draw the entity model:
   - Social: User (following/followers Sets), Post (likes Set, comments), Feed
   - Cricinfo: Match -> Innings -> BallEvent (source of truth), BattingStats, BowlingStats
   - Spotify: User (playlists, queue), Song, Artist, Album, PlayRecord

3. Code the core algorithm:
   - Social: fan-out on createPost + canView() + feedStrategy.generate()
   - Cricinfo: processEvent() with switch on BallType, auto-detect over/innings/match end
   - Spotify: play queue with synchronized LinkedList, analytics via stream group-by

4. Add patterns:
   - "Pluggable feed ranking" -> Strategy (chronological vs ranked)
   - "Live notifications" -> Observer (single or multi-method)
   - "Replay match" -> event sourcing (ballLog is replayable)
   - "No duplicate likes" -> ConcurrentHashMap.newKeySet()

5. Scaling discussion (shows depth):
   - Feed: push for normal users, pull for celebrities, hybrid for production
   - Analytics: Redis ZINCRBY for real-time top-N
   - Inbox size cap (200 posts) to prevent unbounded memory
```

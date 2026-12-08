# Spotify Music Streaming — LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Domain Notes](#2-domain-notes)
- [3. Core Entities](#3-core-entities)
- [4. Analytics](#4-analytics)
- [5. PlantUML Class Diagram](#5-plantuml-class-diagram)
- [6. Interview Flow](#6-interview-flow)

---

## 1. Problem Statement

Design a music streaming service (Spotify) with artists, songs, albums, playlists, play queue, search, and analytics — including global and per-user most played songs across time windows (today, week, month, year), plus genre analytics for recommendations.

---

## 2. Domain Notes

```
A MusicService manages Users, Songs, Artists, Albums, Playlists, and PlayHistory.
A User has liked songs (Set — no duplicates), playlists, and a play queue (LinkedList).
A Song belongs to an Artist and optionally an Album. Has duration and genre.
A Playlist is user-created — ordered list of songs, public or private.

Playback: User plays a song → PlayRecord (userId, songId, timestamp) logged.
PlayRecord is the atomic unit of analytics.

Analytics — two scopes, four time windows:
  Global: "Top 10 most played songs this week across all users"
  Per-user: "Alice's top 5 songs this month"
  Genre: "Alice's top genres this year" (for recommendations)
  Time windows: TODAY, THIS_WEEK, THIS_MONTH, THIS_YEAR
  Implementation: filter PlayRecords by time → count per songId → sort → return.

Search: filter-chain on songs by title, artist name, genre.
Queue: LinkedList per user with synchronized access for poll/shuffle.
```

---

## 3. Core Entities

```
MusicService (orchestrator)
  ├── Map<String, User> users
  ├── Map<String, Song> songs
  ├── Map<String, Artist> artists
  ├── Map<String, Album> albums
  ├── Map<String, Playlist> playlists
  ├── AnalyticsService (PlayRecords, top songs)
  ├── SearchService (filter-chain)
  │
  ├── User (id, name, likedSongs, playlistIds, playQueue)
  ├── Song (id, title, artistId, albumId, duration, genre)
  ├── Artist (id, name, bio, songIds, albumIds)
  ├── Album (id, title, artistId, songIds, releaseYear)
  ├── Playlist (id, name, ownerId, songIds, isPublic)
  ├── PlayRecord (userId, songId, timestamp)
  ├── SongPlayCount (song, count — result)
  └── GenrePlayCount (genre, count — result)
```

---

## 4. Analytics

```
AnalyticsService
├── List<PlayRecord> allRecords (CopyOnWriteArrayList)
├── recordPlay(userId, songId)
├── getTopSongs(TimeWindow, limit) → global top N
├── getTopSongsForUser(userId, TimeWindow, limit) → per-user top N
├── getTopGenresForUser(userId, TimeWindow, limit) → genre ranking

TimeWindow:
  TODAY      → cutoff = today at midnight
  THIS_WEEK  → cutoff = Monday of this week
  THIS_MONTH → cutoff = 1st of this month
  THIS_YEAR  → cutoff = Jan 1 of this year

At scale: pre-aggregated counters via Redis ZINCRBY per day/user.
```

---

## 5. PlantUML Class Diagram

```plantuml
@startuml
skinparam classAttributeIconSize 0

class MusicService {
    - users : ConcurrentHashMap
    - songs : ConcurrentHashMap
    - artists : ConcurrentHashMap
    - albums : ConcurrentHashMap
    - playlists : ConcurrentHashMap
    - analytics : AnalyticsService
    + play(userId, songId)
    + like(userId, songId)
    + addToQueue(userId, songId)
    + playNext(userId)
    + shuffle(userId)
    + createPlaylist(userId, name, isPublic)
    + search(SearchCriteria) : List<Song>
    + getTopSongs(TimeWindow, limit)
    + getTopSongsForUser(userId, TimeWindow, limit)
    + getTopGenresForUser(userId, TimeWindow, limit)
}

class User {
    - id : String
    - name : String
    - likedSongs : Set<String>
    - playlistIds : List<String>
    - playQueue : LinkedList<String>
    - queueLock : Object
    + likeSong(songId)
    + addToQueue(songId)
    + pollQueue() : String
    + shuffleQueue()
}

class Song {
    - id : String
    - title : String
    - artistId : String
    - albumId : String
    - durationSeconds : int
    - genre : String
}

class Artist {
    - id : String
    - name : String
    - bio : String
    - songIds : List<String>
    - albumIds : List<String>
}

class Album {
    - id : String
    - title : String
    - artistId : String
    - songIds : List<String>
    - releaseYear : int
}

class Playlist {
    - id : String
    - name : String
    - ownerId : String
    - songIds : List<String>
    - isPublic : boolean
}

class AnalyticsService {
    - allRecords : CopyOnWriteArrayList
    + recordPlay(userId, songId)
    + getTopSongs(TimeWindow, limit) : List<SongPlayCount>
    + getTopSongsForUser(userId, TimeWindow, limit)
    + getTopGenresForUser(userId, TimeWindow, limit)
}

class PlayRecord {
    - userId : String
    - songId : String
    - timestamp : LocalDateTime
}

class SongPlayCount {
    - song : Song
    - playCount : int
}

class GenrePlayCount {
    - genre : String
    - playCount : int
}

class SearchCriteria {
    - title : String
    - artistName : String
    - genre : String
}

class SearchService {
    + search(songs, artists, criteria) : List<Song>
}

enum TimeWindow {
    TODAY
    THIS_WEEK
    THIS_MONTH
    THIS_YEAR
}

MusicService --> User : manages
MusicService --> Song : catalogs
MusicService --> Artist : catalogs
MusicService --> Album : catalogs
MusicService --> Playlist : manages
MusicService --> AnalyticsService : uses
MusicService --> SearchService : uses
AnalyticsService --> PlayRecord : stores
AnalyticsService --> SongPlayCount : returns
AnalyticsService --> GenrePlayCount : returns
User --> Playlist : creates
Artist --> Song : creates
Album --> Song : contains

@enduml
```

---

## 6. Interview Flow

```
1. "Music streaming: users, songs, artists, playlists, play history, analytics"
2. Entities: MusicService, User, Song, Artist, Album, Playlist, PlayRecord
3. Play → log PlayRecord (userId, songId, timestamp)
4. Queue: addToQueue, playNext (poll), shuffle — synchronized on queue
5. Playlist: create, add/remove songs, public/private
6. Search: filter-chain (title, artist, genre)
7. Analytics:
   - Global: top 10 songs today/week/month/year
   - Per-user: Alice's top 5 songs this month
   - Genre: Alice's top genres → recommendations
   - Implementation: filter records by cutoff → count → sort
8. Time windows: getCutoff(TODAY/WEEK/MONTH/YEAR)
9. Scaling: Redis ZINCRBY per day, ZUNIONSTORE for weekly/monthly
10. Like: Set — no duplicates
```

### Project Structure
```
_12_Spotify/
├── entities/
│   ├── MusicService.java      (orchestrator)
│   ├── User.java              (likedSongs Set, playQueue with lock)
│   ├── Song.java, Artist.java, Album.java
│   └── Playlist.java          (ordered, public/private)
├── analytics/
│   ├── AnalyticsService.java  (recordPlay, getTopSongs, getTopGenres)
│   ├── PlayRecord.java        (userId, songId, timestamp)
│   ├── SongPlayCount.java     (result)
│   └── GenrePlayCount.java    (result)
├── search/
│   ├── SearchCriteria.java
│   └── SearchService.java
├── enums/
│   └── TimeWindow.java
└── Main.java
```

package com.lld.lrucache.v4_thread_safe;

import java.util.HashMap;
import java.util.PriorityQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

// V4: Cache + Eviction + TTL + PQ + Background Thread + ReentrantLock
// Why ReentrantLock (NOT ReadWriteLock)?
//   get() is always a write: touch() updates lastAccessedMs/accessCount, moveToFront() mutates DLL
//   Every operation mutates state > no benefit from read/write separation
// Background sweeper runs purgeExpired() under lock every sweepIntervalMs
public class Cache implements AutoCloseable {
    private final int capacity;
    private final HashMap<Integer, Node> map;
    private final DoublyLinkedList list;
    private final EvictionStrategy strategy;
    private final PriorityQueue<ExpiryEntry> expiryPQ;
    private final ReentrantLock lock;
    private final ScheduledExecutorService sweeper;

    public Cache(int capacity, EvictionStrategy strategy, long sweepIntervalMs) {
        this.capacity = capacity;
        this.map = new HashMap<>();
        this.list = new DoublyLinkedList();
        this.strategy = strategy;
        this.expiryPQ = new PriorityQueue<>((a, b) -> Long.compare(a.expiresAtMs, b.expiresAtMs));
        this.lock = new ReentrantLock();            // single lock -- get() is also a write (touch/moveToFront)
        this.sweeper = Executors.newScheduledThreadPool(1);  // daemon thread for TTL cleanup
        sweeper.scheduleAtFixedRate(() -> sweep(), sweepIntervalMs, sweepIntervalMs, TimeUnit.MILLISECONDS);
    }

    public String get(int key) {
        lock.lock();                                // acquire -- every get mutates state (touch + moveToFront)
        try {
            Node node = map.get(key);
            if (node == null) return null;          // cache miss

            if (node.hasExpired()) {                // lazy TTL check
                map.remove(key);
                list.remove(node);
                strategy.onRemove(key);
                System.out.println("[TTL Purge] key=" + key + " expired (lazy get)");
                return null;
            }

            node.touch();                           // update access metadata
            list.moveToFront(node);                 // promote to MRU
            strategy.onAccess(key);
            return node.value;
        } finally {
            lock.unlock();                          // always release in finally
        }
    }

    public void put(int key, String value, long ttlMs) {
        long expiresAt = (ttlMs <= 0) ? Long.MAX_VALUE : System.currentTimeMillis() + ttlMs;
        lock.lock();
        try {
            Node existing = map.get(key);
            if (existing != null) {                 // update existing entry
                existing.value = value;
                existing.expiresAtMs = expiresAt;   // refresh TTL
                existing.touch();
                list.moveToFront(existing);
                strategy.onAccess(key);
                if (ttlMs > 0) expiryPQ.offer(new ExpiryEntry(key, expiresAt));  // ghost pattern
                return;
            }

            if (map.size() >= capacity) {
                purgeExpired();                     // clean dead weight first
                if (map.size() >= capacity) {       // still full > strategy eviction
                    int victimKey = strategy.selectEviction(list, map);
                    if (victimKey != -1) {
                        Node victim = map.remove(victimKey);
                        if (victim != null) {
                            list.remove(victim);
                            strategy.onRemove(victimKey);
                            System.out.println("[Evict:" + strategy.getClass().getSimpleName() + "] key=" + victimKey);
                        }
                    }
                }
            }

            Node newNode = new Node(key, value, expiresAt);
            map.put(key, newNode);
            list.addFirst(newNode);                 // MRU position
            strategy.onInsert(key);
            if (ttlMs > 0) expiryPQ.offer(new ExpiryEntry(key, expiresAt));
        } finally {
            lock.unlock();
        }
    }

    public void put(int key, String value) {
        put(key, value, 0);
    }

    public String remove(int key) {
        lock.lock();
        try {
            Node node = map.remove(key);
            if (node == null) return null;          // key wasn't in cache
            list.remove(node);                      // unlink from DLL
            strategy.onRemove(key);                 // PQ entry becomes ghost
            return node.value;
        } finally {
            lock.unlock();
        }
    }

    public int size() {
        lock.lock();                                // even size() needs lock -- map mutated by other threads
        try {
            return map.size();
        } finally {
            lock.unlock();
        }
    }

    // PQ-based purge -- handles 4 states: Ghost, Stale, Expired, Alive
    // Must be called under lock
    private void purgeExpired() {
        long now = System.currentTimeMillis();
        while (!expiryPQ.isEmpty()) {
            ExpiryEntry top = expiryPQ.peek();
            Node node = map.get(top.key);

            if (node == null) {
                expiryPQ.poll();                                    // Ghost
            } else if (node.expiresAtMs != top.expiresAtMs) {
                expiryPQ.poll();                                    // Stale
            } else if (top.expiresAtMs < now) {
                expiryPQ.poll();
                map.remove(top.key);
                list.remove(node);
                System.out.println("[TTL Purge] key=" + top.key + " expired (PQ purge)");
            } else {
                break;                                              // Alive
            }
        }
    }

    // Background sweep -- runs periodically under lock, cleans expired entries
    // Without this, expired entries only get cleaned on get() (lazy) or put() (PQ purge)
    // The sweeper ensures dead weight gets cleaned even if no one accesses those keys
    private void sweep() {
        lock.lock();
        try {
            purgeExpired();
        } finally {
            lock.unlock();
        }
    }

    @Override
    public void close() {
        sweeper.shutdownNow();                      // stop background thread on cache close
    }
}

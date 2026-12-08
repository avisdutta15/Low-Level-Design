package com.lld.pubsubsystem.entities;

import com.lld.pubsubsystem.subscriber.Subscriber;

import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

// CopyOnWriteArraySet provides snapshot-safe iteration (like C# ImmutableHashSet).
// Writes (add/remove) copy the underlying array; reads see a consistent snapshot.
public class Topic {

    private final String name;
    private final Set<Subscriber> subscribers = new CopyOnWriteArraySet<>();

    public Topic(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public void subscribe(Subscriber subscriber) {
        subscribers.add(subscriber);
    }

    public void unsubscribe(Subscriber subscriber) {
        subscribers.remove(subscriber);
    }

    // Push model: iterates subscribers and delivers immediately
    public void publish(Message message) {
        for (Subscriber subscriber : subscribers) {
            subscriber.onMessage(message);
        }
    }
}

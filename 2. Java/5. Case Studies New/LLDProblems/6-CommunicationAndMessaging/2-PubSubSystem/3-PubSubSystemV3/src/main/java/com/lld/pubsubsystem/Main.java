package com.lld.pubsubsystem;

import com.lld.pubsubsystem.entities.MessageBroker;
import com.lld.pubsubsystem.entities.MessageFilter;
import com.lld.pubsubsystem.entities.Publisher;
import com.lld.pubsubsystem.subscriber.ConsoleSubscriber;
import com.lld.pubsubsystem.subscriber.Subscriber;

public class Main {

    public static void main(String[] args) {
        MessageBroker broker = MessageBroker.getInstance();
        broker.addTopic("Sports");
        broker.addTopic("News");

        Subscriber s1 = new ConsoleSubscriber("S1");
        Subscriber s2 = new ConsoleSubscriber("S2");
        Subscriber s3 = new ConsoleSubscriber("S3-Flaky", true);

        // S2 only wants messages containing "goal"
        s2.setFilter(new MessageFilter("goal"));

        broker.subscribe("Sports", s1);
        broker.subscribe("Sports", s2);
        broker.subscribe("Sports", s3);
        broker.subscribe("News", s1);

        Publisher publisher = new Publisher(broker);

        System.out.println("=== Publishing messages ===");
        publisher.publish("Sports", "Match started");
        publisher.publish("Sports", "First goal scored!");
        publisher.publish("Sports", "Yellow card");
        publisher.publish("Sports", "Second goal!");
        publisher.publish("News", "Weather update");

        // S1: no filter, gets all
        System.out.println("\n=== S1 polls Sports (no filter) ===");
        broker.poll("Sports", s1);

        // S2: filter active, only "goal" messages
        System.out.println("\n=== S2 polls Sports (filter: 'goal' only) ===");
        broker.poll("Sports", s2);

        // S3: fails first attempt, broker retries
        System.out.println("\n=== S3-Flaky polls Sports (ACK/Retry) ===");
        broker.poll("Sports", s3);

        // Replay: S1 resets offset, re-reads everything
        System.out.println("\n=== S1 replays Sports from beginning ===");
        broker.replay("Sports", s1);
        broker.poll("Sports", s1);

        // Seek: S1 jumps to offset 2 (skips first two messages)
        System.out.println("\n=== S1 seeks to offset 2 (skips first two) ===");
        broker.seek("Sports", s1, 2);
        broker.poll("Sports", s1);

        // S1 polls News
        System.out.println("\n=== S1 polls News ===");
        broker.poll("News", s1);
    }
}

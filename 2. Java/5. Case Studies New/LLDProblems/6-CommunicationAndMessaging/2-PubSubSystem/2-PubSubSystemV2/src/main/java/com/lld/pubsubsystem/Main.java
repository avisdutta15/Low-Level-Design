package com.lld.pubsubsystem;

import com.lld.pubsubsystem.entities.Message;
import com.lld.pubsubsystem.entities.MessageBroker;
import com.lld.pubsubsystem.entities.Publisher;
import com.lld.pubsubsystem.subscriber.ConsoleSubscriber;
import com.lld.pubsubsystem.subscriber.Subscriber;

import java.time.LocalDateTime;

public class Main {

    public static void main(String[] args) {
        MessageBroker broker = MessageBroker.getInstance();
        broker.addTopic("Sports");
        broker.addTopic("News");

        Subscriber s1 = new ConsoleSubscriber("S1");
        Subscriber s2 = new ConsoleSubscriber("S2");
        Subscriber s3 = new ConsoleSubscriber("S3");

        broker.subscribe("Sports", s1);
        broker.subscribe("Sports", s2);
        broker.subscribe("News", s2);
        broker.subscribe("News", s3);

        Publisher publisher = new Publisher(broker);

        publisher.publish("Sports", new Message("Sports", "Match started", LocalDateTime.now()));
        publisher.publish("Sports", new Message("Sports", "Goal scored!", LocalDateTime.now()));
        publisher.publish("Sports", new Message("Sports", "Half time", LocalDateTime.now()));
        publisher.publish("News", new Message("News", "Breaking news", LocalDateTime.now()));
        publisher.publish("News", new Message("News", "Weather update", LocalDateTime.now()));

        System.out.println("--- S1 polls Sports (reads all 3) ---");
        broker.poll("Sports", s1);

        System.out.println("\n--- S2 polls Sports (reads all 3) ---");
        broker.poll("Sports", s2);

        publisher.publish("Sports", new Message("Sports", "Full time", LocalDateTime.now()));

        System.out.println("\n--- S1 polls Sports again (reads only 'Full time') ---");
        broker.poll("Sports", s1);

        System.out.println("\n--- S2 polls Sports again (reads only 'Full time') ---");
        broker.poll("Sports", s2);

        System.out.println("\n--- S2 polls News (reads both) ---");
        broker.poll("News", s2);

        System.out.println("\n--- S3 polls News independently (reads both) ---");
        broker.poll("News", s3);
    }
}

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
        publisher.publish("Sports", new Message("Sports", "Hello Sports", LocalDateTime.now()));
        publisher.publish("News", new Message("News", "Hello News", LocalDateTime.now()));
    }
}

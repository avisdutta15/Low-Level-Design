package com.lld.pubsubsystem.subscriber;

import com.lld.pubsubsystem.entities.Message;
import com.lld.pubsubsystem.entities.MessageFilter;

import java.util.List;

// V3: OnMessages returns boolean (true = ACK, false = NACK).
// Subscriber can optionally have a MessageFilter.
public abstract class Subscriber {

    private final String name;
    private MessageFilter filter;

    protected Subscriber(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public MessageFilter getFilter() {
        return filter;
    }

    public void setFilter(MessageFilter filter) {
        this.filter = filter;
    }

    // Returns true = ACK, false = NACK (triggers retry)
    public abstract boolean onMessages(List<Message> messages);

    @Override
    public String toString() {
        return name;
    }
}

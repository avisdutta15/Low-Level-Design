package com.lld.pubsubsystem.subscriber;

import com.lld.pubsubsystem.entities.Message;

import java.util.List;

// V2: batch interface -- OnMessages instead of OnMessage
public abstract class Subscriber {

    public abstract void onMessages(List<Message> messages);
}

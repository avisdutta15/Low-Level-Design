package com.lld.pubsubsystem.subscriber;

import com.lld.pubsubsystem.entities.Message;

public abstract class Subscriber {

    public abstract void onMessage(Message message);
}

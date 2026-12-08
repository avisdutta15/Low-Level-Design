package com.lld.snakeandladder.observers;

import com.lld.snakeandladder.enums.GameEvent;

public class ConsoleObserver implements GameObserver {
    @Override
    public void onGameEvent(GameEvent event, String message) {
        System.out.println("[" + event + "] " + message);
    }
}
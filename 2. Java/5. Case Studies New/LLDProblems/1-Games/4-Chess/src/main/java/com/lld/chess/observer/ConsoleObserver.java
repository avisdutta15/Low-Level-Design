package com.lld.chess.observer;

import com.lld.chess.enums.GameEvent;

public class ConsoleObserver implements GameObserver {
    @Override
    public void onGameEvent(GameEvent event, String message) {
        System.out.println("[" + event + "] " + message);
    }
}

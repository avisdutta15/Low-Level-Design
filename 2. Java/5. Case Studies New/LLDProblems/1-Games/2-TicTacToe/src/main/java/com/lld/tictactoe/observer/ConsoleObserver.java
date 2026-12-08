package com.lld.tictactoe.observer;

import com.lld.tictactoe.enums.GameEvent;

public class ConsoleObserver implements GameObserver {
    @Override
    public void onGameEvent(GameEvent event, String message) {
        System.out.println("[" + event + "] " + message);
    }
}

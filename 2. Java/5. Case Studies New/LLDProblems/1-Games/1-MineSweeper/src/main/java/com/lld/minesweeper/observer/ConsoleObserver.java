package com.lld.minesweeper.observer;

import com.lld.minesweeper.enums.GameEvent;

public class ConsoleObserver implements GameObserver {
    @Override
    public void notify(GameEvent event) {
        System.out.println("[LOG] " + event.toString());
    }
}

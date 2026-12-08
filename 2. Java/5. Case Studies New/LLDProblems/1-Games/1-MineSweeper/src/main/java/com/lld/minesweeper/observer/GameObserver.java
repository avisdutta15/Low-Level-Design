package com.lld.minesweeper.observer;

import com.lld.minesweeper.enums.GameEvent;

public interface GameObserver {
    void notify(GameEvent event);
}

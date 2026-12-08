package com.lld.snakeandladder.observers;

import com.lld.snakeandladder.enums.GameEvent;

public interface GameObserver {
    void onGameEvent(GameEvent event, String message);
}


package com.lld.chess.observer;

import com.lld.chess.enums.GameEvent;

public interface GameObserver {
    void onGameEvent(GameEvent event, String message);
}

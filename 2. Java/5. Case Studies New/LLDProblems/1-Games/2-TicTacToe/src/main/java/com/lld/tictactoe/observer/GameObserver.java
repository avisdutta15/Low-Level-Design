package com.lld.tictactoe.observer;

import com.lld.tictactoe.enums.GameEvent;

public interface GameObserver {
    void onGameEvent(GameEvent event, String message);
}
package com.lld.minesweeper.observer;

import com.lld.minesweeper.enums.GameEvent;
import java.util.concurrent.atomic.AtomicInteger;

public class GameStatisticsObserver implements GameObserver {
    private final AtomicInteger gamesPlayed = new AtomicInteger(0);
    private final AtomicInteger wins = new AtomicInteger(0);
    private final AtomicInteger losses = new AtomicInteger(0);

    @Override
    public void notify(GameEvent eventType) {
        switch (eventType) {
            case GAME_WON -> { gamesPlayed.incrementAndGet(); wins.incrementAndGet(); }
            case GAME_LOST -> { gamesPlayed.incrementAndGet(); losses.incrementAndGet(); }
            default -> {} // ignore other events
        }
    }

    public int getGamesPlayed() { return gamesPlayed.get(); }
    public int getWins() { return wins.get(); }
    public int getLosses() { return losses.get(); }

    @Override
    public String toString() {
        return "Games: " + gamesPlayed.get() + " | Wins: " + wins.get() + " | Losses: " + losses.get();
    }
}


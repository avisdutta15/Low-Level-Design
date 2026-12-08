package com.lld.chess.entities;

import com.lld.chess.enums.GameStatus;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class Tournament {
    private final String name;
    private final Map<String, Player> players;
    private final List<Game> gameHistory;
    private final int kFactor; // rank change per game

    public Tournament(String name, int kFactor) {
        this.name = name;
        this.players = new ConcurrentHashMap<>();
        this.gameHistory = new ArrayList<>();
        this.kFactor = kFactor;
    }

    public Tournament(String name) { this(name, 32); }

    public void registerPlayer(Player player) {
        players.put(player.getId(), player);
    }

    public Game createGame(String whiteId, String blackId) {
        Player white = players.get(whiteId);
        Player black = players.get(blackId);
        if (white == null || black == null) throw new RuntimeException("Player not found");
        return new Game(white, black);
    }

    /** Update ranks based on game result. */
    public void recordResult(Game game, GameStatus result) {
        gameHistory.add(game);
        Player white = game.getPlayers()[0];
        Player black = game.getPlayers()[1];

        switch (result) {
            case WHITE_WON -> {
                white.setRank(white.getRank() + kFactor);
                black.setRank(black.getRank() - kFactor);
            }
            case BLACK_WON -> {
                black.setRank(black.getRank() + kFactor);
                white.setRank(white.getRank() - kFactor);
            }
            case STALEMATE -> {} // no change
            default -> {}
        }
    }

    /** Players sorted by rank descending. */
    public List<Player> getStandings() {
        List<Player> sorted = new ArrayList<>(players.values());
        sorted.sort((a, b) -> b.getRank() - a.getRank());
        return sorted;
    }

    public String getName() { return name; }
}

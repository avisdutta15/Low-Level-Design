package com.lld.cricinfo.entities;

import java.util.Collections;
import java.util.List;

public class Team {
    private final String name;
    private final List<Player> players;

    public Team(String name, List<Player> players) {
        this.name = name;
        this.players = Collections.unmodifiableList(players);
    }

    public String getName() { return name; }
    public List<Player> getPlayers() { return players; }

    public Player getPlayer(String id) {
        for (Player p : players) {
            if (p.getId().equals(id)) return p;
        }
        return null;
    }
}

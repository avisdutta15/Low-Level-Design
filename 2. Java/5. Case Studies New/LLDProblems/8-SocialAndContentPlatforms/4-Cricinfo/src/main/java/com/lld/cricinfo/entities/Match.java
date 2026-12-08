package com.lld.cricinfo.entities;

import com.lld.cricinfo.enums.MatchStatus;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class Match {
    private final String id;
    private final Team team1;
    private final Team team2;
    private final int totalOvers;
    private final List<Innings> inningsList = new ArrayList<>();
    private MatchStatus status;
    private String result;

    public Match(Team team1, Team team2, int totalOvers) {
        this.id = UUID.randomUUID().toString().substring(0, 8);
        this.team1 = team1;
        this.team2 = team2;
        this.totalOvers = totalOvers;
        this.status = MatchStatus.NOT_STARTED;
    }

    public Innings getCurrentInnings() {
        if (inningsList.isEmpty()) return null;
        return inningsList.get(inningsList.size() - 1);
    }

    public void addInnings(Innings innings) { inningsList.add(innings); }

    public String getId() { return id; }
    public Team getTeam1() { return team1; }
    public Team getTeam2() { return team2; }
    public int getTotalOvers() { return totalOvers; }
    public List<Innings> getInningsList() { return inningsList; }
    public MatchStatus getStatus() { return status; }
    public void setStatus(MatchStatus status) { this.status = status; }
    public String getResult() { return result; }
    public void setResult(String result) { this.result = result; }
}

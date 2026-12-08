package com.lld.cricinfo.entities;

public class BowlingStats {
    private final String playerId;
    private int ballsBowled;
    private int runsConceded;
    private int wickets;
    private int wides;
    private int noBalls;

    public BowlingStats(String playerId) { this.playerId = playerId; }

    public void addBall() { ballsBowled++; }
    public void addRuns(int r) { runsConceded += r; }
    public void addWicket() { wickets++; }
    public void addWide() { wides++; }
    public void addNoBall() { noBalls++; }

    public String getPlayerId() { return playerId; }
    public int getBallsBowled() { return ballsBowled; }
    public int getRunsConceded() { return runsConceded; }
    public int getWickets() { return wickets; }
    public int getWides() { return wides; }
    public int getNoBalls() { return noBalls; }

    public String getOvers() { return (ballsBowled / 6) + "." + (ballsBowled % 6); }

    public double getEconomy() {
        double overs = ballsBowled / 6.0;
        return overs == 0 ? 0 : runsConceded / overs;
    }
}

package com.lld.cricinfo.entities;

import com.lld.cricinfo.enums.DismissalType;

public class BattingStats {
    private final String playerId;
    private int runs;
    private int ballsFaced;
    private int fours;
    private int sixes;
    private boolean isOut;
    private DismissalType howOut;

    public BattingStats(String playerId) { this.playerId = playerId; }

    public void addRuns(int r) {
        runs += r;
        if (r == 4) fours++;
        if (r == 6) sixes++;
    }

    public void addBallFaced() { ballsFaced++; }
    public void setOut(DismissalType how) { this.isOut = true; this.howOut = how; }

    public String getPlayerId() { return playerId; }
    public int getRuns() { return runs; }
    public int getBallsFaced() { return ballsFaced; }
    public int getFours() { return fours; }
    public int getSixes() { return sixes; }
    public boolean isOut() { return isOut; }
    public DismissalType getHowOut() { return howOut; }

    public double getStrikeRate() { return ballsFaced == 0 ? 0 : (runs * 100.0) / ballsFaced; }
}

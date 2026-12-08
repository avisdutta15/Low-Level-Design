package com.lld.cricinfo.entities;

import com.lld.cricinfo.enums.BallType;
import com.lld.cricinfo.enums.DismissalType;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

public class Innings {
    private final Team battingTeam;
    private final Team bowlingTeam;
    private final int totalOvers;
    private int runs;
    private int wickets;
    private int balls; // legal deliveries
    private int extras;
    private int target; // for second innings (0 = first innings)
    private boolean isComplete;

    private String currentBatsmanId;
    private String nonStrikerId;
    private String currentBowlerId;
    private int nextBatsmanIdx = 2; // 0 and 1 are opening pair

    private final List<BallEvent> ballLog = new CopyOnWriteArrayList<>();
    private final Map<String, BattingStats> battingCard = new LinkedHashMap<>();
    private final Map<String, BowlingStats> bowlingCard = new LinkedHashMap<>();

    public Innings(Team battingTeam, Team bowlingTeam, int totalOvers) {
        this.battingTeam = battingTeam;
        this.bowlingTeam = bowlingTeam;
        this.totalOvers = totalOvers;

        // Opening pair
        this.currentBatsmanId = battingTeam.getPlayers().get(0).getId();
        this.nonStrikerId = battingTeam.getPlayers().get(1).getId();
        battingCard.put(currentBatsmanId, new BattingStats(currentBatsmanId));
        battingCard.put(nonStrikerId, new BattingStats(nonStrikerId));
    }

    public void setCurrentBowler(String bowlerId) {
        this.currentBowlerId = bowlerId;
        bowlingCard.putIfAbsent(bowlerId, new BowlingStats(bowlerId));
    }

    public void setTarget(int target) { this.target = target; }

    //  Process ball event -- the core 
    public void processEvent(BallEvent event) {
        ballLog.add(event);
        BattingStats batStats = battingCard.get(event.getBatsmanId());
        BowlingStats bowlStats = bowlingCard.get(event.getBowlerId());

        switch (event.getType()) {
            case NORMAL -> {
                runs += event.getRuns();
                batStats.addRuns(event.getRuns());
                batStats.addBallFaced();
                bowlStats.addBall();
                bowlStats.addRuns(event.getRuns());
                balls++;
                if (event.getRuns() % 2 == 1) swapStrike();
            }
            case WIDE -> {
                int totalExtras = 1 + event.getRuns();
                runs += totalExtras;
                extras += totalExtras;
                bowlStats.addRuns(totalExtras);
                bowlStats.addWide();
                // Not a legal delivery -- balls doesn't increment
            }
            case NO_BALL -> {
                int totalExtras = 1 + event.getRuns();
                runs += totalExtras;
                extras += totalExtras;
                bowlStats.addRuns(totalExtras);
                bowlStats.addNoBall();
                // Not a legal delivery
            }
            case WICKET -> {
                runs += event.getRuns();
                wickets++;
                batStats.addBallFaced();
                batStats.addRuns(event.getRuns());
                batStats.setOut(event.getDismissalType());
                bowlStats.addBall();
                bowlStats.addRuns(event.getRuns());
                // Bowler gets wicket credit (except run out)
                if (event.getDismissalType() != DismissalType.RUN_OUT) {
                    bowlStats.addWicket();
                }
                balls++;
                bringNextBatsman();
            }
        }

        // Check over completion
        if (balls > 0 && balls % 6 == 0) {
            swapStrike(); // end of over -- strike rotates
        }

        // Check innings completion
        checkComplete();
    }

    private void swapStrike() {
        String temp = currentBatsmanId;
        currentBatsmanId = nonStrikerId;
        nonStrikerId = temp;
    }

    private void bringNextBatsman() {
        if (nextBatsmanIdx < battingTeam.getPlayers().size()) {
            String newBatsmanId = battingTeam.getPlayers().get(nextBatsmanIdx).getId();
            currentBatsmanId = newBatsmanId;
            battingCard.put(newBatsmanId, new BattingStats(newBatsmanId));
            nextBatsmanIdx++;
        }
    }

    private void checkComplete() {
        if (wickets >= 10) { isComplete = true; return; }
        if (balls >= totalOvers * 6) { isComplete = true; return; }
        if (target > 0 && runs >= target) { isComplete = true; }
    }

    //  Getters 
    public Team getBattingTeam() { return battingTeam; }
    public Team getBowlingTeam() { return bowlingTeam; }
    public int getRuns() { return runs; }
    public int getWickets() { return wickets; }
    public int getBalls() { return balls; }
    public int getExtras() { return extras; }
    public int getTarget() { return target; }
    public boolean isComplete() { return isComplete; }
    public String getCurrentBatsmanId() { return currentBatsmanId; }
    public String getNonStrikerId() { return nonStrikerId; }
    public String getCurrentBowlerId() { return currentBowlerId; }
    public List<BallEvent> getBallLog() { return ballLog; }
    public Map<String, BattingStats> getBattingCard() { return battingCard; }
    public Map<String, BowlingStats> getBowlingCard() { return bowlingCard; }

    public String getOversDisplay() { return (balls / 6) + "." + (balls % 6); }

    public String getScore() {
        return battingTeam.getName() + ": " + runs + "/" + wickets + " (" + getOversDisplay() + " ov)";
    }
}

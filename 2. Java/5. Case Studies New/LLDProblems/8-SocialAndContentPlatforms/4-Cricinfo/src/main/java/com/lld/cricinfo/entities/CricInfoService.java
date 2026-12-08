package com.lld.cricinfo.entities;

import com.lld.cricinfo.enums.BallType;
import com.lld.cricinfo.enums.MatchStatus;
import com.lld.cricinfo.observer.MatchObserver;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class CricInfoService {
    private final ConcurrentHashMap<String, Match> matches = new ConcurrentHashMap<>();
    private final CopyOnWriteArrayList<MatchObserver> observers = new CopyOnWriteArrayList<>();

    public void subscribe(MatchObserver o) { observers.add(o); }

    public Match createMatch(Team team1, Team team2, int totalOvers) {
        Match match = new Match(team1, team2, totalOvers);
        matches.put(match.getId(), match);
        return match;
    }

    public Innings startInnings(String matchId, int battingTeamIdx) {
        Match match = getMatch(matchId);
        match.setStatus(MatchStatus.IN_PROGRESS);
        Team batting = battingTeamIdx == 0 ? match.getTeam1() : match.getTeam2();
        Team bowling = battingTeamIdx == 0 ? match.getTeam2() : match.getTeam1();
        Innings innings = new Innings(batting, bowling, match.getTotalOvers());

        // Set target for second innings
        if (!match.getInningsList().isEmpty()) {
            int firstInningsRuns = match.getInningsList().get(0).getRuns();
            innings.setTarget(firstInningsRuns + 1);
        }

        match.addInnings(innings);
        return innings;
    }

    public void setBowler(String matchId, String bowlerId) {
        Match match = getMatch(matchId);
        Innings innings = match.getCurrentInnings();
        if (innings == null) throw new RuntimeException("No active innings");
        innings.setCurrentBowler(bowlerId);
    }

    //  The single entry point -- process a ball event 
    public void processEvent(String matchId, BallEvent event) {
        Match match = getMatch(matchId);
        Innings innings = match.getCurrentInnings();
        if (innings == null || innings.isComplete())
            throw new RuntimeException("No active innings");

        int ballsBefore = innings.getBalls();

        // Process the event -- all state changes happen inside
        innings.processEvent(event);

        // Notify observers
        for (MatchObserver o : observers) o.onBallEvent(event, innings);

        if (event.getType() == BallType.WICKET) {
            for (MatchObserver o : observers) o.onWicket(event, innings);
        }

        // Over complete? (balls increased and now divisible by 6)
        if (innings.getBalls() > ballsBefore && innings.getBalls() % 6 == 0) {
            for (MatchObserver o : observers) o.onOverComplete(innings);
        }

        // Innings complete?
        if (innings.isComplete()) {
            for (MatchObserver o : observers) o.onInningsComplete(innings);
            checkMatchComplete(match);
        }
    }

    private void checkMatchComplete(Match match) {
        if (match.getInningsList().size() < 2) return; // first innings done, second not started

        Innings first = match.getInningsList().get(0);
        Innings second = match.getInningsList().get(1);

        if (!second.isComplete()) return;

        match.setStatus(MatchStatus.COMPLETED);

        if (second.getRuns() >= first.getRuns() + 1) {
            int wicketsLeft = 10 - second.getWickets();
            match.setResult(second.getBattingTeam().getName() + " won by " + wicketsLeft + " wickets");
        } else if (first.getRuns() > second.getRuns()) {
            int margin = first.getRuns() - second.getRuns();
            match.setResult(first.getBattingTeam().getName() + " won by " + margin + " runs");
        } else {
            match.setResult("Match Tied");
        }

        for (MatchObserver o : observers) o.onMatchComplete(match);
    }

    public void printScorecard(String matchId, int inningsIdx) {
        Match match = getMatch(matchId);
        Innings innings = match.getInningsList().get(inningsIdx);
        Team batting = innings.getBattingTeam();
        Team bowling = innings.getBowlingTeam();

        System.out.println("\n=== " + batting.getName() + " BATTING ===");
        System.out.println(String.format("%-15s %5s %5s %5s %5s %8s %s",
                "Batsman", "R", "B", "4s", "6s", "SR", ""));
        for (Map.Entry<String, BattingStats> entry : innings.getBattingCard().entrySet()) {
            BattingStats b = entry.getValue();
            Player p = batting.getPlayer(b.getPlayerId());
            String name = p != null ? p.getName() : b.getPlayerId();
            String status = b.isOut() ? b.getHowOut().toString() : "not out";
            System.out.println(String.format("%-15s %5d %5d %5d %5d %8.1f %s",
                    name, b.getRuns(), b.getBallsFaced(), b.getFours(), b.getSixes(), b.getStrikeRate(), status));
        }
        System.out.println("Total: " + innings.getRuns() + "/" + innings.getWickets() +
                " (" + innings.getOversDisplay() + " ov) | Extras: " + innings.getExtras());

        System.out.println("\n=== " + bowling.getName() + " BOWLING ===");
        System.out.println(String.format("%-15s %5s %5s %5s %5s %8s",
                "Bowler", "O", "R", "W", "Wd", "Econ"));
        for (Map.Entry<String, BowlingStats> entry : innings.getBowlingCard().entrySet()) {
            BowlingStats b = entry.getValue();
            Player p = bowling.getPlayer(b.getPlayerId());
            String name = p != null ? p.getName() : b.getPlayerId();
            System.out.println(String.format("%-15s %5s %5d %5d %5d %8.1f",
                    name, b.getOvers(), b.getRunsConceded(), b.getWickets(), b.getWides(), b.getEconomy()));
        }
    }

    private Match getMatch(String id) {
        Match m = matches.get(id);
        if (m == null) throw new RuntimeException("Match not found: " + id);
        return m;
    }
}

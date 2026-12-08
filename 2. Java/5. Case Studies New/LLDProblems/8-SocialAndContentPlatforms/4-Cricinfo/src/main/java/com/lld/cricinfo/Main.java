package com.lld.cricinfo;

import com.lld.cricinfo.entities.*;
import com.lld.cricinfo.enums.*;
import com.lld.cricinfo.observer.ScoreboardObserver;

import java.util.List;

public class Main {
    public static void main(String[] args) {
        CricInfoService cricInfo = new CricInfoService();
        cricInfo.subscribe(new ScoreboardObserver());

        // Teams
        Team india = new Team("IND", List.of(
                new Player("rohit", "Rohit", PlayerRole.BATSMAN),
                new Player("kohli", "Kohli", PlayerRole.BATSMAN),
                new Player("pant", "Pant", PlayerRole.BATSMAN),
                new Player("sky", "SKY", PlayerRole.BATSMAN),
                new Player("hardik", "Hardik", PlayerRole.ALL_ROUNDER),
                new Player("jadeja", "Jadeja", PlayerRole.ALL_ROUNDER),
                new Player("bumrah", "Bumrah", PlayerRole.BOWLER),
                new Player("shami", "Shami", PlayerRole.BOWLER),
                new Player("siraj", "Siraj", PlayerRole.BOWLER),
                new Player("kuldeep", "Kuldeep", PlayerRole.BOWLER),
                new Player("chahal", "Chahal", PlayerRole.BOWLER)));

        Team aus = new Team("AUS", List.of(
                new Player("warner", "Warner", PlayerRole.BATSMAN),
                new Player("smith", "Smith", PlayerRole.BATSMAN),
                new Player("marsh", "Marsh", PlayerRole.ALL_ROUNDER),
                new Player("maxwell", "Maxwell", PlayerRole.ALL_ROUNDER),
                new Player("carey", "Carey", PlayerRole.BATSMAN),
                new Player("green", "Green", PlayerRole.ALL_ROUNDER),
                new Player("starc", "Starc", PlayerRole.BOWLER),
                new Player("hazlewood", "Hazlewood", PlayerRole.BOWLER),
                new Player("cummins", "Cummins", PlayerRole.BOWLER),
                new Player("lyon", "Lyon", PlayerRole.BOWLER),
                new Player("zampa", "Zampa", PlayerRole.BOWLER)));

        // Create T5 match (5 overs for demo)
        Match match = cricInfo.createMatch(india, aus, 5);
        System.out.println("Match: " + india.getName() + " vs " + aus.getName() + " (T5)\n");

        // === First Innings: India batting ===
        System.out.println("=== FIRST INNINGS: IND batting ===\n");
        Innings first = cricInfo.startInnings(match.getId(), 0);

        // Over 1: Starc bowling
        cricInfo.setBowler(match.getId(), "starc");
        cricInfo.processEvent(match.getId(), BallEvent.normal(4, "rohit", "starc"));
        cricInfo.processEvent(match.getId(), BallEvent.normal(1, "rohit", "starc"));
        cricInfo.processEvent(match.getId(), BallEvent.wide(0, "kohli", "starc"));
        cricInfo.processEvent(match.getId(), BallEvent.normal(6, "kohli", "starc"));
        cricInfo.processEvent(match.getId(), BallEvent.normal(0, "kohli", "starc"));
        cricInfo.processEvent(match.getId(), BallEvent.normal(2, "kohli", "starc"));
        cricInfo.processEvent(match.getId(), BallEvent.wicket("rohit", "starc", DismissalType.BOWLED));

        // Over 2: Cummins bowling
        cricInfo.setBowler(match.getId(), "cummins");
        cricInfo.processEvent(match.getId(), BallEvent.normal(4, "kohli", "cummins"));
        cricInfo.processEvent(match.getId(), BallEvent.noBall(1, "kohli", "cummins"));
        cricInfo.processEvent(match.getId(), BallEvent.normal(1, "kohli", "cummins"));
        cricInfo.processEvent(match.getId(), BallEvent.normal(6, "pant", "cummins"));
        cricInfo.processEvent(match.getId(), BallEvent.normal(2, "pant", "cummins"));
        cricInfo.processEvent(match.getId(), BallEvent.wicket("pant", "cummins", DismissalType.CAUGHT));
        cricInfo.processEvent(match.getId(), BallEvent.normal(1, "sky", "cummins"));

        // Over 3: Hazlewood
        cricInfo.setBowler(match.getId(), "hazlewood");
        cricInfo.processEvent(match.getId(), BallEvent.normal(4, "sky", "hazlewood"));
        cricInfo.processEvent(match.getId(), BallEvent.normal(0, "sky", "hazlewood"));
        cricInfo.processEvent(match.getId(), BallEvent.normal(1, "sky", "hazlewood"));
        cricInfo.processEvent(match.getId(), BallEvent.normal(2, "kohli", "hazlewood"));
        cricInfo.processEvent(match.getId(), BallEvent.normal(4, "kohli", "hazlewood"));
        cricInfo.processEvent(match.getId(), BallEvent.normal(1, "kohli", "hazlewood"));

        // Over 4: Zampa
        cricInfo.setBowler(match.getId(), "zampa");
        cricInfo.processEvent(match.getId(), BallEvent.wicket("kohli", "zampa", DismissalType.LBW));
        cricInfo.processEvent(match.getId(), BallEvent.normal(6, "sky", "zampa"));
        cricInfo.processEvent(match.getId(), BallEvent.normal(2, "sky", "zampa"));
        cricInfo.processEvent(match.getId(), BallEvent.normal(1, "sky", "zampa"));
        cricInfo.processEvent(match.getId(), BallEvent.normal(0, "hardik", "zampa"));
        cricInfo.processEvent(match.getId(), BallEvent.normal(4, "hardik", "zampa"));

        // Over 5: Starc again
        cricInfo.setBowler(match.getId(), "starc");
        cricInfo.processEvent(match.getId(), BallEvent.normal(1, "sky", "starc"));
        cricInfo.processEvent(match.getId(), BallEvent.normal(6, "hardik", "starc"));
        cricInfo.processEvent(match.getId(), BallEvent.normal(2, "hardik", "starc"));
        cricInfo.processEvent(match.getId(), BallEvent.normal(0, "hardik", "starc"));
        cricInfo.processEvent(match.getId(), BallEvent.normal(4, "hardik", "starc"));
        cricInfo.processEvent(match.getId(), BallEvent.normal(1, "hardik", "starc"));

        // Print scorecard
        cricInfo.printScorecard(match.getId(), 0);

        // === Second Innings: AUS chasing ===
        System.out.println("\n=== SECOND INNINGS: AUS chasing " + (first.getRuns() + 1) + " ===\n");
        cricInfo.startInnings(match.getId(), 1);

        // Over 1: Bumrah
        cricInfo.setBowler(match.getId(), "bumrah");
        cricInfo.processEvent(match.getId(), BallEvent.normal(0, "warner", "bumrah"));
        cricInfo.processEvent(match.getId(), BallEvent.normal(1, "warner", "bumrah"));
        cricInfo.processEvent(match.getId(), BallEvent.wicket("smith", "bumrah", DismissalType.BOWLED));
        cricInfo.processEvent(match.getId(), BallEvent.normal(4, "marsh", "bumrah"));
        cricInfo.processEvent(match.getId(), BallEvent.normal(0, "marsh", "bumrah"));
        cricInfo.processEvent(match.getId(), BallEvent.normal(2, "marsh", "bumrah"));

        // Over 2: Shami
        cricInfo.setBowler(match.getId(), "shami");
        cricInfo.processEvent(match.getId(), BallEvent.normal(6, "marsh", "shami"));
        cricInfo.processEvent(match.getId(), BallEvent.wicket("marsh", "shami", DismissalType.CAUGHT));
        cricInfo.processEvent(match.getId(), BallEvent.normal(1, "maxwell", "shami"));
        cricInfo.processEvent(match.getId(), BallEvent.normal(4, "warner", "shami"));
        cricInfo.processEvent(match.getId(), BallEvent.normal(0, "warner", "shami"));
        cricInfo.processEvent(match.getId(), BallEvent.normal(1, "warner", "shami"));

        // Over 3: Bumrah
        cricInfo.setBowler(match.getId(), "bumrah");
        cricInfo.processEvent(match.getId(), BallEvent.wicket("maxwell", "bumrah", DismissalType.LBW));
        cricInfo.processEvent(match.getId(), BallEvent.normal(0, "carey", "bumrah"));
        cricInfo.processEvent(match.getId(), BallEvent.normal(2, "carey", "bumrah"));
        cricInfo.processEvent(match.getId(), BallEvent.normal(1, "carey", "bumrah"));
        cricInfo.processEvent(match.getId(), BallEvent.normal(0, "warner", "bumrah"));
        cricInfo.processEvent(match.getId(), BallEvent.normal(1, "warner", "bumrah"));

        // Over 4: Kuldeep
        cricInfo.setBowler(match.getId(), "kuldeep");
        cricInfo.processEvent(match.getId(), BallEvent.normal(4, "warner", "kuldeep"));
        cricInfo.processEvent(match.getId(), BallEvent.normal(6, "warner", "kuldeep"));
        cricInfo.processEvent(match.getId(), BallEvent.normal(4, "warner", "kuldeep"));
        cricInfo.processEvent(match.getId(), BallEvent.normal(2, "warner", "kuldeep"));
        cricInfo.processEvent(match.getId(), BallEvent.wicket("warner", "kuldeep", DismissalType.STUMPED));
        cricInfo.processEvent(match.getId(), BallEvent.normal(1, "green", "kuldeep"));

        // Over 5: Shami -- AUS needs to chase the rest
        cricInfo.setBowler(match.getId(), "shami");
        cricInfo.processEvent(match.getId(), BallEvent.normal(6, "carey", "shami"));
        cricInfo.processEvent(match.getId(), BallEvent.normal(4, "carey", "shami"));
        cricInfo.processEvent(match.getId(), BallEvent.normal(6, "carey", "shami"));
        cricInfo.processEvent(match.getId(), BallEvent.normal(4, "carey", "shami"));
        cricInfo.processEvent(match.getId(), BallEvent.normal(6, "carey", "shami"));
        // Check if innings/match ended during these balls

        cricInfo.printScorecard(match.getId(), 1);
    }
}

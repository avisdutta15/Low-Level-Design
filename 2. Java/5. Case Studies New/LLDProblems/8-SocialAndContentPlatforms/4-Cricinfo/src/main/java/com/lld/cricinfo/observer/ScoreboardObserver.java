package com.lld.cricinfo.observer;

import com.lld.cricinfo.entities.*;
import com.lld.cricinfo.enums.BallType;

public class ScoreboardObserver implements MatchObserver {
    @Override
    public void onBallEvent(BallEvent event, Innings innings) {
        String desc = switch (event.getType()) {
            case NORMAL -> event.getRuns() == 0 ? "dot ball" : event.getRuns() + " run(s)";
            case WIDE -> "WIDE +" + (1 + event.getRuns());
            case NO_BALL -> "NO BALL +" + (1 + event.getRuns());
            case WICKET -> "WICKET!";
        };
        System.out.println("  [" + innings.getOversDisplay() + "] " + event.getBowlerId() + " to " +
                event.getBatsmanId() + " -- " + desc + " | " + innings.getScore());
    }

    @Override
    public void onWicket(BallEvent event, Innings innings) {
        BattingStats bat = innings.getBattingCard().get(event.getBatsmanId());
        System.out.println("  ❌ " + event.getBatsmanId() + " " + event.getDismissalType() +
                " b " + event.getBowlerId() + " " + bat.getRuns() + "(" + bat.getBallsFaced() + ")");
    }

    @Override
    public void onOverComplete(Innings innings) {
        System.out.println("  --- End of over " + (innings.getBalls() / 6) + " | " + innings.getScore() + " ---");
    }

    @Override
    public void onInningsComplete(Innings innings) {
        System.out.println("\n  === INNINGS COMPLETE: " + innings.getScore() + " ===\n");
    }

    @Override
    public void onMatchComplete(Match match) {
        System.out.println("\n  🏆 MATCH RESULT: " + match.getResult() + "\n");
    }
}

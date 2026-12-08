package com.lld.cricinfo.observer;

import com.lld.cricinfo.entities.*;

public interface MatchObserver {
    void onBallEvent(BallEvent event, Innings innings);
    void onWicket(BallEvent event, Innings innings);
    void onOverComplete(Innings innings);
    void onInningsComplete(Innings innings);
    void onMatchComplete(Match match);
}

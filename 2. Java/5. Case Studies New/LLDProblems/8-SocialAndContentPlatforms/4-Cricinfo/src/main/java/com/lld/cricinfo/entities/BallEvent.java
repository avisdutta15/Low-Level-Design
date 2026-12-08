package com.lld.cricinfo.entities;

import com.lld.cricinfo.enums.BallType;
import com.lld.cricinfo.enums.DismissalType;

public class BallEvent {
    private final BallType type;
    private final int runs;
    private final String batsmanId;
    private final String bowlerId;
    private final DismissalType dismissalType; // nullable

    public BallEvent(BallType type, int runs, String batsmanId, String bowlerId, DismissalType dismissalType) {
        this.type = type;
        this.runs = runs;
        this.batsmanId = batsmanId;
        this.bowlerId = bowlerId;
        this.dismissalType = dismissalType;
    }

    public static BallEvent normal(int runs, String batsmanId, String bowlerId) {
        return new BallEvent(BallType.NORMAL, runs, batsmanId, bowlerId, null);
    }

    public static BallEvent wide(int runs, String batsmanId, String bowlerId) {
        return new BallEvent(BallType.WIDE, runs, batsmanId, bowlerId, null);
    }

    public static BallEvent noBall(int runs, String batsmanId, String bowlerId) {
        return new BallEvent(BallType.NO_BALL, runs, batsmanId, bowlerId, null);
    }

    public static BallEvent wicket(String batsmanId, String bowlerId, DismissalType how) {
        return new BallEvent(BallType.WICKET, 0, batsmanId, bowlerId, how);
    }

    public BallType getType() { return type; }
    public int getRuns() { return runs; }
    public String getBatsmanId() { return batsmanId; }
    public String getBowlerId() { return bowlerId; }
    public DismissalType getDismissalType() { return dismissalType; }
}

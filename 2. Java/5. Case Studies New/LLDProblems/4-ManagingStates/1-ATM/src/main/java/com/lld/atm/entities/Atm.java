package com.lld.atm.entities;

import com.lld.atm.enums.AtmStatus;

public class Atm {
    private final String id;
    private AtmStatus status;
    private int twoThousandCount;
    private int fiveHundredCount;
    private int oneHundredCount;

    public Atm(String id, int twoThousandCount, int fiveHundredCount, int oneHundredCount) {
        this.id = id;
        this.status = AtmStatus.IDLE;
        this.twoThousandCount = twoThousandCount;
        this.fiveHundredCount = fiveHundredCount;
        this.oneHundredCount = oneHundredCount;
    }

    // Calculated read-only view
    public int getCashAvailable() {
        return (twoThousandCount * 2000) + (fiveHundredCount * 500) + (oneHundredCount * 100);
    }

    public String getId() { return id; }
    public AtmStatus getStatus() { return status; }
    public void setStatus(AtmStatus status) { this.status = status; }

    public int getTwoThousandCount() { return twoThousandCount; }
    public void setTwoThousandCount(int count) { this.twoThousandCount = count; }

    public int getFiveHundredCount() { return fiveHundredCount; }
    public void setFiveHundredCount(int count) { this.fiveHundredCount = count; }

    public int getOneHundredCount() { return oneHundredCount; }
    public void setOneHundredCount(int count) { this.oneHundredCount = count; }
}

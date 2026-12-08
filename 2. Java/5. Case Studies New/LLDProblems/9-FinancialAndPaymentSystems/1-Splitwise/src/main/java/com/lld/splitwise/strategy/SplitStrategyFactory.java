package com.lld.splitwise.strategy;

import com.lld.splitwise.enums.SplitType;

public class SplitStrategyFactory {

    public static SplitStrategy getStrategy(SplitType type) {
        return switch (type) {
            case EQUAL -> new EqualSplitStrategy();
            case PERCENTAGE -> new PercentageSplitStrategy();
        };
    }
}

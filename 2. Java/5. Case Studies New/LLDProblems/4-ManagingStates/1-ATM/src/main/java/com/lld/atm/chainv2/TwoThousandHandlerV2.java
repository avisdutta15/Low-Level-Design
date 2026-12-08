package com.lld.atm.chainv2;

import com.lld.atm.entities.Atm;
import java.util.Map;

public class TwoThousandHandlerV2 extends CashHandlerV2 {

    @Override
    public DispensePlan plan(Atm atm, int amount) {
        int available = atm.getTwoThousandCount();
        int toDispense = Math.min(available, amount / 2000);
        int remaining = amount - (toDispense * 2000);

        DispensePlan myPlan = DispensePlan.of(Map.of(2000, toDispense));

        if (remaining == 0) {
            return myPlan;
        }
        if (nextHandler != null) {
            return myPlan.merge(nextHandler.plan(atm, remaining));
        }
        return DispensePlan.failed();
    }
}

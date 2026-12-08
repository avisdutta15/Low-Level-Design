package com.lld.atm.chainv2;

import com.lld.atm.entities.Atm;
import java.util.Map;

public class FiveHundredHandlerV2 extends CashHandlerV2 {

    @Override
    public DispensePlan plan(Atm atm, int amount) {
        int available = atm.getFiveHundredCount();
        int toDispense = Math.min(available, amount / 500);
        int remaining = amount - (toDispense * 500);

        DispensePlan myPlan = DispensePlan.of(Map.of(500, toDispense));

        if (remaining == 0) {
            return myPlan;
        }
        if (nextHandler != null) {
            return myPlan.merge(nextHandler.plan(atm, remaining));
        }
        return DispensePlan.failed();
    }
}

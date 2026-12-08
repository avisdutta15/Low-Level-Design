package com.lld.atm.chainv2;

import com.lld.atm.entities.Atm;
import java.util.Map;

public class OneHundredHandlerV2 extends CashHandlerV2 {

    @Override
    public DispensePlan plan(Atm atm, int amount) {
        int available = atm.getOneHundredCount();
        int toDispense = Math.min(available, amount / 100);
        int remaining = amount - (toDispense * 100);

        DispensePlan myPlan = DispensePlan.of(Map.of(100, toDispense));

        if (remaining == 0) {
            return myPlan;
        }
        if (nextHandler != null) {
            return myPlan.merge(nextHandler.plan(atm, remaining));
        }
        return DispensePlan.failed();
    }
}

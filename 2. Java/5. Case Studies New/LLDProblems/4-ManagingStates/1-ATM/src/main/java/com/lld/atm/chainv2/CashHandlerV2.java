package com.lld.atm.chainv2;

import com.lld.atm.entities.Atm;

/**
 * V2 Chain of Responsibility -- two-phase approach.
 *
 * Phase 1 (plan):  Each handler calculates how many notes it can contribute,
 *                  passes remainder to next handler. Returns a DispensePlan
 *                  with the full breakdown. NO state is mutated.
 *
 * Phase 2 (apply): If the plan is successful, the caller applies it to the ATM
 *                  in one atomic step. If the plan fails, nothing was touched.
 *
 * V1 mutates on the unwind (safe because it only mutates after child returns true).
 * V2 never mutates inside the chain -- strictly read-only planning.
 * The advantage: even if you add logging, metrics, or external calls inside
 * the chain, failure at any point is automatically safe -- nothing to roll back.
 */
public abstract class CashHandlerV2 {
    protected CashHandlerV2 nextHandler;

    public CashHandlerV2 setNextHandler(CashHandlerV2 next) {
        this.nextHandler = next;
        return this;
    }

    /**
     * Phase 1: Plan only -- read ATM state, compute notes, delegate remainder.
     * Returns a DispensePlan. Does NOT mutate ATM.
     */
    public abstract DispensePlan plan(Atm atm, int amount);

    /**
     * Phase 2: Apply a successful plan to the ATM. Called once, outside the chain.
     */
    public static void apply(Atm atm, DispensePlan plan) {
        for (var entry : plan.getNotes().entrySet()) {
            int denomination = entry.getKey();
            int count = entry.getValue();
            switch (denomination) {
                case 2000 -> atm.setTwoThousandCount(atm.getTwoThousandCount() - count);
                case 500  -> atm.setFiveHundredCount(atm.getFiveHundredCount() - count);
                case 100  -> atm.setOneHundredCount(atm.getOneHundredCount() - count);
            }
            if (count > 0) {
                System.out.println("Dispensing " + count + " x " + denomination);
            }
        }
    }
}

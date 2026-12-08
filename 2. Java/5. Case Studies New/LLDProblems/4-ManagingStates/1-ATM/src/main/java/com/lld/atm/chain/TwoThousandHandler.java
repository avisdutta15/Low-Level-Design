package com.lld.atm.chain;

import com.lld.atm.entities.Atm;

public class TwoThousandHandler extends CashHandler {

    @Override
    public boolean handle(Atm atm, int amount) {
        int available = atm.getTwoThousandCount();
        int required = amount / 2000;
        int toDispense = Math.min(available, required);
        int remaining = amount - (toDispense * 2000);

        boolean canDispense = false;

        if (remaining == 0) {
            canDispense = true; // chain complete
        } else if (remaining > 0 && nextHandler != null) {
            canDispense = nextHandler.handle(atm, remaining);
        }

        if (canDispense) {
            atm.setTwoThousandCount(atm.getTwoThousandCount() - toDispense);
            System.out.println("Dispensing " + toDispense + " x 2000");
            return true;
        }
        return false;
    }
}

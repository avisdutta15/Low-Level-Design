package com.lld.atm.chain;

import com.lld.atm.entities.Atm;

public class FiveHundredHandler extends CashHandler {

    @Override
    public boolean handle(Atm atm, int amount) {
        int available = atm.getFiveHundredCount();
        int required = amount / 500;
        int toDispense = Math.min(available, required);
        int remaining = amount - (toDispense * 500);

        boolean canDispense = false;

        if (remaining == 0) {
            canDispense = true;
        } else if (remaining > 0 && nextHandler != null) {
            canDispense = nextHandler.handle(atm, remaining);
        }

        if (canDispense) {
            atm.setFiveHundredCount(atm.getFiveHundredCount() - toDispense);
            System.out.println("Dispensing " + toDispense + " x 500");
            return true;
        }
        return false;
    }
}

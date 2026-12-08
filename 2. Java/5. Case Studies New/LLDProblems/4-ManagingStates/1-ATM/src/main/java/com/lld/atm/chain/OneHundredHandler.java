package com.lld.atm.chain;

import com.lld.atm.entities.Atm;

public class OneHundredHandler extends CashHandler {

    @Override
    public boolean handle(Atm atm, int amount) {
        int available = atm.getOneHundredCount();
        int required = amount / 100;
        int toDispense = Math.min(available, required);
        int remaining = amount - (toDispense * 100);

        boolean canDispense = false;

        if (remaining == 0) {
            canDispense = true;
        } else if (remaining > 0 && nextHandler != null) {
            canDispense = nextHandler.handle(atm, remaining);
        }

        if (canDispense) {
            atm.setOneHundredCount(atm.getOneHundredCount() - toDispense);
            System.out.println("Dispensing " + toDispense + " x 100");
            return true;
        }
        return false;
    }
}

package com.lld.atm.chain;

import com.lld.atm.entities.Atm;

// Chain of Responsibility -- each handler tries to dispense its denomination,
// then passes the remainder to the next handler in the chain.
public abstract class CashHandler {
    protected CashHandler nextHandler;

    public CashHandler setNextHandler(CashHandler nextHandler) {
        this.nextHandler = nextHandler;
        return this;
    }

    public abstract boolean handle(Atm atm, int amount);
}

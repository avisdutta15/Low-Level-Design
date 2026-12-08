package com.lld.atm.state;

import com.lld.atm.entities.Card;

// State: DISPENSE_CASH. Actions allowed: DispenseCash, EjectCard.
public class DispenseCashState implements AtmState {

    @Override
    public void insertCard(AtmMachine machine, Card card) {
        System.out.println("Error: Card already inserted.");
    }

    @Override
    public void enterPin(AtmMachine machine, String pin) {
        System.out.println("Error: Already authenticated.");
    }

    @Override
    public void selectOption(AtmMachine machine, String option) {
        System.out.println("Error: Transaction in progress.");
    }

    @Override
    public void dispenseCash(AtmMachine machine, int amount) {
        machine.deductBalance(amount);
        machine.ejectCard();
    }

    @Override
    public void ejectCard(AtmMachine machine) {
        System.out.println("Card Ejected.");
        machine.setCard(null);
        machine.setState(new IdleState());
    }
}

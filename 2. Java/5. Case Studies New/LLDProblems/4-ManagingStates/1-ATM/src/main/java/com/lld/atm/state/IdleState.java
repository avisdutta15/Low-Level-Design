package com.lld.atm.state;

import com.lld.atm.entities.Card;

// State: IDLE. Only action allowed: InsertCard.
public class IdleState implements AtmState {

    @Override
    public void insertCard(AtmMachine machine, Card card) {
        machine.setCard(card);
        System.out.println("Card Inserted.");
        machine.setState(new CardInsertedState());
    }

    @Override
    public void enterPin(AtmMachine machine, String pin) {
        System.out.println("No card inserted.");
    }

    @Override
    public void selectOption(AtmMachine machine, String option) {
        System.out.println("No card inserted.");
    }

    @Override
    public void dispenseCash(AtmMachine machine, int amount) {
        System.out.println("No card inserted.");
    }

    @Override
    public void ejectCard(AtmMachine machine) {
        System.out.println("No card inserted.");
    }
}

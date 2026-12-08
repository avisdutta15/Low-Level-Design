package com.lld.atm.state;

import com.lld.atm.entities.Card;

// State: CARD_INSERTED. Actions allowed: EnterPin, EjectCard.
public class CardInsertedState implements AtmState {

    @Override
    public void insertCard(AtmMachine machine, Card card) {
        System.out.println("Error: Card already inserted.");
    }

    @Override
    public void enterPin(AtmMachine machine, String pin) {
        if (machine.validatePin(pin)) {
            System.out.println("PIN Correct. Authenticated.");
            machine.setState(new AuthenticatedState());
        } else {
            System.out.println("Error: Incorrect PIN.");
            machine.ejectCard();
        }
    }

    @Override
    public void selectOption(AtmMachine machine, String option) {
        System.out.println("Error: Enter PIN first.");
    }

    @Override
    public void dispenseCash(AtmMachine machine, int amount) {
        System.out.println("Error: Enter PIN first.");
    }

    @Override
    public void ejectCard(AtmMachine machine) {
        System.out.println("Card Ejected.");
        machine.setCard(null);
        machine.setState(new IdleState());
    }
}

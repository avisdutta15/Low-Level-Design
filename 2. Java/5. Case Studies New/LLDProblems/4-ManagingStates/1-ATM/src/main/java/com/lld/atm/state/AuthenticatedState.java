package com.lld.atm.state;

import com.lld.atm.entities.Card;

// State: AUTHENTICATED. Actions allowed: SelectOption, EjectCard.
public class AuthenticatedState implements AtmState {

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
        System.out.println("Option " + option + " Selected.");
        if ("WITHDRAW".equals(option)) {
            machine.setState(new DispenseCashState());
        }
    }

    @Override
    public void dispenseCash(AtmMachine machine, int amount) {
        System.out.println("Error: Select option first.");
    }

    @Override
    public void ejectCard(AtmMachine machine) {
        System.out.println("Card Ejected.");
        machine.setCard(null);
        machine.setState(new IdleState());
    }
}

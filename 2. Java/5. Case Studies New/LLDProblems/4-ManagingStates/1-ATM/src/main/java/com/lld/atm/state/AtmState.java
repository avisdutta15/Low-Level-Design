package com.lld.atm.state;

import com.lld.atm.entities.Card;

// State Pattern -- each state defines which actions are valid.
// Invalid actions print an error instead of throwing.
public interface AtmState {
    void insertCard(AtmMachine machine, Card card);
    void enterPin(AtmMachine machine, String pin);
    void selectOption(AtmMachine machine, String option);
    void dispenseCash(AtmMachine machine, int amount);
    void ejectCard(AtmMachine machine);
}

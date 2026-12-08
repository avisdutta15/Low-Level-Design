package com.lld.vendingmachine.state;

import com.lld.vendingmachine.entities.VendingMachine;

// State Pattern interface. Same actions, different behavior per state.
// Invalid actions print an error (not throw) -- same approach as ATM.
public interface VendingMachineState {
    void selectProduct(VendingMachine machine, String slotId);
    void insertMoney(VendingMachine machine, int amount);
    void dispense(VendingMachine machine);
    void cancelTransaction(VendingMachine machine);
}
package com.lld.vendingmachine.state;

import com.lld.vendingmachine.entities.VendingMachine;
import com.lld.vendingmachine.enums.CoffeeType;

// State Pattern interface. Each state defines which actions are valid.
// Invalid actions print an error (not throw) -- same approach as ATM.
public interface VendingMachineState {
    void selectCoffee(VendingMachine machine, CoffeeType type);
    void insertMoney(VendingMachine machine, int amount);
    void dispense(VendingMachine machine);
}
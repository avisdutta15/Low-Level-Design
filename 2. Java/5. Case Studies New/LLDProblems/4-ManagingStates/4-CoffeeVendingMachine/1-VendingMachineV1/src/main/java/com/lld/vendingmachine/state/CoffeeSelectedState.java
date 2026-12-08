package com.lld.vendingmachine.state;

import com.lld.vendingmachine.entities.VendingMachine;
import com.lld.vendingmachine.enums.CoffeeType;

public class CoffeeSelectedState implements VendingMachineState {
    private int moneyInserted = 0;

    @Override
    public void selectCoffee(VendingMachine machine, CoffeeType type) { System.out.println("  [Error] Coffee already selected. Cancel first."); }

    @Override
    public void insertMoney(VendingMachine machine, int amount) {
        moneyInserted += amount;
        int price = machine.getSelectedRecipe().getPriceRs();
        System.out.println("  Inserted Rs " + amount + " (total: Rs " + moneyInserted + ")");
        if (moneyInserted >= price) {
            machine.setMoneyInserted(moneyInserted);
            machine.setState(new DispensingState());
            machine.dispense();
        } else {
            System.out.println("  Rs " + (price - moneyInserted) + " more needed.");
        }
    }

    @Override
    public void dispense(VendingMachine machine) {
        System.out.println("  [Error] Insert money first. Rs " + (machine.getSelectedRecipe().getPriceRs() - moneyInserted) + " more needed.");
    }
}
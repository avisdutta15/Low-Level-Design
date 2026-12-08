package com.lld.vendingmachine.state;

import com.lld.vendingmachine.entities.VendingMachine;
import com.lld.vendingmachine.enums.CoffeeType;

// V2: uses Coffee (decorator) price for threshold check.
public class CoffeeSelectedState implements VendingMachineState {
    private int moneyInserted = 0;

    @Override
    public void selectCoffee(VendingMachine machine, CoffeeType type) {
        System.out.println("  [Error] Coffee already selected. Cancel first.");
    }

    @Override
    public void insertMoney(VendingMachine machine, int amount) {
        moneyInserted += amount;
        int price = machine.getCustomizedCoffee().getPrice();  // decorated price (base + add-ons)
        System.out.println("  Inserted Rs " + amount + " (total: Rs " + moneyInserted + ")");

        if (moneyInserted >= price) {
            machine.setMoneyInserted(moneyInserted);
            machine.setState(new DispensingState());
            machine.dispense();
        } else {
            int remaining = price - moneyInserted;
            System.out.println("  Rs " + remaining + " more needed.");
        }
    }

    @Override
    public void dispense(VendingMachine machine) {
        int remaining = machine.getCustomizedCoffee().getPrice() - moneyInserted;
        System.out.println("  [Error] Insert money first. Rs " + remaining + " more needed.");
    }
}
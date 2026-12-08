package com.lld.vendingmachine.state;

import com.lld.vendingmachine.entities.CoffeeRecipe;
import com.lld.vendingmachine.entities.VendingMachine;
import com.lld.vendingmachine.enums.CoffeeType;

public class IdleState implements VendingMachineState {
    @Override
    public void selectCoffee(VendingMachine machine, CoffeeType type) {
        CoffeeRecipe recipe = machine.getMenu().get(type);
        if (recipe == null) { System.out.println("  [Error] " + type + " is not on the menu."); return; }
        if (!machine.getInventory().hasEnough(recipe)) { System.out.println("  [Error] " + recipe.getName() + " is out of stock."); return; }
        machine.setSelectedRecipe(recipe);
        machine.setState(new CoffeeSelectedState());
        System.out.println("  " + recipe.getName() + " selected. Please insert Rs " + recipe.getPriceRs());
    }

    @Override
    public void insertMoney(VendingMachine machine, int amount) { System.out.println("  [Error] Select a coffee first."); }

    @Override
    public void dispense(VendingMachine machine) { System.out.println("  [Error] Select a coffee first."); }
}
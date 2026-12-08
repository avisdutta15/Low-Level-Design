package com.lld.vendingmachine.state;

import com.lld.vendingmachine.entities.CoffeeRecipe;
import com.lld.vendingmachine.entities.VendingMachine;
import com.lld.vendingmachine.enums.CoffeeType;
import com.lld.vendingmachine.payment.CashPayment;
import com.lld.vendingmachine.payment.PaymentResult;

import java.util.Map;
import java.util.UUID;

// V1 Dispensing: uses recipe directly, greedy ChangeDispenser.
public class DispensingState implements VendingMachineState {
    @Override
    public void selectCoffee(VendingMachine machine, CoffeeType type) { System.out.println("  [Error] Please wait, dispensing..."); }

    @Override
    public void insertMoney(VendingMachine machine, int amount) { System.out.println("  [Error] Please wait, dispensing..."); }

    @Override
    public void dispense(VendingMachine machine) {
        CoffeeRecipe recipe = machine.getSelectedRecipe();
        int moneyInserted = machine.getMoneyInserted();
        int price = recipe.getPriceRs();

        machine.getInventory().deduct(recipe);
        System.out.println("  Dispensing " + recipe.getName() + "...");

        String requestId = UUID.randomUUID().toString();
        PaymentResult result = machine.getPaymentProcessor().processPayment(new CashPayment(), requestId, price);
        System.out.println("  Payment: " + result.getMessage() + " [" + result.getTransactionId() + "]");

        int change = moneyInserted - price;
        if (change > 0) {
            Map<Integer, Integer> coins = machine.getChangeDispenser().dispenseChange(change);
            System.out.print("  Change Rs " + change + ": ");
            coins.forEach((denom, count) -> System.out.print(count + " x Rs" + denom + " "));
            System.out.println();
        }

        machine.setSelectedRecipe(null);
        machine.setMoneyInserted(0);
        machine.setState(new IdleState());
        System.out.println("  Done! Ready for next order.");
    }
}
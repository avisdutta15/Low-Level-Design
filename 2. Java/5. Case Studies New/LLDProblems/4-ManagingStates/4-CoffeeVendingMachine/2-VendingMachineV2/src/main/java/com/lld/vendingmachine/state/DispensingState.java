package com.lld.vendingmachine.state;

import com.lld.vendingmachine.chain.DenominationHandler;
import com.lld.vendingmachine.decorator.Coffee;
import com.lld.vendingmachine.entities.VendingMachine;
import com.lld.vendingmachine.enums.CoffeeType;
import com.lld.vendingmachine.enums.Ingredient;
import com.lld.vendingmachine.payment.CashPayment;
import com.lld.vendingmachine.payment.PaymentResult;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

// V2 DISPENSING: uses Coffee (decorator) for price/ingredients, chain for change.
public class DispensingState implements VendingMachineState {

    @Override
    public void selectCoffee(VendingMachine machine, CoffeeType type) {
        System.out.println("  [Error] Please wait, dispensing...");
    }

    @Override
    public void insertMoney(VendingMachine machine, int amount) {
        System.out.println("  [Error] Please wait, dispensing...");
    }

    @Override
    public void dispense(VendingMachine machine) {
        Coffee coffee = machine.getCustomizedCoffee();   // decorated coffee with add-ons
        int moneyInserted = machine.getMoneyInserted();
        int price = coffee.getPrice();                   // price includes add-on costs
        Map<Ingredient, Integer> ingredients = coffee.getIngredients();  // includes add-on ingredients

        // 1. Deduct inventory (uses decorated ingredients, not just base recipe)
        machine.getInventory().deductMap(ingredients);
        System.out.println("  Dispensing: " + coffee.getDescription() + " (Rs " + price + ")...");

        // 2. Process payment
        String requestId = UUID.randomUUID().toString();
        PaymentResult result = machine.getPaymentProcessor()
                .processPayment(new CashPayment(), requestId, price);
        System.out.println("  Payment: " + result.getMessage() + " [" + result.getTransactionId() + "]");

        // 3. Dispense change via Chain of Responsibility
        int change = moneyInserted - price;
        if (change > 0) {
            Map<Integer, Integer> coins = new LinkedHashMap<>();
            DenominationHandler chain = machine.getChangeChain();
            int leftover = chain.dispense(change, coins);

            System.out.print("  Change Rs " + change + ": ");
            coins.forEach((denom, count) -> System.out.print(count + " x Rs" + denom + " "));
            if (leftover > 0) {
                System.out.print("(Rs " + leftover + " could not be dispensed -- out of coins!)");
            }
            System.out.println();
        }

        // 4. Reset and return to idle
        machine.setSelectedRecipe(null);
        machine.setCustomizedCoffee(null);
        machine.setMoneyInserted(0);
        machine.setState(new IdleState());
        System.out.println("  Done! Ready for next order.");
    }
}
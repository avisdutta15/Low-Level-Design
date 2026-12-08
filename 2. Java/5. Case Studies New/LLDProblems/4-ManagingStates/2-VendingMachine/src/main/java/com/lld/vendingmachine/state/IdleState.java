package com.lld.vendingmachine.state;

import com.lld.vendingmachine.entities.Slot;
import com.lld.vendingmachine.entities.VendingMachine;

// IDLE: machine is waiting for a user to select a product.
public class IdleState implements VendingMachineState {

    @Override
    public void selectProduct(VendingMachine machine, String slotId) {
        Slot slot = machine.getInventory().getSlot(slotId);
        if (slot == null) {
            System.out.println("  [Error] Slot " + slotId + " not found.");
            return;
        }
        if (slot.getQuantity() <= 0) {
            System.out.println("  [Error] " + slot.getProduct().getName() + " is out of stock.");
            return;
        }
        // Selection valid -- transition to ProductSelectedState
        machine.setSelectedSlot(slot);
        machine.setState(new ProductSelectedState());
        System.out.println("  " + slot.getProduct().getName() + " selected (Rs "
                + slot.getProduct().getPriceRs() + "). Please insert money.");
    }

    @Override
    public void insertMoney(VendingMachine machine, int amount) {
        System.out.println("  [Error] Select a product first.");
    }

    @Override
    public void dispense(VendingMachine machine) {
        System.out.println("  [Error] Select a product first.");
    }

    @Override
    public void cancelTransaction(VendingMachine machine) {
        System.out.println("  [Error] No active transaction.");
    }
}
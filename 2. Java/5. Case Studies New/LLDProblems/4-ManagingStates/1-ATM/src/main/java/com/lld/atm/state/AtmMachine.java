package com.lld.atm.state;

import com.lld.atm.chain.CashHandler;
import com.lld.atm.chain.CurrencyChainBuilder;
import com.lld.atm.entities.Atm;
import com.lld.atm.entities.Card;
import com.lld.atm.entities.Transaction;
import com.lld.atm.enums.AtmStatus;
import com.lld.atm.repository.AtmRepository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// Used by users to interact with the ATM.
// Holds transient session state (current card, current state).
// Delegates cash dispensing to the CashHandler chain (CoR).
// Delegates state transitions to AtmState implementations (State Pattern).
public class AtmMachine {
    private final Atm atm;
    private final AtmRepository repository;
    private Card currentCard;
    private AtmState currentState;
    private final CashHandler currencyChain;
    private final List<Transaction> transactionLog = new ArrayList<>();

    public AtmMachine(Atm atm, AtmRepository repository) {
        this.atm = atm;
        this.repository = repository;
        this.currentState = new IdleState();
        this.currencyChain = CurrencyChainBuilder.buildChain();
    }

    // Public API -- delegates to current state
    public void insertCard(Card card) { currentState.insertCard(this, card); }
    public void enterPin(String pin) { currentState.enterPin(this, pin); }
    public void selectOption(String option) { currentState.selectOption(this, option); }
    public void dispenseCash(int amount) { currentState.dispenseCash(this, amount); }
    public void ejectCard() { currentState.ejectCard(this); }

    // Internal methods called by state objects
    void setCard(Card card) {
        this.currentCard = card;
    }

    void setState(AtmState newState) {
        this.currentState = newState;

        // Map state class to enum for persistence
        AtmStatus newStatus;
        if (newState instanceof IdleState) newStatus = AtmStatus.IDLE;
        else if (newState instanceof CardInsertedState) newStatus = AtmStatus.CARD_INSERTED;
        else if (newState instanceof AuthenticatedState) newStatus = AtmStatus.AUTHENTICATED;
        else if (newState instanceof DispenseCashState) newStatus = AtmStatus.DISPENSE_CASH;
        else newStatus = AtmStatus.IDLE;

        atm.setStatus(newStatus);
        repository.updateAtmStatus(atm, newStatus);
    }

    boolean validatePin(String pin) {
        return currentCard != null && currentCard.getPinNumber().equals(pin);
    }

    boolean deductBalance(int amount) {
        if (currentCard.getAccount().getAvailableBalance() < amount) {
            System.out.println("Insufficient Account Balance");
            return false;
        }

        // Check if ATM has balance / suitable denominations via CoR chain
        boolean success = currencyChain.handle(atm, amount);

        if (success) {
            int newBalance = currentCard.getAccount().getAvailableBalance() - amount;
            currentCard.getAccount().setAvailableBalance(newBalance);

            // Record the transaction
            Transaction txn = new Transaction(
                    atm.getId(), currentCard.getAccount().getAccountNumber(), amount, newBalance);
            transactionLog.add(txn);

            System.out.println("Dispensing " + amount + ". New Balance: " + newBalance);
            System.out.println("  " + txn);
        } else {
            System.out.println("Error: ATM Insufficient Cash or No Suitable Denominations.");
        }
        return success;
    }

    public List<Transaction> getTransactionLog() {
        return Collections.unmodifiableList(transactionLog);
    }
}

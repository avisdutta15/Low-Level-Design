package com.lld.atm;

import com.lld.atm.entities.Account;
import com.lld.atm.entities.Atm;
import com.lld.atm.entities.Card;
import com.lld.atm.repository.AtmRepository;
import com.lld.atm.service.AtmService;
import com.lld.atm.state.AtmMachine;

public class Main {
    public static void main(String[] args) {
        // Create an account and a card that refers to it
        Account account = new Account(1234, 2500);
        Card card = new Card("100010", "123", account);

        // Create ATMs: (id, 2000-notes, 500-notes, 100-notes)
        Atm atm1 = new Atm("ATM1", 5, 5, 20);
        Atm atm2 = new Atm("ATM2", 0, 2, 5);

        // Add them to the system
        AtmRepository repository = new AtmRepository();
        AtmService atmService = new AtmService(repository);
        atmService.addAtm(atm1);
        atmService.addAtm(atm2);

        // User interacts with ATM1
        AtmMachine machine = new AtmMachine(atm1, repository);

        // 1. Insert card
        machine.insertCard(card);

        // 2. Enter PIN
        machine.enterPin("123");

        // 3. Select option
        machine.selectOption("WITHDRAW");

        // 4. Dispense cash
        machine.dispenseCash(1000);
    }
}

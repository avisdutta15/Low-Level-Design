package com.lld.splitwise;

import com.lld.splitwise.entities.*;
import com.lld.splitwise.enums.SplitType;
import com.lld.splitwise.service.GroupService;

import java.util.*;

public class Main {
    public static void main(String[] args) {
        GroupService service = new GroupService();

        // Create users
        User alice = new User("u1", "Alice", "alice@mail.com", "111");
        User bob = new User("u2", "Bob", "bob@mail.com", "222");
        User charlie = new User("u3", "Charlie", "charlie@mail.com", "333");
        User dave = new User("u4", "Dave", "dave@mail.com", "444");

        // Create group
        System.out.println("=== Create Group ===\n");
        Group group = service.createGroup("Roommates", List.of(alice, bob, charlie, dave));

        // Scenario 1: Equal split (dinner $120, Alice paid, split 4 ways)
        System.out.println("\n=== Scenario 1: Equal Split ($120 dinner) ===\n");
        service.addExpense(group.getId(), alice, 120, SplitType.EQUAL,
                List.of(alice, bob, charlie, dave));

        // Scenario 2: Equal split (groceries $90, Bob paid, split 3 ways)
        System.out.println("\n=== Scenario 2: Equal Split ($90 groceries, 3 people) ===\n");
        service.addExpense(group.getId(), bob, 90, SplitType.EQUAL,
                List.of(bob, charlie, dave));

        // Scenario 3: Percentage split (rent $2000, Charlie paid)
        System.out.println("\n=== Scenario 3: Percentage Split ($2000 rent) ===\n");
        service.addExpense(group.getId(), charlie, 2000, SplitType.PERCENTAGE,
                List.of(alice, bob, charlie, dave),
                Map.of("u1", 30.0, "u2", 25.0, "u3", 25.0, "u4", 20.0));

        // Print pairwise balances
        System.out.println("\n=== Pairwise Balances ===\n");
        service.printBalances(group.getId());

        // Simplify debts
        System.out.println("\n=== Simplified Settlements ===\n");
        service.simplifyDebts(group.getId());

        // Scenario 4: Add another equal expense after simplification display
        System.out.println("\n=== Scenario 4: Another expense ($60, Dave paid, equal 4-way) ===\n");
        service.addExpense(group.getId(), dave, 60, SplitType.EQUAL,
                List.of(alice, bob, charlie, dave));

        System.out.println("\n=== Final Simplified Settlements ===\n");
        service.simplifyDebts(group.getId());

        // Scenario 5: Rounding test ($100 split 3 ways)
        System.out.println("\n=== Scenario 5: Rounding ($100 split 3 ways) ===\n");
        Group group2 = service.createGroup("Trip", List.of(alice, bob, charlie));
        service.addExpense(group2.getId(), alice, 100, SplitType.EQUAL,
                List.of(alice, bob, charlie));
        service.printBalances(group2.getId());
        System.out.println();
        service.simplifyDebts(group2.getId());
    }
}

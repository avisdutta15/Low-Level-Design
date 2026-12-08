package com.lld.splitwise.service;

import com.lld.splitwise.entities.*;

import java.util.List;
import java.util.Map;

public class BalanceSheetService {

    // After an expense: paidBy is owed by each split participant
    public void updateBalances(Group group, User paidBy, List<Split> splits) {
        Map<User, BalanceSheet> sheets = group.getBalanceSheets();

        for (Split split : splits) {
            if (split.getUser().equals(paidBy)) continue; // don't owe yourself
            double amount = split.getAmount();

            // paidBy is owed 'amount' by split.user
            sheets.get(paidBy).updateBalance(split.getUser(), amount);
            sheets.get(paidBy).setTotalOwed(sheets.get(paidBy).getTotalOwed() + amount);

            // split.user owes 'amount' to paidBy
            sheets.get(split.getUser()).updateBalance(paidBy, -amount);
            sheets.get(split.getUser()).setTotalOwing(sheets.get(split.getUser()).getTotalOwing() + amount);
        }
    }

    // Print all non-zero balances in a group
    public void printGroupBalances(Group group) {
        System.out.println("    === Balances for \"" + group.getName() + "\" ===");
        for (User member : group.getMembers()) {
            BalanceSheet sheet = group.getBalanceSheets().get(member);
            for (Map.Entry<User, Double> entry : sheet.getBalances().entrySet()) {
                if (Math.abs(entry.getValue()) > 0.01) {
                    if (entry.getValue() > 0)
                        System.out.printf("      %s owes %s $%.2f%n",
                                entry.getKey().getName(), member.getName(), entry.getValue());
                    else
                        System.out.printf("      %s owes %s $%.2f%n",
                                member.getName(), entry.getKey().getName(), Math.abs(entry.getValue()));
                }
            }
        }
    }
}

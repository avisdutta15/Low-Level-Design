package com.lld.splitwise.service;

import com.lld.splitwise.entities.*;
import com.lld.splitwise.enums.SplitType;
import com.lld.splitwise.strategy.SplitStrategy;
import com.lld.splitwise.strategy.SplitStrategyFactory;

import java.util.List;
import java.util.Map;

public class ExpenseService {
    private final BalanceSheetService balanceSheetService = new BalanceSheetService();

    public void addExpense(Group group, User paidBy, double amount, SplitType splitType,
                           List<User> participants, Map<String, Double> splitDetails) {
        SplitStrategy strategy = SplitStrategyFactory.getStrategy(splitType);
        List<Split> splits = strategy.split(amount, paidBy, participants, splitDetails);
        if (splits.isEmpty()) return;

        Expense expense = new Expense(
                String.format("Expense $%.2f", amount), amount, paidBy, splits, splitType);
        group.getExpenses().add(expense);

        // Update balances
        balanceSheetService.updateBalances(group, paidBy, splits);

        System.out.printf("    [Expense] %s paid $%.2f (%s) > %d splits%n",
                paidBy.getName(), amount, splitType, splits.size());
        for (Split split : splits) {
            System.out.println("      " + split);
        }
    }

    public BalanceSheetService getBalanceSheetService() {
        return balanceSheetService;
    }
}

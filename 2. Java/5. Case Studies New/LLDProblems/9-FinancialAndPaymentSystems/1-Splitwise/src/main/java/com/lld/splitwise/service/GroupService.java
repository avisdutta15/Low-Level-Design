package com.lld.splitwise.service;

import com.lld.splitwise.entities.*;
import com.lld.splitwise.enums.SplitType;
import com.lld.splitwise.repository.GroupRepo;

import java.util.*;

// Facade: the client-facing API. Hides internal services.
public class GroupService {
    private final GroupRepo repo = new GroupRepo();
    private final ExpenseService expenseService = new ExpenseService();
    private final SettleUpService settleUpService = new SettleUpService();

    public Group createGroup(String name, List<User> members) {
        Group group = new Group(UUID.randomUUID().toString().substring(0, 8), name);
        for (User member : members) {
            group.addMember(member);
        }
        repo.save(group);
        System.out.printf("    [Group] Created \"%s\" with %d members%n", name, members.size());
        return group;
    }

    public void addMember(String groupId, User user) {
        Group group = repo.findById(groupId);
        if (group == null) return;
        group.addMember(user);
        System.out.printf("    [Group] %s added to \"%s\"%n", user.getName(), group.getName());
    }

    public void addExpense(String groupId, User paidBy, double amount, SplitType splitType,
                           List<User> participants, Map<String, Double> splitDetails) {
        Group group = repo.findById(groupId);
        if (group == null) return;
        expenseService.addExpense(group, paidBy, amount, splitType, participants, splitDetails);
    }

    public void addExpense(String groupId, User paidBy, double amount, SplitType splitType,
                           List<User> participants) {
        addExpense(groupId, paidBy, amount, splitType, participants, null);
    }

    public void simplifyDebts(String groupId) {
        Group group = repo.findById(groupId);
        if (group == null) return;
        settleUpService.simplifyDebts(group);
    }

    public void printBalances(String groupId) {
        Group group = repo.findById(groupId);
        if (group == null) return;
        expenseService.getBalanceSheetService().printGroupBalances(group);
    }

    public Group getGroup(String id) {
        return repo.findById(id);
    }
}

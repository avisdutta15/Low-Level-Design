package com.lld.splitwise.entities;

import java.util.*;

public class Group {
    private final String id;
    private final String name;
    private final List<User> members = new ArrayList<>();
    private final List<Expense> expenses = new ArrayList<>();
    private final Map<User, BalanceSheet> balanceSheets = new HashMap<>();

    public Group(String id, String name) {
        this.id = id;
        this.name = name;
    }

    public void addMember(User user) {
        if (!members.contains(user)) {
            members.add(user);
            balanceSheets.put(user, new BalanceSheet());
        }
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public List<User> getMembers() { return members; }
    public List<Expense> getExpenses() { return expenses; }
    public Map<User, BalanceSheet> getBalanceSheets() { return balanceSheets; }

    @Override
    public String toString() {
        return String.format("Group(\"%s\", %d members)", name, members.size());
    }
}

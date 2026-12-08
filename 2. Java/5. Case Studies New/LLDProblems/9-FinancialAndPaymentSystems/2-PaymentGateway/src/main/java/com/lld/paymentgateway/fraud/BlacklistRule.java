package com.lld.paymentgateway.fraud;

import com.lld.paymentgateway.entities.Transaction;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

// Reject if customer email is in the blacklist.
public class BlacklistRule extends FraudRule {
    private final Set<String> blacklistedEmails = ConcurrentHashMap.newKeySet();

    public void addToBlacklist(String email) {
        blacklistedEmails.add(email.toLowerCase());
    }

    @Override
    public String check(Transaction transaction) {
        String email = transaction.getCustomer().getEmail().toLowerCase();
        if (blacklistedEmails.contains(email)) {
            return "Fraud: Customer email " + email + " is blacklisted";
        }
        return checkNext(transaction);
    }
}
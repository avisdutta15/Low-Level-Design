package com.lld.paymentgateway.fraud;

// Builds the fraud rule chain: AmountLimit -> Velocity -> Blacklist
public class FraudCheckerBuilder {

    public static FraudRule build(double maxAmount, int maxTxnPerWindow,
                                  long windowMs, BlacklistRule blacklistRule) {
        FraudRule amountLimit = new AmountLimitRule(maxAmount);
        FraudRule velocity = new VelocityRule(maxTxnPerWindow, windowMs);
        // Chain: amount -> velocity -> blacklist
        amountLimit.setNext(velocity).setNext(blacklistRule);
        return amountLimit;  // return head of chain
    }
}
package com.lld.digitalwalletservice.funding;

// Simulates pulling money via NetBanking
public class NetBankingFunding implements FundingStrategy {
    private final String bankCode;

    public NetBankingFunding(String bankCode) { this.bankCode = bankCode; }

    @Override
    public boolean fund(double amount) {
        if (bankCode == null || bankCode.isBlank()) {
            System.out.println("    [NetBanking] Invalid bank code");
            return false;
        }
        System.out.println("    [NetBanking] Pulling Rs" + (int) amount + " from bank " + bankCode);
        return true;
    }

    @Override
    public String getName() { return "NetBanking"; }
}
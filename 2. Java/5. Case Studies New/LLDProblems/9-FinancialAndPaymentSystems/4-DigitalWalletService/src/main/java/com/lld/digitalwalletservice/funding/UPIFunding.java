package com.lld.digitalwalletservice.funding;

// Simulates pulling money via UPI
public class UPIFunding implements FundingStrategy {
    private final String upiId;

    public UPIFunding(String upiId) { this.upiId = upiId; }

    @Override
    public boolean fund(double amount) {
        System.out.println("    [UPI] Pulling Rs" + (int) amount + " from " + upiId);
        return true;  // simulate success
    }

    @Override
    public String getName() { return "UPI"; }
}
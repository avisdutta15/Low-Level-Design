package com.lld.digitalwalletservice.funding;

// Strategy interface for external funding sources.
// Each source validates and processes differently. Adding a new source = new class.
public interface FundingStrategy {
    boolean fund(double amount);  // pull money from external source. Returns success.
    String getName();             // "UPI", "Card", "NetBanking"
}
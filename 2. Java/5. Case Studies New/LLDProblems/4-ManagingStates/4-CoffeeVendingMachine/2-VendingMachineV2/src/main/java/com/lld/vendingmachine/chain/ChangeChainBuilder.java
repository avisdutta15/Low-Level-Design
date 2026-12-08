package com.lld.vendingmachine.chain;

// Builds the denomination chain: Rs100 -> Rs50 -> Rs20 -> Rs10 -> Rs5
// Each handler has its own initial stock.
public class ChangeChainBuilder {

    // Build a standard chain with given stock per denomination
    public static DenominationHandler build(int stock100, int stock50,
                                             int stock20, int stock10, int stock5) {
        DenominationHandler h100 = new DenominationHandler(100, stock100);
        DenominationHandler h50  = new DenominationHandler(50, stock50);
        DenominationHandler h20  = new DenominationHandler(20, stock20);
        DenominationHandler h10  = new DenominationHandler(10, stock10);
        DenominationHandler h5   = new DenominationHandler(5, stock5);

        // Chain: 100 -> 50 -> 20 -> 10 -> 5
        h100.setNext(h50).setNext(h20).setNext(h10).setNext(h5);
        return h100;  // return head of chain
    }
}
package com.lld.vendingmachine.chain;

// Builds the denomination chain: Rs100 -> Rs50 -> Rs20 -> Rs10 -> Rs5 -> Rs2 -> Rs1
public class ChangeChainBuilder {

    public static DenominationHandler build(int s100, int s50, int s20,
                                             int s10, int s5, int s2, int s1) {
        DenominationHandler h100 = new DenominationHandler(100, s100);
        DenominationHandler h50  = new DenominationHandler(50, s50);
        DenominationHandler h20  = new DenominationHandler(20, s20);
        DenominationHandler h10  = new DenominationHandler(10, s10);
        DenominationHandler h5   = new DenominationHandler(5, s5);
        DenominationHandler h2   = new DenominationHandler(2, s2);
        DenominationHandler h1   = new DenominationHandler(1, s1);

        h100.setNext(h50).setNext(h20).setNext(h10).setNext(h5).setNext(h2).setNext(h1);
        return h100;
    }
}
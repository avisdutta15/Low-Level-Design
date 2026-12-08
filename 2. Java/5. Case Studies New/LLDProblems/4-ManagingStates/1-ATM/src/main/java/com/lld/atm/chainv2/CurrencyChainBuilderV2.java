package com.lld.atm.chainv2;

public class CurrencyChainBuilderV2 {

    public static CashHandlerV2 buildChain() {
        CashHandlerV2 twoThousand = new TwoThousandHandlerV2();
        CashHandlerV2 fiveHundred = new FiveHundredHandlerV2();
        CashHandlerV2 oneHundred = new OneHundredHandlerV2();

        twoThousand.setNextHandler(fiveHundred);
        fiveHundred.setNextHandler(oneHundred);

        return twoThousand;
    }
}

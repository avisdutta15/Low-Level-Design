package com.lld.atm.chain;

public class CurrencyChainBuilder {

    public static CashHandler buildChain() {
        CashHandler twoThousand = new TwoThousandHandler();
        CashHandler fiveHundred = new FiveHundredHandler();
        CashHandler oneHundred = new OneHundredHandler();

        twoThousand.setNextHandler(fiveHundred);
        fiveHundred.setNextHandler(oneHundred);

        return twoThousand;
    }
}

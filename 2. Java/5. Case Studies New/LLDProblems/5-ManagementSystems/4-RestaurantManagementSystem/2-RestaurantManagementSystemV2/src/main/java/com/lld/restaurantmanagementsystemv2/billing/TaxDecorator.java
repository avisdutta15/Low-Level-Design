package com.lld.restaurantmanagementsystemv2.billing;

public class TaxDecorator implements BillComponent {
    private final BillComponent wrapped;
    private final double taxRate;

    public TaxDecorator(BillComponent wrapped, double taxRate) {
        this.wrapped = wrapped;
        this.taxRate = taxRate;
    }

    @Override
    public double calculateTotal() { return wrapped.calculateTotal() * (1 + taxRate / 100.0); }

    @Override
    public String getDescription() { return wrapped.getDescription() + " + Tax(" + taxRate + "%)"; }
}

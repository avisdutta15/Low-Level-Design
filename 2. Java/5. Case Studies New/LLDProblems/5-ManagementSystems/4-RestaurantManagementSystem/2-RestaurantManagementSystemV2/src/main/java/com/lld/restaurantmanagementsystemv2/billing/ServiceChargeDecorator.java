package com.lld.restaurantmanagementsystemv2.billing;

public class ServiceChargeDecorator implements BillComponent {
    private final BillComponent wrapped;
    private final double charge;

    public ServiceChargeDecorator(BillComponent wrapped, double charge) {
        this.wrapped = wrapped;
        this.charge = charge;
    }

    @Override
    public double calculateTotal() { return wrapped.calculateTotal() + charge; }

    @Override
    public String getDescription() { return wrapped.getDescription() + " + Service(₹" + charge + ")"; }
}

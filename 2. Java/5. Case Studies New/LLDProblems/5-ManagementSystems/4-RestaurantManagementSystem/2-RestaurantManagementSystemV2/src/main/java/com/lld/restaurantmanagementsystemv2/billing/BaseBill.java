package com.lld.restaurantmanagementsystemv2.billing;

import com.lld.restaurantmanagementsystemv2.entities.Order;

public class BaseBill implements BillComponent {
    private final Order order;

    public BaseBill(Order order) { this.order = order; }

    @Override
    public double calculateTotal() { return order.getTotal(); }

    @Override
    public String getDescription() { return "Base Bill"; }
}

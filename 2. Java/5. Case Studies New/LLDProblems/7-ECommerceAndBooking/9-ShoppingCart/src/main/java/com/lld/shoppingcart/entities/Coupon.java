package com.lld.shoppingcart.entities;

import com.lld.shoppingcart.enums.CouponType;
import com.lld.shoppingcart.strategies.DiscountStrategy;

import java.time.LocalDateTime;
import java.util.List;

public class Coupon {
    private final String code;
    private final CouponType type;
    private final DiscountStrategy strategy;
    private final LocalDateTime expiry;
    private final double minCartValue;

    public Coupon(String code, CouponType type, DiscountStrategy strategy, LocalDateTime expiry, double minCartValue) {
        this.code = code;
        this.type = type;
        this.strategy = strategy;
        this.expiry = expiry;
        this.minCartValue = minCartValue;
    }

    public boolean isValid(double subtotal) {
        return LocalDateTime.now().isBefore(expiry) && subtotal >= minCartValue;
    }

    public double apply(double subtotal, List<CartItem> items) {
        return strategy.applyDiscount(subtotal, items);
    }

    public String getCode() { return code; }
    public CouponType getType() { return type; }
    public LocalDateTime getExpiry() { return expiry; }
    public double getMinCartValue() { return minCartValue; }
}

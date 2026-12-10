package com.lld.restaurantmanagementsystemv1.enums;

// V1: order-level status (the whole order transitions together).
// V2 replaces this with per-OrderItem status (ORDERED -> PREPARING -> READY -> SERVED).
public enum OrderStatus {
    PLACED,
    IN_PROGRESS,
    READY,
    SERVED,
    PAID
}

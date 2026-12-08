package com.lld.paymentgateway.enums;

// State machine: INITIATED -> PROCESSING -> SUCCESS/FAILED
//                SUCCESS -> REFUND_INITIATED -> REFUNDED
public enum TransactionStatus {
    INITIATED,
    PROCESSING,
    SUCCESS,
    FAILED,
    REFUND_INITIATED,
    REFUNDED
}
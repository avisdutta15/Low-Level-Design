package com.lld.paymentgateway;

import com.lld.paymentgateway.entities.*;
import com.lld.paymentgateway.enums.*;
import com.lld.paymentgateway.fraud.*;
import com.lld.paymentgateway.observer.*;
import com.lld.paymentgateway.provider.*;
import com.lld.paymentgateway.retry.*;

import java.util.Map;

public class Main {
    public static void main(String[] args) {
        // -- Setup --
        TransactionRepository repo = new TransactionRepository();

        // Fraud rules: max 100,000 per txn, max 5 txns per 60s, blacklist
        BlacklistRule blacklist = new BlacklistRule();
        blacklist.addToBlacklist("scammer@evil.com");
        FraudRule fraudChecker = FraudCheckerBuilder.build(100_000, 5, 60_000, blacklist);

        // Retry: 3 retries, 100ms initial, 2x backoff
        RetryPolicy retryPolicy = new RetryPolicy(3, 100, 2.0);

        // Gateway with Stripe provider
        PaymentGateway gateway = new PaymentGateway(repo, new StripeProvider(), fraudChecker, retryPolicy);
        gateway.addObserver(new MerchantNotifier());
        gateway.addObserver(new AuditLogger());

        // Actors
        Merchant merchant = new Merchant("M001", "ShopEasy", "api-key-123", "https://shopeasy.com/webhook");
        Customer alice = new Customer("C001", "Alice", "alice@example.com");
        Customer scammer = new Customer("C002", "BadGuy", "scammer@evil.com");

        // --- Scenario 1: Successful card payment ---
        System.out.println("=== Scenario 1: Successful Card Payment ===");
        PaymentResponse r1 = gateway.initiatePayment(new PaymentRequest(
                "ORD-001", 500, "INR", PaymentType.CARD, merchant, alice,
                Map.of("cardNumber", "4111111111111111", "expiry", "12/26")));
        System.out.println("  Result: " + r1 + "\n");

        // --- Scenario 2: Successful UPI payment ---
        System.out.println("=== Scenario 2: Successful UPI Payment ===");
        PaymentResponse r2 = gateway.initiatePayment(new PaymentRequest(
                "ORD-002", 1200, "INR", PaymentType.UPI, merchant, alice,
                Map.of("upiId", "alice@paytm")));
        System.out.println("  Result: " + r2 + "\n");

        // --- Scenario 3: Invalid card number ---
        System.out.println("=== Scenario 3: Invalid Card Number ===");
        PaymentResponse r3 = gateway.initiatePayment(new PaymentRequest(
                "ORD-003", 300, "INR", PaymentType.CARD, merchant, alice,
                Map.of("cardNumber", "1234", "expiry", "12/26")));
        System.out.println("  Result: " + r3 + "\n");

        // --- Scenario 4: Fraud -- amount exceeds limit ---
        System.out.println("=== Scenario 4: Fraud - Amount Exceeds Limit ===");
        PaymentResponse r4 = gateway.initiatePayment(new PaymentRequest(
                "ORD-004", 150_000, "INR", PaymentType.CARD, merchant, alice,
                Map.of("cardNumber", "4111111111111111", "expiry", "12/26")));
        System.out.println("  Result: " + r4 + "\n");

        // --- Scenario 5: Fraud -- blacklisted customer ---
        System.out.println("=== Scenario 5: Fraud - Blacklisted Customer ===");
        PaymentResponse r5 = gateway.initiatePayment(new PaymentRequest(
                "ORD-005", 100, "INR", PaymentType.UPI, merchant, scammer,
                Map.of("upiId", "scammer@evil")));
        System.out.println("  Result: " + r5 + "\n");

        // --- Scenario 6: Duplicate order (idempotency) ---
        System.out.println("=== Scenario 6: Duplicate Order (Idempotency) ===");
        PaymentResponse r6 = gateway.initiatePayment(new PaymentRequest(
                "ORD-001", 500, "INR", PaymentType.CARD, merchant, alice,
                Map.of("cardNumber", "4111111111111111", "expiry", "12/26")));
        System.out.println("  Result: " + r6 + "\n");

        // --- Scenario 7: Refund ---
        System.out.println("=== Scenario 7: Refund ===");
        PaymentResponse r7 = gateway.initiateRefund("ORD-001");
        System.out.println("  Result: " + r7 + "\n");

        // --- Scenario 8: Refund already refunded ---
        System.out.println("=== Scenario 8: Refund Already Refunded ===");
        PaymentResponse r8 = gateway.initiateRefund("ORD-001");
        System.out.println("  Result: " + r8 + "\n");

        // --- Scenario 9: Provider failure with retry ---
        System.out.println("=== Scenario 9: Provider Failure + Retry ===");
        // Create a new gateway with a flaky Stripe that fails 2 times then succeeds
        PaymentGateway flakyGateway = new PaymentGateway(
                new TransactionRepository(), new StripeProvider(2), fraudChecker, retryPolicy);
        flakyGateway.addObserver(new AuditLogger());
        PaymentResponse r9 = flakyGateway.initiatePayment(new PaymentRequest(
                "ORD-100", 250, "INR", PaymentType.CARD, merchant, alice,
                Map.of("cardNumber", "4111111111111111", "expiry", "12/26")));
        System.out.println("  Result: " + r9 + "\n");

        // --- Scenario 10: Swap provider to Razorpay ---
        System.out.println("=== Scenario 10: Different Provider (Razorpay) ===");
        PaymentGateway razorpayGateway = new PaymentGateway(
                new TransactionRepository(), new RazorpayProvider(), fraudChecker, retryPolicy);
        razorpayGateway.addObserver(new AuditLogger());
        PaymentResponse r10 = razorpayGateway.initiatePayment(new PaymentRequest(
                "ORD-200", 999, "INR", PaymentType.WALLET, merchant, alice,
                Map.of("walletId", "ALICE-WALLET-001")));
        System.out.println("  Result: " + r10);
    }
}
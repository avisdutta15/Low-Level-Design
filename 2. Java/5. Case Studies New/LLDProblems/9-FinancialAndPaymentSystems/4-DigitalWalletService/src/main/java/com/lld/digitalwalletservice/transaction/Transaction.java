package com.lld.digitalwalletservice.transaction;

import com.lld.digitalwalletservice.enums.TransactionStatus;
import com.lld.digitalwalletservice.enums.TransactionType;
import com.lld.digitalwalletservice.observer.TransactionObserver;

import java.util.List;
import java.util.UUID;

// Abstract base -- Template Method Pattern.
//
// process() is the FIXED skeleton: validate -> execute -> updateStatus -> notify.
// Subclasses override validate() and execute() only.
// The workflow order cannot be changed by subclasses (process is final).
public abstract class Transaction {
    private final String transactionId;
    private final String requestId;         // idempotency key
    private final TransactionType type;
    private final double amount;
    private TransactionStatus status;
    private final long timestampMs;
    private String description;             // human-readable summary
    private String failureReason;           // set on FAILED

    protected Transaction(String requestId, TransactionType type, double amount) {
        this.transactionId = "TXN-" + UUID.randomUUID().toString().substring(0, 8);
        this.requestId = requestId;
        this.type = type;
        this.amount = amount;
        this.status = TransactionStatus.PENDING;
        this.timestampMs = System.currentTimeMillis();
    }

    // -- Template Method (final -- subclasses can't change the order) --------
    public final void process(List<TransactionObserver> observers) {
        try {
            validate();                               // step 1: check preconditions
            execute();                                // step 2: do the debit/credit
            status = TransactionStatus.SUCCESS;       // step 3: mark success
        } catch (Exception e) {
            status = TransactionStatus.FAILED;        // step 3: mark failed
            failureReason = e.getMessage();
        }
        // step 4: notify observers (always, success or failure)
        for (TransactionObserver o : observers) {
            try { o.onTransactionComplete(this); } catch (Exception ignored) {}
        }
    }

    // Subclasses implement these:
    protected abstract void validate();   // throws if preconditions not met
    protected abstract void execute();    // throws if debit/credit fails

    // Called by RefundTransaction to mark the original as reversed
    public void markReversed() { this.status = TransactionStatus.REVERSED; }

    // -- Accessors -----------------------------------------------------------
    public String getTransactionId() { return transactionId; }
    public String getRequestId() { return requestId; }
    public TransactionType getType() { return type; }
    public double getAmount() { return amount; }
    public TransactionStatus getStatus() { return status; }
    public long getTimestampMs() { return timestampMs; }
    public String getDescription() { return description; }
    public String getFailureReason() { return failureReason; }

    protected void setDescription(String desc) { this.description = desc; }

    @Override
    public String toString() {
        return "[" + type + "] Rs" + (int) amount + " " + description
                + " | " + status + " | " + transactionId;
    }
}
package com.lld.library.strategies.fine;

import com.lld.library.entities.BorrowSlip;

public interface FineStrategy {
    public double calculateFine(BorrowSlip borrowSlip);
}

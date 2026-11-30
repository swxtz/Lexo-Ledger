package com.swxtz.lexoledger.domain.exception;

import java.math.BigDecimal;
import java.util.UUID;

public class InsufficientFundsException extends RuntimeException {

    public InsufficientFundsException(UUID walletId, BigDecimal currentBalance, BigDecimal attemptedAmount) {
        super(String.format("Wallet %s has insufficient balance (%s) to cover amount (%s)",
                walletId, currentBalance, attemptedAmount));
    }
}
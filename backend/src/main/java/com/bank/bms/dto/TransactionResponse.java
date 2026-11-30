package com.bank.bms.dto;

import com.bank.bms.model.Transaction;
import com.bank.bms.model.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransactionResponse(
        Long id,
        String referenceCode,
        String accountNumber,
        String holderName,
        TransactionType type,
        BigDecimal amount,
        BigDecimal balanceAfter,
        String description,
        String counterpartyAccount,
        LocalDateTime timestamp
) {
    public static TransactionResponse from(Transaction tx) {
        return new TransactionResponse(
                tx.getId(),
                tx.getReferenceCode(),
                tx.getAccount().getAccountNumber(),
                tx.getAccount().getHolderName(),
                tx.getType(),
                tx.getAmount(),
                tx.getBalanceAfter(),
                tx.getDescription(),
                tx.getCounterpartyAccount(),
                tx.getTimestamp()
        );
    }
}

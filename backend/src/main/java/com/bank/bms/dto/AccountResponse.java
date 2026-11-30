package com.bank.bms.dto;

import com.bank.bms.model.AccountStatus;
import com.bank.bms.model.AccountType;
import com.bank.bms.model.BankAccount;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AccountResponse(
        Long id,
        String accountNumber,
        String holderName,
        String email,
        String phone,
        AccountType accountType,
        BigDecimal balance,
        BigDecimal availableWithdrawalLimit,
        BigDecimal estimatedAnnualInterest,
        String policyDescription,
        AccountStatus status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static AccountResponse from(BankAccount account) {
        return new AccountResponse(
                account.getId(),
                account.getAccountNumber(),
                account.getHolderName(),
                account.getEmail(),
                account.getPhone(),
                account.getAccountType(),
                account.getBalance(),
                account.getAvailableWithdrawalLimit(),
                account.calculateInterest(),
                account.getAccountPolicyDescription(),
                account.getStatus(),
                account.getCreatedAt(),
                account.getUpdatedAt()
        );
    }
}

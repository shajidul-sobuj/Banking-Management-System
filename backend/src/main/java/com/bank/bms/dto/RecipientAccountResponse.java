package com.bank.bms.dto;

import com.bank.bms.model.AccountType;
import com.bank.bms.model.BankAccount;

public record RecipientAccountResponse(
        String accountNumber,
        String holderName,
        AccountType accountType
) {
    public static RecipientAccountResponse from(BankAccount account) {
        return new RecipientAccountResponse(
                account.getAccountNumber(),
                account.getHolderName(),
                account.getAccountType()
        );
    }
}

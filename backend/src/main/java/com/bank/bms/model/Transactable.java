package com.bank.bms.model;

import java.math.BigDecimal;

/**
 * OOP Principle: ABSTRACTION via Interface.
 * Defines the core banking transaction contract implemented by all bank account types.
 */
public interface Transactable {
    void deposit(BigDecimal amount);

    void withdraw(BigDecimal amount);

    BigDecimal calculateInterest();

    BigDecimal getAvailableWithdrawalLimit();
}

package com.bank.bms.model;

import com.bank.bms.exception.InsufficientBalanceException;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * OOP Principles: INHERITANCE & POLYMORPHISM.
 * CurrentAccount extends BankAccount with:
 * - Overdraft facility up to 10,000.00
 * - 0% interest rate (business/checking account)
 */
@Entity
@DiscriminatorValue("CURRENT")
public class CurrentAccount extends BankAccount {

    public static final BigDecimal DEFAULT_OVERDRAFT_LIMIT = new BigDecimal("10000.00");

    @Column(name = "overdraft_limit", precision = 15, scale = 2)
    private BigDecimal overdraftLimit = DEFAULT_OVERDRAFT_LIMIT;

    protected CurrentAccount() {
        super();
    }

    public CurrentAccount(String accountNumber, String holderName, String email, String phone, BigDecimal initialBalance) {
        super(accountNumber, holderName, email, phone, initialBalance);
        this.overdraftLimit = DEFAULT_OVERDRAFT_LIMIT;
    }

    @Override
    public void withdraw(BigDecimal amount) {
        ensureActive();
        validatePositiveAmount(amount);

        BigDecimal limit = overdraftLimit != null ? overdraftLimit : DEFAULT_OVERDRAFT_LIMIT;
        BigDecimal maxWithdrawable = getBalance().add(limit);
        if (amount.compareTo(maxWithdrawable) > 0) {
            throw new InsufficientBalanceException(
                    String.format("Withdrawal exceeds overdraft limit (%.2f). Maximum withdrawable: %.2f",
                            limit, maxWithdrawable)
            );
        }
        setBalanceInternal(getBalance().subtract(amount));
    }

    @Override
    public BigDecimal calculateInterest() {
        return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public BigDecimal getAvailableWithdrawalLimit() {
        BigDecimal limit = overdraftLimit != null ? overdraftLimit : DEFAULT_OVERDRAFT_LIMIT;
        BigDecimal available = getBalance().add(limit);
        return available.compareTo(BigDecimal.ZERO) > 0
                ? available.setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public AccountType getAccountType() {
        return AccountType.CURRENT;
    }

    @Override
    public String getAccountPolicyDescription() {
        return String.format("Overdraft Limit: %.2f | Interest Rate: 0.00%%",
                overdraftLimit != null ? overdraftLimit : DEFAULT_OVERDRAFT_LIMIT);
    }

    public BigDecimal getOverdraftLimit() {
        return overdraftLimit != null ? overdraftLimit : DEFAULT_OVERDRAFT_LIMIT;
    }
}

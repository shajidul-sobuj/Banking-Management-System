package com.bank.bms.model;

import com.bank.bms.exception.InsufficientBalanceException;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * OOP Principles: INHERITANCE & POLYMORPHISM.
 * SavingsAccount extends BankAccount with:
 * - Minimum balance requirement (500.00)
 * - Annual interest rate (4.5%)
 */
@Entity
@DiscriminatorValue("SAVINGS")
public class SavingsAccount extends BankAccount {

    public static final BigDecimal DEFAULT_INTEREST_RATE = new BigDecimal("4.50");
    public static final BigDecimal MINIMUM_BALANCE = new BigDecimal("500.00");

    @Column(name = "interest_rate", precision = 5, scale = 2)
    private BigDecimal interestRate = DEFAULT_INTEREST_RATE;

    @Column(name = "minimum_balance", precision = 15, scale = 2)
    private BigDecimal minimumBalance = MINIMUM_BALANCE;

    protected SavingsAccount() {
        super();
    }

    public SavingsAccount(String accountNumber, String holderName, String email, String phone, BigDecimal initialBalance) {
        super(accountNumber, holderName, email, phone, initialBalance);
        this.interestRate = DEFAULT_INTEREST_RATE;
        this.minimumBalance = MINIMUM_BALANCE;
    }

    @Override
    public void withdraw(BigDecimal amount) {
        ensureActive();
        validatePositiveAmount(amount);

        BigDecimal minBal = minimumBalance != null ? minimumBalance : MINIMUM_BALANCE;
        BigDecimal remaining = getBalance().subtract(amount);
        if (remaining.compareTo(minBal) < 0) {
            throw new InsufficientBalanceException(
                    String.format("Savings account must maintain a minimum balance of %.2f. Available to withdraw: %.2f",
                            minBal, getAvailableWithdrawalLimit())
            );
        }
        setBalanceInternal(remaining);
    }

    @Override
    public BigDecimal calculateInterest() {
        if (getBalance().compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal rate = interestRate != null ? interestRate : DEFAULT_INTEREST_RATE;
        return getBalance()
                .multiply(rate)
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
    }

    @Override
    public BigDecimal getAvailableWithdrawalLimit() {
        BigDecimal minBal = minimumBalance != null ? minimumBalance : MINIMUM_BALANCE;
        BigDecimal available = getBalance().subtract(minBal);
        return available.compareTo(BigDecimal.ZERO) > 0
                ? available.setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public AccountType getAccountType() {
        return AccountType.SAVINGS;
    }

    @Override
    public String getAccountPolicyDescription() {
        return String.format("Interest Rate: %.2f%% | Min Balance: %.2f",
                interestRate != null ? interestRate : DEFAULT_INTEREST_RATE,
                minimumBalance != null ? minimumBalance : MINIMUM_BALANCE);
    }

    public BigDecimal getInterestRate() {
        return interestRate != null ? interestRate : DEFAULT_INTEREST_RATE;
    }

    public BigDecimal getMinimumBalance() {
        return minimumBalance != null ? minimumBalance : MINIMUM_BALANCE;
    }
}

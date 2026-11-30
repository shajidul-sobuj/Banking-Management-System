package com.bank.bms;

import com.bank.bms.dto.*;
import com.bank.bms.exception.AccountFrozenException;
import com.bank.bms.exception.AccountNotFoundException;
import com.bank.bms.exception.InsufficientBalanceException;
import com.bank.bms.exception.InvalidAmountException;
import com.bank.bms.model.AccountStatus;
import com.bank.bms.model.AccountType;
import com.bank.bms.service.BankService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:testbankdb;DB_CLOSE_DELAY=-1",
        "bms.storage.logs-dir=target/test-storage/logs",
        "bms.storage.statements-dir=target/test-storage/statements"
})
@Transactional
class BankServiceTest {

    @Autowired
    private BankService bankService;

    @Test
    void testCrudAndPolymorphicSavingsAndCurrentRules() {
        // CREATE SavingsAccount
        AccountResponse savings = bankService.createAccount(new CreateAccountRequest(
                "Ayesha Rahman", "ayesha@test.com", "+8801700000001",
                AccountType.SAVINGS, new BigDecimal("2000.00")));
        assertNotNull(savings.id());
        assertEquals(AccountType.SAVINGS, savings.accountType());
        assertEquals(new BigDecimal("2000.00"), savings.balance());

        // CREATE CurrentAccount
        AccountResponse current = bankService.createAccount(new CreateAccountRequest(
                "Karim Enterprise", "karim@test.com", "+8801700000002",
                AccountType.CURRENT, new BigDecimal("1000.00")));
        assertEquals(AccountType.CURRENT, current.accountType());

        // Polymorphism check 1: SavingsAccount enforces min balance of 500
        assertThrows(InsufficientBalanceException.class, () ->
                bankService.withdraw(new TransactionRequest(
                        savings.accountNumber(), new BigDecimal("1600.00"), "Over min balance")));

        // Polymorphism check 2: CurrentAccount allows overdraft up to 10,000
        TransactionResponse overdraftTx = bankService.withdraw(new TransactionRequest(
                current.accountNumber(), new BigDecimal("3000.00"), "Overdraft withdrawal"));
        assertEquals(new BigDecimal("-2000.00"), overdraftTx.balanceAfter());

        // Polymorphism check 3: Interest applies to Savings (4.5%) but throws for Current (0%)
        AccountResponse afterInterest = bankService.applyInterest(savings.id());
        assertEquals(new BigDecimal("2090.00"), afterInterest.balance());
        assertThrows(InvalidAmountException.class, () -> bankService.applyInterest(current.id()));

        // UPDATE account to FROZEN and verify AccountFrozenException
        AccountResponse frozen = bankService.updateAccount(savings.id(), new UpdateAccountRequest(
                "Ayesha Rahman", "ayesha@test.com", "+8801700000001", AccountStatus.FROZEN));
        assertEquals(AccountStatus.FROZEN, frozen.status());

        assertThrows(AccountFrozenException.class, () ->
                bankService.deposit(new TransactionRequest(
                        savings.accountNumber(), new BigDecimal("100.00"), "Should fail")));

        // File Handling check: statement export & audit logs
        byte[] csv = bankService.exportStatement(savings.id(), "csv");
        String csvText = new String(csv, StandardCharsets.UTF_8);
        assertTrue(csvText.contains("Ayesha Rahman"));
        assertTrue(csvText.contains(savings.accountNumber()));
        List<String> logs = bankService.getAuditLogs(20);
        assertFalse(logs.isEmpty());

        // DELETE account and verify AccountNotFoundException
        bankService.deleteAccount(savings.id());
        assertThrows(AccountNotFoundException.class, () -> bankService.getAccountById(savings.id()));
    }
}

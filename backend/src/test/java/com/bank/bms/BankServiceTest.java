package com.bank.bms;

import com.bank.bms.dto.*;
import com.bank.bms.exception.*;
import com.bank.bms.model.AccountStatus;
import com.bank.bms.model.AccountType;
import com.bank.bms.model.AppUser;
import com.bank.bms.model.Role;
import com.bank.bms.service.AuthService;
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

    @Autowired
    private AuthService authService;

    @Test
    void testCrudPolymorphismAndRoleBasedAccess() {
        AppUser admin = authService.ensureSeedUser(
                "Admin", "admin@test.com", "+8801700000000", "admin123", Role.ADMIN);

        // Register a customer -> creates AppUser + initial SavingsAccount
        AuthResponse registered = authService.registerCustomer(new RegisterRequest(
                "Ayesha Rahman", "ayesha@test.com", "+8801700000001", "secret123",
                AccountType.SAVINGS, new BigDecimal("2000.00")));
        assertNotNull(registered.token());
        assertEquals(Role.USER, registered.user().role());

        // Login with valid & invalid password
        AuthResponse loggedIn = authService.login(new LoginRequest("ayesha@test.com", "secret123"));
        AppUser customer = authService.authenticate("Bearer " + loggedIn.token());
        assertEquals("ayesha@test.com", customer.getEmail());

        assertThrows(UnauthorizedException.class, () ->
                authService.login(new LoginRequest("ayesha@test.com", "wrongpass")));

        // Customer sees only their own account
        List<AccountResponse> customerAccounts = bankService.getAccountsForUser(customer);
        assertEquals(1, customerAccounts.size());
        AccountResponse savings = customerAccounts.get(0);

        // Admin creates a CurrentAccount for another customer
        AccountResponse current = bankService.createAccountForUser(new CreateAccountRequest(
                "Karim Enterprise", "karim@test.com", "+8801700000002",
                AccountType.CURRENT, new BigDecimal("1000.00")), admin);

        // Role-based security checks: Customer cannot access Karim's account, audit logs, or delete accounts
        assertThrows(ForbiddenAccessException.class, () ->
                bankService.getAccountByIdForUser(current.id(), customer));
        assertThrows(ForbiddenAccessException.class, () ->
                bankService.getAuditLogsForUser(10, customer));
        assertThrows(ForbiddenAccessException.class, () ->
                bankService.deleteAccountForUser(savings.id(), customer));

        // Polymorphism check 1: SavingsAccount enforces min balance of 500
        assertThrows(InsufficientBalanceException.class, () ->
                bankService.withdrawForUser(new TransactionRequest(
                        savings.accountNumber(), new BigDecimal("1600.00"), "Over min balance"), customer));

        // Polymorphism check 2: CurrentAccount allows overdraft up to 10,000
        TransactionResponse overdraftTx = bankService.withdrawForUser(new TransactionRequest(
                current.accountNumber(), new BigDecimal("3000.00"), "Overdraft withdrawal"), admin);
        assertEquals(new BigDecimal("-2000.00"), overdraftTx.balanceAfter());

        // Customer CAN transfer from own account to Karim's valid account (<= balance)
        List<TransactionResponse> transferTxs = bankService.transferForUser(new TransferRequest(
                savings.accountNumber(), current.accountNumber(), new BigDecimal("500.00"), "Payment"), customer);
        assertEquals(2, transferTxs.size());
        assertEquals(new BigDecimal("1500.00"), transferTxs.get(0).balanceAfter());

        // Transferring MORE than current balance must fail (even on CurrentAccount)
        assertThrows(InsufficientBalanceException.class, () ->
                bankService.transferForUser(new TransferRequest(
                        savings.accountNumber(), current.accountNumber(), new BigDecimal("1600.00"), "Too much"), customer));

        // Transferring to an invalid/non-existent account number must fail with clear message
        AccountNotFoundException invalidDestEx = assertThrows(AccountNotFoundException.class, () ->
                bankService.transferForUser(new TransferRequest(
                        savings.accountNumber(), "SAV-000000", new BigDecimal("100.00"), "Invalid acc"), customer));
        assertTrue(invalidDestEx.getMessage().contains("Invalid recipient account number"));

        // Polymorphism check 3: Admin applies interest to Savings (4.5%) but Current throws
        AccountResponse afterInterest = bankService.applyInterestForUser(savings.id(), admin);
        assertEquals(new BigDecimal("1567.50"), afterInterest.balance());
        assertThrows(InvalidAmountException.class, () -> bankService.applyInterestForUser(current.id(), admin));

        // Admin freezes savings account -> deposit throws AccountFrozenException
        AccountResponse frozen = bankService.updateAccountForUser(savings.id(), new UpdateAccountRequest(
                "Ayesha Rahman", "ayesha@test.com", "+8801700000001", AccountStatus.FROZEN), admin);
        assertEquals(AccountStatus.FROZEN, frozen.status());

        assertThrows(AccountFrozenException.class, () ->
                bankService.depositForUser(new TransactionRequest(
                        savings.accountNumber(), new BigDecimal("100.00"), "Should fail"), customer));

        // File Handling check: statement export & admin audit logs
        byte[] csv = bankService.exportStatementForUser(savings.id(), "csv", customer);
        String csvText = new String(csv, StandardCharsets.UTF_8);
        assertTrue(csvText.contains("Ayesha Rahman"));
        assertFalse(bankService.getAuditLogsForUser(20, admin).isEmpty());

        // Admin deletes account -> AccountNotFoundException
        bankService.deleteAccountForUser(savings.id(), admin);
        assertThrows(AccountNotFoundException.class, () -> bankService.getAccountByIdForUser(savings.id(), admin));
    }
}

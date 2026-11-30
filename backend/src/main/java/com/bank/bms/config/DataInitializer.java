package com.bank.bms.config;

import com.bank.bms.dto.AccountResponse;
import com.bank.bms.dto.CreateAccountRequest;
import com.bank.bms.dto.TransactionRequest;
import com.bank.bms.dto.TransferRequest;
import com.bank.bms.model.AccountType;
import com.bank.bms.model.AppUser;
import com.bank.bms.model.Role;
import com.bank.bms.repository.BankAccountRepository;
import com.bank.bms.service.AuthService;
import com.bank.bms.service.BankService;
import jakarta.annotation.PostConstruct;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
@Profile("!test")
public class DataInitializer {

    private final BankAccountRepository accountRepository;
    private final BankService bankService;
    private final AuthService authService;

    public DataInitializer(BankAccountRepository accountRepository,
                           BankService bankService,
                           AuthService authService) {
        this.accountRepository = accountRepository;
        this.bankService = bankService;
        this.authService = authService;
    }

    @PostConstruct
    public void seedSampleData() {
        // Seed default Admin and Demo Customer logins before Tomcat opens HTTP port
        AppUser admin = authService.ensureSeedUser(
                "Bank Administrator",
                "admin@dattaparabank.com",
                "+8801700000000",
                "admin123",
                Role.ADMIN
        );

        authService.ensureSeedUser(
                "Tanvir Ahmed",
                "tanvir.ahmed@example.com",
                "+8801711000101",
                "user123",
                Role.USER
        );

        authService.ensureSeedUser(
                "Nusrat Jahan",
                "nusrat.jahan@example.com",
                "+8801811000202",
                "user123",
                Role.USER
        );

        authService.ensureSeedUser(
                "Rafiqul Islam",
                "rafiqul.islam@example.com",
                "+8801911000303",
                "user123",
                Role.USER
        );

        if (accountRepository.count() > 0) {
            return;
        }

        AccountResponse acc1 = bankService.createAccountForUser(new CreateAccountRequest(
                "Tanvir Ahmed",
                "tanvir.ahmed@example.com",
                "+8801711000101",
                AccountType.SAVINGS,
                new BigDecimal("25000.00")
        ), admin);

        AccountResponse acc2 = bankService.createAccountForUser(new CreateAccountRequest(
                "Nusrat Jahan",
                "nusrat.jahan@example.com",
                "+8801811000202",
                AccountType.CURRENT,
                new BigDecimal("48000.00")
        ), admin);

        AccountResponse acc3 = bankService.createAccountForUser(new CreateAccountRequest(
                "Rafiqul Islam",
                "rafiqul.islam@example.com",
                "+8801911000303",
                AccountType.SAVINGS,
                new BigDecimal("12500.00")
        ), admin);

        bankService.depositForUser(new TransactionRequest(
                acc1.accountNumber(), new BigDecimal("5000.00"), "Monthly salary credit"), admin);
        bankService.withdrawForUser(new TransactionRequest(
                acc2.accountNumber(), new BigDecimal("3500.00"), "Office supplies payment"), admin);
        bankService.transferForUser(new TransferRequest(
                acc2.accountNumber(), acc3.accountNumber(), new BigDecimal("4500.00"), "Vendor invoice settlement"), admin);
    }
}

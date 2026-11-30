package com.bank.bms.config;

import com.bank.bms.dto.AccountResponse;
import com.bank.bms.dto.CreateAccountRequest;
import com.bank.bms.dto.TransactionRequest;
import com.bank.bms.dto.TransferRequest;
import com.bank.bms.model.AccountType;
import com.bank.bms.repository.BankAccountRepository;
import com.bank.bms.service.BankService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.math.BigDecimal;

@Configuration
@Profile("!test")
public class DataInitializer {

    @Bean
    CommandLineRunner seedSampleData(BankAccountRepository accountRepository, BankService bankService) {
        return args -> {
            if (accountRepository.count() > 0) {
                return;
            }

            AccountResponse acc1 = bankService.createAccount(new CreateAccountRequest(
                    "Tanvir Ahmed",
                    "tanvir.ahmed@example.com",
                    "+8801711000101",
                    AccountType.SAVINGS,
                    new BigDecimal("25000.00")
            ));

            AccountResponse acc2 = bankService.createAccount(new CreateAccountRequest(
                    "Nusrat Jahan",
                    "nusrat.jahan@example.com",
                    "+8801811000202",
                    AccountType.CURRENT,
                    new BigDecimal("48000.00")
            ));

            AccountResponse acc3 = bankService.createAccount(new CreateAccountRequest(
                    "Rafiqul Islam",
                    "rafiqul.islam@example.com",
                    "+8801911000303",
                    AccountType.SAVINGS,
                    new BigDecimal("12500.00")
            ));

            bankService.deposit(new TransactionRequest(
                    acc1.accountNumber(), new BigDecimal("5000.00"), "Monthly salary credit"));
            bankService.withdraw(new TransactionRequest(
                    acc2.accountNumber(), new BigDecimal("3500.00"), "Office supplies payment"));
            bankService.transfer(new TransferRequest(
                    acc2.accountNumber(), acc3.accountNumber(), new BigDecimal("4500.00"), "Vendor invoice settlement"));
        };
    }
}

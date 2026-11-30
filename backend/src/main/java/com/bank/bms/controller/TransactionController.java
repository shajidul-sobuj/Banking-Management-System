package com.bank.bms.controller;

import com.bank.bms.dto.TransactionRequest;
import com.bank.bms.dto.TransactionResponse;
import com.bank.bms.dto.TransferRequest;
import com.bank.bms.model.AppUser;
import com.bank.bms.service.AuthService;
import com.bank.bms.service.BankService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    private final BankService bankService;
    private final AuthService authService;

    public TransactionController(BankService bankService, AuthService authService) {
        this.bankService = bankService;
        this.authService = authService;
    }

    @GetMapping
    public ResponseEntity<List<TransactionResponse>> getAllTransactions(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        AppUser actor = authService.authenticate(authHeader);
        return ResponseEntity.ok(bankService.getTransactionsForUser(actor));
    }

    @PostMapping("/deposit")
    public ResponseEntity<TransactionResponse> deposit(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @Valid @RequestBody TransactionRequest request) {
        AppUser actor = authService.authenticate(authHeader);
        return ResponseEntity.ok(bankService.depositForUser(request, actor));
    }

    @PostMapping("/withdraw")
    public ResponseEntity<TransactionResponse> withdraw(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @Valid @RequestBody TransactionRequest request) {
        AppUser actor = authService.authenticate(authHeader);
        return ResponseEntity.ok(bankService.withdrawForUser(request, actor));
    }

    @PostMapping("/transfer")
    public ResponseEntity<List<TransactionResponse>> transfer(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @Valid @RequestBody TransferRequest request) {
        AppUser actor = authService.authenticate(authHeader);
        return ResponseEntity.ok(bankService.transferForUser(request, actor));
    }
}

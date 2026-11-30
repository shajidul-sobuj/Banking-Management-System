package com.bank.bms.controller;

import com.bank.bms.dto.*;
import com.bank.bms.service.BankService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final BankService bankService;

    public AccountController(BankService bankService) {
        this.bankService = bankService;
    }

    @PostMapping
    public ResponseEntity<AccountResponse> createAccount(@Valid @RequestBody CreateAccountRequest request) {
        AccountResponse created = bankService.createAccount(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public ResponseEntity<List<AccountResponse>> getAllAccounts() {
        return ResponseEntity.ok(bankService.getAllAccounts());
    }

    @GetMapping("/summary")
    public ResponseEntity<DashboardSummaryResponse> getSummary() {
        return ResponseEntity.ok(bankService.getDashboardSummary());
    }

    @GetMapping("/audit-logs")
    public ResponseEntity<Map<String, Object>> getAuditLogs(
            @RequestParam(defaultValue = "50") int limit) {
        List<String> logs = bankService.getAuditLogs(limit);
        return ResponseEntity.ok(Map.of(
                "file", "storage/logs/bank-audit.log",
                "count", logs.size(),
                "entries", logs
        ));
    }

    @GetMapping("/{id}")
    public ResponseEntity<AccountResponse> getAccountById(@PathVariable Long id) {
        return ResponseEntity.ok(bankService.getAccountById(id));
    }

    @GetMapping("/number/{accountNumber}")
    public ResponseEntity<AccountResponse> getAccountByNumber(@PathVariable String accountNumber) {
        return ResponseEntity.ok(bankService.getAccountByNumber(accountNumber));
    }

    @PutMapping("/{id}")
    public ResponseEntity<AccountResponse> updateAccount(@PathVariable Long id,
                                                         @Valid @RequestBody UpdateAccountRequest request) {
        return ResponseEntity.ok(bankService.updateAccount(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteAccount(@PathVariable Long id) {
        bankService.deleteAccount(id);
        return ResponseEntity.ok(Map.of("message", "Account deleted successfully."));
    }

    @PostMapping("/{id}/apply-interest")
    public ResponseEntity<AccountResponse> applyInterest(@PathVariable Long id) {
        return ResponseEntity.ok(bankService.applyInterest(id));
    }

    @GetMapping("/{id}/transactions")
    public ResponseEntity<List<TransactionResponse>> getAccountTransactions(@PathVariable Long id) {
        return ResponseEntity.ok(bankService.getTransactionsForAccount(id));
    }

    @GetMapping("/{id}/statement")
    public ResponseEntity<byte[]> downloadStatement(@PathVariable Long id,
                                                    @RequestParam(defaultValue = "txt") String format) {
        AccountResponse account = bankService.getAccountById(id);
        byte[] fileBytes = bankService.exportStatement(id, format);

        boolean isCsv = "csv".equalsIgnoreCase(format);
        String ext = isCsv ? "csv" : "txt";
        MediaType mediaType = isCsv ? MediaType.parseMediaType("text/csv") : MediaType.TEXT_PLAIN;
        String filename = "statement_" + account.accountNumber() + "." + ext;

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(mediaType)
                .body(fileBytes);
    }
}

package com.bank.bms.controller;

import com.bank.bms.dto.*;
import com.bank.bms.model.AppUser;
import com.bank.bms.service.AuthService;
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
    private final AuthService authService;

    public AccountController(BankService bankService, AuthService authService) {
        this.bankService = bankService;
        this.authService = authService;
    }

    @PostMapping
    public ResponseEntity<AccountResponse> createAccount(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @Valid @RequestBody CreateAccountRequest request) {
        AppUser actor = authService.authenticate(authHeader);
        AccountResponse created = bankService.createAccountForUser(request, actor);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public ResponseEntity<List<AccountResponse>> getAccounts(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        AppUser actor = authService.authenticate(authHeader);
        return ResponseEntity.ok(bankService.getAccountsForUser(actor));
    }

    @GetMapping("/recipients")
    public ResponseEntity<List<RecipientAccountResponse>> getRecipients(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        AppUser actor = authService.authenticate(authHeader);
        authService.requireAdmin(actor);
        return ResponseEntity.ok(bankService.getTransferRecipients());
    }

    @GetMapping("/summary")
    public ResponseEntity<DashboardSummaryResponse> getSummary(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        AppUser actor = authService.authenticate(authHeader);
        return ResponseEntity.ok(bankService.getDashboardSummaryForUser(actor));
    }

    @GetMapping("/audit-logs")
    public ResponseEntity<Map<String, Object>> getAuditLogs(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestParam(defaultValue = "50") int limit) {
        AppUser actor = authService.authenticate(authHeader);
        List<String> logs = bankService.getAuditLogsForUser(limit, actor);
        return ResponseEntity.ok(Map.of(
                "file", "storage/logs/bank-audit.log",
                "count", logs.size(),
                "entries", logs
        ));
    }

    @GetMapping("/{id}")
    public ResponseEntity<AccountResponse> getAccountById(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable Long id) {
        AppUser actor = authService.authenticate(authHeader);
        return ResponseEntity.ok(bankService.getAccountByIdForUser(id, actor));
    }

    @GetMapping("/number/{accountNumber}")
    public ResponseEntity<AccountResponse> getAccountByNumber(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable String accountNumber) {
        AppUser actor = authService.authenticate(authHeader);
        return ResponseEntity.ok(bankService.getAccountByNumberForUser(accountNumber, actor));
    }

    @PutMapping("/{id}")
    public ResponseEntity<AccountResponse> updateAccount(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable Long id,
            @Valid @RequestBody UpdateAccountRequest request) {
        AppUser actor = authService.authenticate(authHeader);
        return ResponseEntity.ok(bankService.updateAccountForUser(id, request, actor));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteAccount(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable Long id) {
        AppUser actor = authService.authenticate(authHeader);
        bankService.deleteAccountForUser(id, actor);
        return ResponseEntity.ok(Map.of("message", "Account deleted successfully."));
    }

    @PostMapping("/{id}/apply-interest")
    public ResponseEntity<AccountResponse> applyInterest(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable Long id) {
        AppUser actor = authService.authenticate(authHeader);
        return ResponseEntity.ok(bankService.applyInterestForUser(id, actor));
    }

    @GetMapping("/{id}/transactions")
    public ResponseEntity<List<TransactionResponse>> getAccountTransactions(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable Long id) {
        AppUser actor = authService.authenticate(authHeader);
        return ResponseEntity.ok(bankService.getTransactionsForAccount(id, actor));
    }

    @GetMapping("/{id}/statement")
    public ResponseEntity<byte[]> downloadStatement(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable Long id,
            @RequestParam(defaultValue = "txt") String format) {
        AppUser actor = authService.authenticate(authHeader);
        AccountResponse account = bankService.getAccountByIdForUser(id, actor);
        byte[] fileBytes = bankService.exportStatementForUser(id, format, actor);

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

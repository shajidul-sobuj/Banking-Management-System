package com.bank.bms.service;

import com.bank.bms.dto.*;
import com.bank.bms.exception.AccountNotFoundException;
import com.bank.bms.exception.DuplicateEmailException;
import com.bank.bms.exception.InvalidAmountException;
import com.bank.bms.model.*;
import com.bank.bms.repository.BankAccountRepository;
import com.bank.bms.repository.TransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.util.List;
import java.util.UUID;

@Service
public class BankService {

    private final BankAccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final FileHandlingService fileHandlingService;
    private final SecureRandom random = new SecureRandom();

    public BankService(BankAccountRepository accountRepository,
                       TransactionRepository transactionRepository,
                       FileHandlingService fileHandlingService) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.fileHandlingService = fileHandlingService;
    }

    // ==================== CRUD OPERATIONS ====================

    @Transactional
    public AccountResponse createAccount(CreateAccountRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (accountRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateEmailException("An account with email '" + normalizedEmail + "' already exists.");
        }

        BigDecimal initialDeposit = request.initialDeposit().setScale(2, RoundingMode.HALF_UP);
        if (request.accountType() == AccountType.SAVINGS
                && initialDeposit.compareTo(SavingsAccount.MINIMUM_BALANCE) < 0) {
            throw new InvalidAmountException(
                    String.format("Savings account requires an initial deposit of at least %.2f.",
                            SavingsAccount.MINIMUM_BALANCE)
            );
        }

        String accountNumber = generateUniqueAccountNumber(request.accountType());

        // Polymorphic instantiation based on AccountType
        BankAccount account = switch (request.accountType()) {
            case SAVINGS -> new SavingsAccount(
                    accountNumber, request.holderName().trim(), normalizedEmail, request.phone().trim(), initialDeposit);
            case CURRENT -> new CurrentAccount(
                    accountNumber, request.holderName().trim(), normalizedEmail, request.phone().trim(), initialDeposit);
        };

        BankAccount saved = accountRepository.save(account);

        if (initialDeposit.compareTo(BigDecimal.ZERO) > 0) {
            Transaction openingTx = new Transaction(
                    generateRefCode(),
                    saved,
                    TransactionType.DEPOSIT,
                    initialDeposit,
                    saved.getBalance(),
                    "Opening account deposit",
                    null
            );
            transactionRepository.save(openingTx);
        }

        fileHandlingService.appendAuditLog("ACCOUNT_CREATED",
                String.format("Acc=%s | Type=%s | Holder=%s | InitialBalance=%.2f",
                        saved.getAccountNumber(), saved.getAccountType(), saved.getHolderName(), saved.getBalance()));

        return AccountResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> getAllAccounts() {
        return accountRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(AccountResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public AccountResponse getAccountById(Long id) {
        BankAccount account = findAccountOrThrow(id);
        return AccountResponse.from(account);
    }

    @Transactional(readOnly = true)
    public AccountResponse getAccountByNumber(String accountNumber) {
        BankAccount account = findByAccountNumberOrThrow(accountNumber);
        return AccountResponse.from(account);
    }

    @Transactional
    public AccountResponse updateAccount(Long id, UpdateAccountRequest request) {
        BankAccount account = findAccountOrThrow(id);
        String normalizedEmail = request.email().trim().toLowerCase();

        if (accountRepository.existsByEmailIgnoreCaseAndIdNot(normalizedEmail, id)) {
            throw new DuplicateEmailException("Another account already uses email '" + normalizedEmail + "'.");
        }

        account.setHolderName(request.holderName().trim());
        account.setEmail(normalizedEmail);
        account.setPhone(request.phone().trim());
        account.setStatus(request.status());

        BankAccount updated = accountRepository.save(account);

        fileHandlingService.appendAuditLog("ACCOUNT_UPDATED",
                String.format("Acc=%s | Holder=%s | Status=%s",
                        updated.getAccountNumber(), updated.getHolderName(), updated.getStatus()));

        return AccountResponse.from(updated);
    }

    @Transactional
    public void deleteAccount(Long id) {
        BankAccount account = findAccountOrThrow(id);
        String accNum = account.getAccountNumber();
        String holder = account.getHolderName();

        accountRepository.delete(account);

        fileHandlingService.appendAuditLog("ACCOUNT_DELETED",
                String.format("Acc=%s | Holder=%s", accNum, holder));
    }

    // ==================== BANKING TRANSACTIONS ====================

    @Transactional
    public TransactionResponse deposit(TransactionRequest request) {
        BankAccount account = findByAccountNumberOrThrow(request.accountNumber());
        BigDecimal amount = request.amount().setScale(2, RoundingMode.HALF_UP);

        account.deposit(amount);
        accountRepository.save(account);

        String note = (request.description() == null || request.description().isBlank())
                ? "Cash deposit"
                : request.description().trim();

        Transaction tx = transactionRepository.save(new Transaction(
                generateRefCode(),
                account,
                TransactionType.DEPOSIT,
                amount,
                account.getBalance(),
                note,
                null
        ));

        fileHandlingService.appendAuditLog("DEPOSIT",
                String.format("Acc=%s | Amount=+%.2f | NewBalance=%.2f | Ref=%s",
                        account.getAccountNumber(), amount, account.getBalance(), tx.getReferenceCode()));

        return TransactionResponse.from(tx);
    }

    @Transactional
    public TransactionResponse withdraw(TransactionRequest request) {
        BankAccount account = findByAccountNumberOrThrow(request.accountNumber());
        BigDecimal amount = request.amount().setScale(2, RoundingMode.HALF_UP);

        // Polymorphic call: SavingsAccount enforces min balance, CurrentAccount allows overdraft
        account.withdraw(amount);
        accountRepository.save(account);

        String note = (request.description() == null || request.description().isBlank())
                ? "Cash withdrawal"
                : request.description().trim();

        Transaction tx = transactionRepository.save(new Transaction(
                generateRefCode(),
                account,
                TransactionType.WITHDRAWAL,
                amount,
                account.getBalance(),
                note,
                null
        ));

        fileHandlingService.appendAuditLog("WITHDRAWAL",
                String.format("Acc=%s | Amount=-%.2f | NewBalance=%.2f | Ref=%s",
                        account.getAccountNumber(), amount, account.getBalance(), tx.getReferenceCode()));

        return TransactionResponse.from(tx);
    }

    @Transactional
    public List<TransactionResponse> transfer(TransferRequest request) {
        if (request.fromAccountNumber().trim().equalsIgnoreCase(request.toAccountNumber().trim())) {
            throw new InvalidAmountException("Source and destination accounts cannot be the same.");
        }

        BankAccount source = findByAccountNumberOrThrow(request.fromAccountNumber());
        BankAccount destination = findByAccountNumberOrThrow(request.toAccountNumber());
        BigDecimal amount = request.amount().setScale(2, RoundingMode.HALF_UP);

        // Polymorphic withdraw & deposit
        source.withdraw(amount);
        destination.deposit(amount);

        accountRepository.save(source);
        accountRepository.save(destination);

        String note = (request.description() == null || request.description().isBlank())
                ? "Fund transfer"
                : request.description().trim();

        Transaction outTx = transactionRepository.save(new Transaction(
                generateRefCode(),
                source,
                TransactionType.TRANSFER_OUT,
                amount,
                source.getBalance(),
                note + " -> " + destination.getHolderName(),
                destination.getAccountNumber()
        ));

        Transaction inTx = transactionRepository.save(new Transaction(
                generateRefCode(),
                destination,
                TransactionType.TRANSFER_IN,
                amount,
                destination.getBalance(),
                note + " <- " + source.getHolderName(),
                source.getAccountNumber()
        ));

        fileHandlingService.appendAuditLog("TRANSFER",
                String.format("From=%s -> To=%s | Amount=%.2f | RefOut=%s",
                        source.getAccountNumber(), destination.getAccountNumber(), amount, outTx.getReferenceCode()));

        return List.of(TransactionResponse.from(outTx), TransactionResponse.from(inTx));
    }

    @Transactional
    public AccountResponse applyInterest(Long id) {
        BankAccount account = findAccountOrThrow(id);
        BigDecimal interest = account.calculateInterest();

        if (interest.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidAmountException(
                    "No interest is applicable for " + account.getAccountType() + " account " + account.getAccountNumber() + "."
            );
        }

        account.deposit(interest);
        BankAccount updated = accountRepository.save(account);

        Transaction tx = transactionRepository.save(new Transaction(
                generateRefCode(),
                updated,
                TransactionType.INTEREST,
                interest,
                updated.getBalance(),
                "Annual interest credited (" + updated.getAccountPolicyDescription() + ")",
                null
        ));

        fileHandlingService.appendAuditLog("INTEREST_CREDIT",
                String.format("Acc=%s | Interest=+%.2f | NewBalance=%.2f | Ref=%s",
                        updated.getAccountNumber(), interest, updated.getBalance(), tx.getReferenceCode()));

        return AccountResponse.from(updated);
    }

    // ==================== QUERIES, SUMMARY & FILE EXPORTS ====================

    @Transactional(readOnly = true)
    public List<TransactionResponse> getAllTransactions() {
        return transactionRepository.findAllByOrderByTimestampDesc()
                .stream()
                .map(TransactionResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> getTransactionsForAccount(Long accountId) {
        findAccountOrThrow(accountId);
        return transactionRepository.findByAccountIdOrderByTimestampDesc(accountId)
                .stream()
                .map(TransactionResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public DashboardSummaryResponse getDashboardSummary() {
        List<BankAccount> accounts = accountRepository.findAll();
        long active = accounts.stream().filter(a -> a.getStatus() == AccountStatus.ACTIVE).count();
        long savings = accounts.stream().filter(a -> a.getAccountType() == AccountType.SAVINGS).count();
        long current = accounts.stream().filter(a -> a.getAccountType() == AccountType.CURRENT).count();
        BigDecimal totalBalance = accounts.stream()
                .map(BankAccount::getBalance)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        return new DashboardSummaryResponse(
                accounts.size(),
                active,
                savings,
                current,
                totalBalance,
                transactionRepository.count()
        );
    }

    @Transactional(readOnly = true)
    public byte[] exportStatement(Long accountId, String format) {
        BankAccount account = findAccountOrThrow(accountId);
        List<Transaction> transactions = transactionRepository.findByAccountIdOrderByTimestampDesc(accountId);
        return fileHandlingService.generateAccountStatement(account, transactions, format);
    }

    public List<String> getAuditLogs(int limit) {
        return fileHandlingService.readRecentAuditLogs(limit);
    }

    // ==================== HELPERS ====================

    private BankAccount findAccountOrThrow(Long id) {
        return accountRepository.findById(id)
                .orElseThrow(() -> new AccountNotFoundException("Bank account with ID " + id + " was not found."));
    }

    private BankAccount findByAccountNumberOrThrow(String accountNumber) {
        return accountRepository.findByAccountNumber(accountNumber.trim())
                .orElseThrow(() -> new AccountNotFoundException("Bank account '" + accountNumber + "' was not found."));
    }

    private String generateUniqueAccountNumber(AccountType type) {
        String prefix = type == AccountType.SAVINGS ? "SAV" : "CUR";
        String accNum;
        do {
            int number = 100000 + random.nextInt(900000);
            accNum = prefix + "-" + number;
        } while (accountRepository.existsByAccountNumber(accNum));
        return accNum;
    }

    private String generateRefCode() {
        return "TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}

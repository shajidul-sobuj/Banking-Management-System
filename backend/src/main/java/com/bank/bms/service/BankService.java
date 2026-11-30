package com.bank.bms.service;

import com.bank.bms.dto.*;
import com.bank.bms.exception.AccountNotFoundException;
import com.bank.bms.exception.ForbiddenAccessException;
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
    public AccountResponse createAccountForUser(CreateAccountRequest request, AppUser actor) {
        String effectiveEmail = (actor != null && actor.getRole() == Role.USER)
                ? actor.getEmail().trim().toLowerCase()
                : request.email().trim().toLowerCase();

        BigDecimal initialDeposit = request.initialDeposit().setScale(2, RoundingMode.HALF_UP);
        if (request.accountType() == AccountType.SAVINGS
                && initialDeposit.compareTo(SavingsAccount.MINIMUM_BALANCE) < 0) {
            throw new InvalidAmountException(
                    String.format("Savings account requires an initial deposit of at least %.2f.",
                            SavingsAccount.MINIMUM_BALANCE)
            );
        }

        String accountNumber = generateUniqueAccountNumber(request.accountType());

        BankAccount account = switch (request.accountType()) {
            case SAVINGS -> new SavingsAccount(
                    accountNumber, request.holderName().trim(), effectiveEmail, request.phone().trim(), initialDeposit);
            case CURRENT -> new CurrentAccount(
                    accountNumber, request.holderName().trim(), effectiveEmail, request.phone().trim(), initialDeposit);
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

        String actorTag = actor != null ? actor.getRole() + ":" + actor.getEmail() : "SYSTEM";
        fileHandlingService.appendAuditLog("ACCOUNT_CREATED",
                String.format("By=%s | Acc=%s | Type=%s | Holder=%s | InitialBalance=%.2f",
                        actorTag, saved.getAccountNumber(), saved.getAccountType(), saved.getHolderName(), saved.getBalance()));

        return AccountResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> getAccountsForUser(AppUser actor) {
        List<BankAccount> list = isAdmin(actor)
                ? accountRepository.findAllByOrderByCreatedAtDesc()
                : accountRepository.findByEmailIgnoreCaseOrderByCreatedAtDesc(actor.getEmail());

        return list.stream().map(AccountResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<RecipientAccountResponse> getTransferRecipients() {
        return accountRepository.findByStatusOrderByHolderNameAsc(AccountStatus.ACTIVE)
                .stream()
                .map(RecipientAccountResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public AccountResponse getAccountByIdForUser(Long id, AppUser actor) {
        BankAccount account = findAccountOrThrow(id);
        ensureCanAccess(account, actor);
        return AccountResponse.from(account);
    }

    @Transactional(readOnly = true)
    public AccountResponse getAccountByNumberForUser(String accountNumber, AppUser actor) {
        BankAccount account = findByAccountNumberOrThrow(accountNumber);
        ensureCanAccess(account, actor);
        return AccountResponse.from(account);
    }

    @Transactional
    public AccountResponse updateAccountForUser(Long id, UpdateAccountRequest request, AppUser actor) {
        BankAccount account = findAccountOrThrow(id);
        ensureCanAccess(account, actor);

        account.setHolderName(request.holderName().trim());
        account.setPhone(request.phone().trim());

        if (isAdmin(actor)) {
            account.setEmail(request.email().trim().toLowerCase());
            account.setStatus(request.status());
        } else if (request.status() != null && request.status() != account.getStatus()) {
            throw new ForbiddenAccessException("Only administrators can change account status.");
        }

        BankAccount updated = accountRepository.save(account);

        fileHandlingService.appendAuditLog("ACCOUNT_UPDATED",
                String.format("By=%s | Acc=%s | Holder=%s | Status=%s",
                        actor.getEmail(), updated.getAccountNumber(), updated.getHolderName(), updated.getStatus()));

        return AccountResponse.from(updated);
    }

    @Transactional
    public void deleteAccountForUser(Long id, AppUser actor) {
        requireAdmin(actor, "Only administrators can delete bank accounts.");
        BankAccount account = findAccountOrThrow(id);
        String accNum = account.getAccountNumber();
        String holder = account.getHolderName();

        accountRepository.delete(account);

        fileHandlingService.appendAuditLog("ACCOUNT_DELETED",
                String.format("By=%s | Acc=%s | Holder=%s", actor.getEmail(), accNum, holder));
    }

    // ==================== BANKING TRANSACTIONS ====================

    @Transactional
    public TransactionResponse depositForUser(TransactionRequest request, AppUser actor) {
        BankAccount account = findByAccountNumberOrThrow(request.accountNumber());
        ensureCanAccess(account, actor);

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

        String actorTag = actor != null ? actor.getEmail() : "SYSTEM";
        fileHandlingService.appendAuditLog("DEPOSIT",
                String.format("By=%s | Acc=%s | Amount=+%.2f | NewBalance=%.2f | Ref=%s",
                        actorTag, account.getAccountNumber(), amount, account.getBalance(), tx.getReferenceCode()));

        return TransactionResponse.from(tx);
    }

    @Transactional
    public TransactionResponse withdrawForUser(TransactionRequest request, AppUser actor) {
        BankAccount account = findByAccountNumberOrThrow(request.accountNumber());
        ensureCanAccess(account, actor);

        BigDecimal amount = request.amount().setScale(2, RoundingMode.HALF_UP);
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

        String actorTag = actor != null ? actor.getEmail() : "SYSTEM";
        fileHandlingService.appendAuditLog("WITHDRAWAL",
                String.format("By=%s | Acc=%s | Amount=-%.2f | NewBalance=%.2f | Ref=%s",
                        actorTag, account.getAccountNumber(), amount, account.getBalance(), tx.getReferenceCode()));

        return TransactionResponse.from(tx);
    }

    @Transactional
    public List<TransactionResponse> transferForUser(TransferRequest request, AppUser actor) {
        if (request.fromAccountNumber().trim().equalsIgnoreCase(request.toAccountNumber().trim())) {
            throw new InvalidAmountException("Source and destination accounts cannot be the same.");
        }

        BankAccount source = findByAccountNumberOrThrow(request.fromAccountNumber());
        ensureCanAccess(source, actor); // Customers may only transfer OUT of their own account

        String destNum = request.toAccountNumber().trim().toUpperCase();
        BankAccount destination = accountRepository.findByAccountNumber(destNum)
                .orElseThrow(() -> new AccountNotFoundException(
                        "Invalid recipient account number '" + destNum + "'. Please verify the account number and try again."
                ));

        BigDecimal amount = request.amount().setScale(2, RoundingMode.HALF_UP);
        if (amount.compareTo(source.getBalance()) > 0) {
            throw new com.bank.bms.exception.InsufficientBalanceException(
                    String.format("Insufficient balance. Transfer amount (BDT %.2f) must be less than or equal to your current balance (BDT %.2f).",
                            amount, source.getBalance())
            );
        }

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

        String actorTag = actor != null ? actor.getEmail() : "SYSTEM";
        fileHandlingService.appendAuditLog("TRANSFER",
                String.format("By=%s | From=%s -> To=%s | Amount=%.2f | RefOut=%s",
                        actorTag, source.getAccountNumber(), destination.getAccountNumber(), amount, outTx.getReferenceCode()));

        return List.of(TransactionResponse.from(outTx), TransactionResponse.from(inTx));
    }

    @Transactional
    public AccountResponse applyInterestForUser(Long id, AppUser actor) {
        requireAdmin(actor, "Only administrators can apply annual interest.");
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
                String.format("By=%s | Acc=%s | Interest=+%.2f | NewBalance=%.2f | Ref=%s",
                        actor.getEmail(), updated.getAccountNumber(), interest, updated.getBalance(), tx.getReferenceCode()));

        return AccountResponse.from(updated);
    }

    // ==================== QUERIES, SUMMARY & FILE EXPORTS ====================

    @Transactional(readOnly = true)
    public List<TransactionResponse> getTransactionsForUser(AppUser actor) {
        List<Transaction> list = isAdmin(actor)
                ? transactionRepository.findAllByOrderByTimestampDesc()
                : transactionRepository.findByAccountEmailIgnoreCaseOrderByTimestampDesc(actor.getEmail());

        return list.stream().map(TransactionResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> getTransactionsForAccount(Long accountId, AppUser actor) {
        BankAccount account = findAccountOrThrow(accountId);
        ensureCanAccess(account, actor);
        return transactionRepository.findByAccountIdOrderByTimestampDesc(accountId)
                .stream()
                .map(TransactionResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public DashboardSummaryResponse getDashboardSummaryForUser(AppUser actor) {
        List<BankAccount> accounts = isAdmin(actor)
                ? accountRepository.findAll()
                : accountRepository.findByEmailIgnoreCaseOrderByCreatedAtDesc(actor.getEmail());

        long active = accounts.stream().filter(a -> a.getStatus() == AccountStatus.ACTIVE).count();
        long savings = accounts.stream().filter(a -> a.getAccountType() == AccountType.SAVINGS).count();
        long current = accounts.stream().filter(a -> a.getAccountType() == AccountType.CURRENT).count();
        BigDecimal totalBalance = accounts.stream()
                .map(BankAccount::getBalance)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        long txCount = isAdmin(actor)
                ? transactionRepository.count()
                : transactionRepository.countByAccountEmailIgnoreCase(actor.getEmail());

        return new DashboardSummaryResponse(
                accounts.size(),
                active,
                savings,
                current,
                totalBalance,
                txCount
        );
    }

    @Transactional(readOnly = true)
    public byte[] exportStatementForUser(Long accountId, String format, AppUser actor) {
        BankAccount account = findAccountOrThrow(accountId);
        ensureCanAccess(account, actor);
        List<Transaction> transactions = transactionRepository.findByAccountIdOrderByTimestampDesc(accountId);
        return fileHandlingService.generateAccountStatement(account, transactions, format);
    }

    public List<String> getAuditLogsForUser(int limit, AppUser actor) {
        requireAdmin(actor, "Only administrators can view system audit logs.");
        return fileHandlingService.readRecentAuditLogs(limit);
    }

    // ==================== AUTHORIZATION & HELPERS ====================

    private boolean isAdmin(AppUser actor) {
        return actor == null || actor.getRole() == Role.ADMIN;
    }

    private void requireAdmin(AppUser actor, String message) {
        if (!isAdmin(actor)) {
            throw new ForbiddenAccessException(message);
        }
    }

    private void ensureCanAccess(BankAccount account, AppUser actor) {
        if (isAdmin(actor)) {
            return;
        }
        if (!account.getEmail().equalsIgnoreCase(actor.getEmail())) {
            throw new ForbiddenAccessException("You do not have permission to access account " + account.getAccountNumber() + ".");
        }
    }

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

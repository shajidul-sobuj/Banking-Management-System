package com.bank.bms.service;

import com.bank.bms.exception.FileOperationException;
import com.bank.bms.model.BankAccount;
import com.bank.bms.model.Transaction;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;

/**
 * Handles Server-Side File I/O Operations using Java NIO (java.nio.file):
 * 1. Persistent Audit Log writing & reading (storage/logs/bank-audit.log)
 * 2. Exporting Account Statements in CSV and TXT formats (storage/statements/)
 */
@Service
public class FileHandlingService {

    private static final DateTimeFormatter TS_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter FILE_TS_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    private final Path logsDir;
    private final Path statementsDir;
    private final Path auditLogFile;

    public FileHandlingService(
            @Value("${bms.storage.logs-dir:./storage/logs}") String logsDirPath,
            @Value("${bms.storage.statements-dir:./storage/statements}") String statementsDirPath) {
        this.logsDir = Paths.get(logsDirPath).toAbsolutePath().normalize();
        this.statementsDir = Paths.get(statementsDirPath).toAbsolutePath().normalize();
        this.auditLogFile = this.logsDir.resolve("bank-audit.log");
        initDirectories();
    }

    private void initDirectories() {
        try {
            Files.createDirectories(logsDir);
            Files.createDirectories(statementsDir);
            if (!Files.exists(auditLogFile)) {
                Files.createFile(auditLogFile);
            }
        } catch (IOException e) {
            throw new FileOperationException("Failed to initialize file storage directories.", e);
        }
    }

    public synchronized void appendAuditLog(String action, String details) {
        String entry = String.format("[%s] %-16s | %s%n",
                LocalDateTime.now().format(TS_FORMAT), action, details);
        try {
            Files.writeString(
                    auditLogFile,
                    entry,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND
            );
        } catch (IOException e) {
            throw new FileOperationException("Failed to write audit log entry.", e);
        }
    }

    public synchronized List<String> readRecentAuditLogs(int limit) {
        try {
            if (!Files.exists(auditLogFile)) {
                return Collections.emptyList();
            }
            List<String> allLines = Files.readAllLines(auditLogFile, StandardCharsets.UTF_8);
            Collections.reverse(allLines);
            return allLines.stream().limit(Math.max(1, limit)).toList();
        } catch (IOException e) {
            throw new FileOperationException("Failed to read audit log file.", e);
        }
    }

    public byte[] generateAccountStatement(BankAccount account, List<Transaction> transactions, String format) {
        boolean isCsv = "csv".equalsIgnoreCase(format);
        String extension = isCsv ? "csv" : "txt";
        String filename = String.format("statement_%s_%s.%s",
                account.getAccountNumber(),
                LocalDateTime.now().format(FILE_TS_FORMAT),
                extension);

        Path outputFile = statementsDir.resolve(filename);
        String content = isCsv
                ? buildCsvStatement(account, transactions)
                : buildTextStatement(account, transactions);

        try (BufferedWriter writer = Files.newBufferedWriter(outputFile, StandardCharsets.UTF_8)) {
            writer.write(content);
        } catch (IOException e) {
            throw new FileOperationException("Failed to generate statement file: " + filename, e);
        }

        appendAuditLog("STATEMENT_EXPORT",
                "Account=" + account.getAccountNumber() + ", Format=" + extension.toUpperCase() + ", File=" + filename);

        return content.getBytes(StandardCharsets.UTF_8);
    }

    private String buildCsvStatement(BankAccount account, List<Transaction> transactions) {
        StringBuilder sb = new StringBuilder();
        sb.append("Account Number,Holder Name,Account Type,Status,Current Balance\n");
        sb.append(escapeCsv(account.getAccountNumber())).append(',')
          .append(escapeCsv(account.getHolderName())).append(',')
          .append(account.getAccountType()).append(',')
          .append(account.getStatus()).append(',')
          .append(account.getBalance()).append("\n\n");

        sb.append("Reference Code,Timestamp,Type,Amount,Balance After,Counterparty,Description\n");
        for (Transaction tx : transactions) {
            sb.append(escapeCsv(tx.getReferenceCode())).append(',')
              .append(tx.getTimestamp().format(TS_FORMAT)).append(',')
              .append(tx.getType()).append(',')
              .append(tx.getAmount()).append(',')
              .append(tx.getBalanceAfter()).append(',')
              .append(escapeCsv(tx.getCounterpartyAccount() != null ? tx.getCounterpartyAccount() : "-")).append(',')
              .append(escapeCsv(tx.getDescription() != null ? tx.getDescription() : ""))
              .append('\n');
        }
        return sb.toString();
    }

    private String buildTextStatement(BankAccount account, List<Transaction> transactions) {
        StringBuilder sb = new StringBuilder();
        sb.append("================================================================================\n");
        sb.append("                       NEXUSBANK - OFFICIAL ACCOUNT STATEMENT                   \n");
        sb.append("================================================================================\n");
        sb.append(String.format("Generated At    : %s%n", LocalDateTime.now().format(TS_FORMAT)));
        sb.append(String.format("Account Number  : %s%n", account.getAccountNumber()));
        sb.append(String.format("Account Holder  : %s%n", account.getHolderName()));
        sb.append(String.format("Email / Phone   : %s | %s%n", account.getEmail(), account.getPhone()));
        sb.append(String.format("Account Type    : %s (%s)%n", account.getAccountType(), account.getAccountPolicyDescription()));
        sb.append(String.format("Account Status  : %s%n", account.getStatus()));
        sb.append(String.format("Current Balance : %.2f%n", account.getBalance()));
        sb.append("--------------------------------------------------------------------------------\n");
        sb.append(String.format("%-18s %-19s %-13s %12s %12s%n",
                "REFERENCE", "TIMESTAMP", "TYPE", "AMOUNT", "BALANCE"));
        sb.append("--------------------------------------------------------------------------------\n");

        if (transactions.isEmpty()) {
            sb.append("No transactions recorded for this account.\n");
        } else {
            for (Transaction tx : transactions) {
                sb.append(String.format("%-18s %-19s %-13s %12.2f %12.2f%n",
                        tx.getReferenceCode(),
                        tx.getTimestamp().format(TS_FORMAT),
                        tx.getType(),
                        tx.getAmount(),
                        tx.getBalanceAfter()));
                if (tx.getDescription() != null && !tx.getDescription().isBlank()) {
                    sb.append(String.format("   Note: %s%s%n",
                            tx.getDescription(),
                            tx.getCounterpartyAccount() != null ? " (Counterparty: " + tx.getCounterpartyAccount() + ")" : ""));
                }
            }
        }
        sb.append("================================================================================\n");
        return sb.toString();
    }

    private String escapeCsv(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}

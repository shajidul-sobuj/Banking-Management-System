package com.bank.bms.dto;

import java.math.BigDecimal;

public record DashboardSummaryResponse(
        long totalAccounts,
        long activeAccounts,
        long savingsAccounts,
        long currentAccounts,
        BigDecimal totalDepositsBalance,
        long totalTransactions
) {
}

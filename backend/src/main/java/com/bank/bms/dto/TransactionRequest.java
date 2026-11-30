package com.bank.bms.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record TransactionRequest(
        @NotBlank(message = "Account number is required.")
        String accountNumber,

        @NotNull(message = "Amount is required.")
        @DecimalMin(value = "0.01", message = "Amount must be at least 0.01.")
        BigDecimal amount,

        @Size(max = 200, message = "Description cannot exceed 200 characters.")
        String description
) {
}

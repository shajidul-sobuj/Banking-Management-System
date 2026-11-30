package com.bank.bms.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record TransferRequest(
        @NotBlank(message = "Source account number is required.")
        String fromAccountNumber,

        @NotBlank(message = "Destination account number is required.")
        String toAccountNumber,

        @NotNull(message = "Transfer amount is required.")
        @DecimalMin(value = "0.01", message = "Transfer amount must be at least 0.01.")
        BigDecimal amount,

        @Size(max = 200, message = "Description cannot exceed 200 characters.")
        String description
) {
}

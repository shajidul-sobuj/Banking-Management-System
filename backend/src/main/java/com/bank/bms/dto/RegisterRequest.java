package com.bank.bms.dto;

import com.bank.bms.model.AccountType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record RegisterRequest(
        @NotBlank(message = "Full name is required.")
        @Size(min = 2, max = 100, message = "Full name must be between 2 and 100 characters.")
        String fullName,

        @NotBlank(message = "Email address is required.")
        @Email(message = "Please enter a valid email address.")
        String email,

        @NotBlank(message = "Phone number is required.")
        @Pattern(regexp = "^[+0-9\\-\\s]{7,20}$", message = "Phone number must contain 7 to 20 valid digits/characters.")
        String phone,

        @NotBlank(message = "Password is required.")
        @Size(min = 6, max = 64, message = "Password must be at least 6 characters.")
        String password,

        @NotNull(message = "Account type (SAVINGS or CURRENT) is required.")
        AccountType accountType,

        @NotNull(message = "Initial deposit is required.")
        @DecimalMin(value = "0.00", message = "Initial deposit cannot be negative.")
        BigDecimal initialDeposit
) {
}

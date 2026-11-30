package com.bank.bms.dto;

public record AuthResponse(
        String token,
        UserResponse user
) {
}

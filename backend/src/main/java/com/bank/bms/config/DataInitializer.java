package com.bank.bms.config;

import com.bank.bms.model.Role;
import com.bank.bms.service.AuthService;
import jakarta.annotation.PostConstruct;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("!test")
public class DataInitializer {

    private final AuthService authService;

    public DataInitializer(AuthService authService) {
        this.authService = authService;
    }

    @PostConstruct
    public void seedAdminUser() {
        authService.ensureSeedUser(
                "Bank Administrator",
                "admin@dbplc.com",
                "+8801700000000",
                "admin123",
                Role.ADMIN
        );
    }
}

package com.bank.bms.service;

import com.bank.bms.dto.*;
import com.bank.bms.exception.DuplicateEmailException;
import com.bank.bms.exception.ForbiddenAccessException;
import com.bank.bms.exception.UnauthorizedException;
import com.bank.bms.model.AppUser;
import com.bank.bms.model.Role;
import com.bank.bms.repository.AppUserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AuthService {

    private final AppUserRepository userRepository;
    private final PasswordService passwordService;
    private final JwtTokenService jwtTokenService;
    private final BankService bankService;
    private final FileHandlingService fileHandlingService;

    public AuthService(AppUserRepository userRepository,
                       PasswordService passwordService,
                       JwtTokenService jwtTokenService,
                       BankService bankService,
                       FileHandlingService fileHandlingService) {
        this.userRepository = userRepository;
        this.passwordService = passwordService;
        this.jwtTokenService = jwtTokenService;
        this.bankService = bankService;
        this.fileHandlingService = fileHandlingService;
    }

    @Transactional
    public AuthResponse registerCustomer(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateEmailException("A user with email '" + normalizedEmail + "' is already registered.");
        }

        AppUser user = new AppUser(
                request.fullName().trim(),
                normalizedEmail,
                request.phone().trim(),
                passwordService.hash(request.password()),
                Role.USER
        );
        AppUser savedUser = userRepository.save(user);

        // Automatically open the customer's first bank account
        bankService.createAccountForUser(new CreateAccountRequest(
                savedUser.getFullName(),
                savedUser.getEmail(),
                savedUser.getPhone(),
                request.accountType(),
                request.initialDeposit()
        ), savedUser);

        fileHandlingService.appendAuditLog("USER_REGISTERED",
                String.format("Email=%s | Role=USER | Name=%s", savedUser.getEmail(), savedUser.getFullName()));

        String token = jwtTokenService.generateToken(savedUser);
        return new AuthResponse(token, UserResponse.from(savedUser));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        AppUser user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new UnauthorizedException("Invalid email address or password."));

        if (!passwordService.matches(request.password(), user.getPasswordHash())) {
            throw new UnauthorizedException("Invalid email address or password.");
        }

        fileHandlingService.appendAuditLog("USER_LOGIN",
                String.format("Email=%s | Role=%s", user.getEmail(), user.getRole()));

        String token = jwtTokenService.generateToken(user);
        return new AuthResponse(token, UserResponse.from(user));
    }

    @Transactional(readOnly = true)
    public AppUser authenticate(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            throw new UnauthorizedException("Please sign in to continue.");
        }
        String token = authorizationHeader.substring(7).trim();
        JwtTokenService.TokenClaims claims = jwtTokenService.verifyToken(token);

        return userRepository.findById(claims.userId())
                .orElseThrow(() -> new UnauthorizedException("User session is no longer valid. Please sign in again."));
    }

    public void requireAdmin(AppUser user) {
        if (user.getRole() != Role.ADMIN) {
            throw new ForbiddenAccessException("Administrator privileges are required for this action.");
        }
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers(AppUser actor) {
        requireAdmin(actor);
        return userRepository.findAll()
                .stream()
                .map(UserResponse::from)
                .toList();
    }

    @Transactional
    public AppUser ensureSeedUser(String fullName, String email, String phone, String rawPassword, Role role) {
        String normalizedEmail = email.trim().toLowerCase();
        return userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseGet(() -> userRepository.save(new AppUser(
                        fullName.trim(),
                        normalizedEmail,
                        phone.trim(),
                        passwordService.hash(rawPassword),
                        role
                )));
    }
}

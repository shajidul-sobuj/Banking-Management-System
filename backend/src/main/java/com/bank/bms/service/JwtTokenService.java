package com.bank.bms.service;

import com.bank.bms.exception.UnauthorizedException;
import com.bank.bms.model.AppUser;
import com.bank.bms.model.Role;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Stateless HMAC-SHA256 JWT token generator and verifier.
 */
@Service
public class JwtTokenService {

    private static final long EXPIRATION_SECONDS = 24 * 60 * 60; // 24 hours

    private final byte[] secretKey;
    private final ObjectMapper objectMapper;

    public JwtTokenService(
            @Value("${bms.auth.jwt-secret:DattaparaBankSuperSecretSigningKey2026!@#}") String secret,
            ObjectMapper objectMapper) {
        this.secretKey = secret.getBytes(StandardCharsets.UTF_8);
        this.objectMapper = objectMapper;
    }

    public record TokenClaims(Long userId, String email, Role role) {
    }

    public String generateToken(AppUser user) {
        try {
            Map<String, Object> header = Map.of("alg", "HS256", "typ", "JWT");
            long now = Instant.now().getEpochSecond();

            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("sub", user.getId());
            payload.put("email", user.getEmail());
            payload.put("role", user.getRole().name());
            payload.put("iat", now);
            payload.put("exp", now + EXPIRATION_SECONDS);

            String encodedHeader = base64Url(objectMapper.writeValueAsBytes(header));
            String encodedPayload = base64Url(objectMapper.writeValueAsBytes(payload));
            String signingInput = encodedHeader + "." + encodedPayload;
            String signature = base64Url(hmacSha256(signingInput));

            return signingInput + "." + signature;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to generate JWT token.", e);
        }
    }

    public TokenClaims verifyToken(String token) {
        try {
            if (token == null || token.isBlank()) {
                throw new UnauthorizedException("Authentication token is missing.");
            }
            String[] parts = token.split("\\.");
            if (parts.length != 3) {
                throw new UnauthorizedException("Invalid authentication token format.");
            }

            String signingInput = parts[0] + "." + parts[1];
            byte[] expectedSig = hmacSha256(signingInput);
            byte[] providedSig = Base64.getUrlDecoder().decode(parts[2]);

            if (!MessageDigest.isEqual(expectedSig, providedSig)) {
                throw new UnauthorizedException("Invalid authentication token signature.");
            }

            byte[] payloadBytes = Base64.getUrlDecoder().decode(parts[1]);
            Map<String, Object> claims = objectMapper.readValue(payloadBytes, new TypeReference<>() {});

            long exp = ((Number) claims.get("exp")).longValue();
            if (Instant.now().getEpochSecond() > exp) {
                throw new UnauthorizedException("Session has expired. Please sign in again.");
            }

            Long userId = ((Number) claims.get("sub")).longValue();
            String email = String.valueOf(claims.get("email"));
            Role role = Role.valueOf(String.valueOf(claims.get("role")));
            return new TokenClaims(userId, email, role);
        } catch (UnauthorizedException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new UnauthorizedException("Invalid or expired authentication token.");
        }
    }

    private byte[] hmacSha256(String data) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secretKey, "HmacSHA256"));
        return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
    }

    private String base64Url(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}

package com.flipkart.gateway.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Slf4j
@Component
public class JwtUtil {

    @Value("${jwt.secret}")
    private String jwtSecret;

    @Value("${jwt.issuer:flipkart-auth-service}")
    private String expectedIssuer;

    @Value("${jwt.audience:flipkart-api}")
    private String expectedAudience;

    @Value("${jwt.clock-skew-seconds:30}")
    private long clockSkewSeconds;

    private SecretKey signingKey;

    @PostConstruct
    public void init() {

        if (jwtSecret == null || jwtSecret.length() < 32) {
            throw new IllegalStateException(
                    "JWT secret must be at least 32 characters (256-bit minimum)"
            );
        }

        this.signingKey = Keys.hmacShaKeyFor(
                jwtSecret.getBytes(StandardCharsets.UTF_8)
        );
    }

    /**
     * Validate JWT signature + claims strictly.
     */
    public Claims validateAndExtract(String token) {

        if (token == null || token.isBlank()) {
            throw new JwtException("Empty token");
        }

        try {
            Claims claims = Jwts.parser()
                    .verifyWith(signingKey)
                    .clockSkewSeconds(clockSkewSeconds)
                    .requireIssuer(expectedIssuer)
                    .requireAudience(expectedAudience)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            validateStandardClaims(claims);

            return claims;

        } catch (JwtException ex) {
            log.warn("JWT validation failed: {}", ex.getClass().getSimpleName());
            throw ex;
        }
    }

    private void validateStandardClaims(Claims claims) {

        if (claims.getSubject() == null || claims.getSubject().isBlank()) {
            throw new JwtException("Missing subject claim");
        }

        if (claims.get("role", String.class) == null) {
            throw new JwtException("Missing role claim");
        }

        Date expiration = claims.getExpiration();
        if (expiration == null || expiration.before(new Date())) {
            throw new JwtException("Token expired");
        }
    }

    public String extractUserId(Claims claims) {
        return claims.getSubject();
    }

    public String extractEmail(Claims claims) {
        return claims.get("email", String.class);
    }

    public String extractRole(Claims claims) {
        return claims.get("role", String.class);
    }
}
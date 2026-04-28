package com.shjungdev.flashsale.common.jwt;

import com.shjungdev.flashsale.User.model.Role;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.UUID;

@Component
public class JwtService {
    private final SecretKey secretKey;
    private final long EXPIRATION_MS = 1000 * 60 * 60; // 1 hour

    public JwtService(@Value("${AUTH_SECRET}") String secret) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("AUTH_SECRET not configured");
        }

        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes());
    }

    // Generate JWT
    public String generateToken(UUID userId, Role role) {
        return Jwts.builder()
                .setSubject(userId.toString())
                .claim("role", role.name())
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + EXPIRATION_MS)) // 1 hour
                .signWith(secretKey)
                .compact();
    }

    public long getExpirationMs() {
        return EXPIRATION_MS;
    }

    // Validate JWT
    public AuthUserDetails validateToken(String token) {
        Claims claims = Jwts.parserBuilder()
                .setSigningKey(secretKey)
                .build()
                .parseClaimsJws(token)
                .getBody();
        UUID userId = UUID.fromString(claims.getSubject());
        Role role = Role.valueOf(claims.get("role", String.class));

        return new AuthUserDetails(userId, role);
    }

}

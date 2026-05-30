package com.example.library.utils;

import com.example.library.exception.BusinessException;
import com.example.library.security.LoginUser;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

@Component
public class JwtUtils {
    private final SecretKey secretKey;
    private final long expirationMinutes;

    public JwtUtils(@Value("${library.jwt.secret}") String secret,
                    @Value("${library.jwt.expiration-minutes}") long expirationMinutes) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("JWT_SECRET 长度至少需要 32 字节");
        }
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMinutes = expirationMinutes;
    }

    public String generateToken(Long id, String username, String realName, Integer role, Long readerId, Integer sessionVersion) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(String.valueOf(id))
                .claim("username", username)
                .claim("realName", realName)
                .claim("role", role)
                .claim("readerId", readerId)
                .claim("sessionVersion", sessionVersion)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(expirationMinutes * 60)))
                .signWith(secretKey)
                .compact();
    }

    public LoginUser parseToken(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(secretKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return new LoginUser(
                    Long.valueOf(claims.getSubject()),
                    claims.get("username", String.class),
                    claims.get("realName", String.class),
                    claims.get("role", Integer.class),
                    claims.get("readerId", Long.class),
                    claims.get("sessionVersion", Integer.class)
            );
        } catch (Exception e) {
            throw new BusinessException(401, "登录已失效，请重新登录");
        }
    }
}

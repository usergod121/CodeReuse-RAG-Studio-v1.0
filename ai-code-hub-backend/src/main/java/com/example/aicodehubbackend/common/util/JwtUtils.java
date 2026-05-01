package com.example.aicodehubbackend.common.util;

import com.example.aicodehubbackend.common.constant.SecurityConstants;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.time.Instant;
import java.util.Date;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class JwtUtils {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expire-seconds}")
    private Long expireSeconds;

    private final Set<String> revokedTokens = ConcurrentHashMap.newKeySet();
    private Key key;

    @PostConstruct
    public void init() {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public String generateToken(Long userId, String username) {
        Instant now = Instant.now();
        Instant expireAt = now.plusSeconds(expireSeconds);

        return Jwts.builder()
                .setSubject(String.valueOf(userId))
                .claim(SecurityConstants.USER_ID_CLAIM, userId)
                .claim(SecurityConstants.USERNAME_CLAIM, username)
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(expireAt))
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    public Claims parseToken(String token) {
        if (revokedTokens.contains(token)) {
            throw new IllegalArgumentException("token has been revoked");
        }
        return Jwts.parserBuilder()
                .setSigningKey(key)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    public Long getUserId(String token) {
        Claims claims = parseToken(token);
        Object userId = claims.get(SecurityConstants.USER_ID_CLAIM);
        return userId == null ? null : Long.valueOf(String.valueOf(userId));
    }

    public String getUsername(String token) {
        Claims claims = parseToken(token);
        return claims.get(SecurityConstants.USERNAME_CLAIM, String.class);
    }

    public void revokeToken(String token) {
        revokedTokens.add(token);
    }
}

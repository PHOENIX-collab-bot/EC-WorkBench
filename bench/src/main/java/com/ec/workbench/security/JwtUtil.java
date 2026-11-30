package com.ec.workbench.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Component
@RequiredArgsConstructor
public class JwtUtil {
    private final JwtProperties jwtProperties;

    private SecretKey key() {
        return Keys.hmacShaKeyFor(jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8));
    }

    public String generateToken(Long userId, String username) {
        return generateAccessToken(userId, username, null);
    }

    public String generateAccessToken(Long userId, String username, Long sessionId) {
        long now = System.currentTimeMillis();
        long exp = now + jwtProperties.getExpireSeconds() * 1000;
        var builder = Jwts.builder()
                .setSubject(username)
                .claim("uid", userId)
                .claim("typ", "access")
                .setIssuedAt(new Date(now))
                .setExpiration(new Date(exp));
        if (sessionId != null) {
            builder.claim("sid", sessionId);
        }
        return builder.signWith(key(), SignatureAlgorithm.HS256).compact();
    }

    public Claims parseClaims(String token) {
        return Jwts.parserBuilder().setSigningKey(key()).build().parseClaimsJws(token).getBody();
    }

    public String getUsername(String token) {
        return parseClaims(token).getSubject();
    }

    public Long getUserId(String token) {
        Object uid = parseClaims(token).get("uid");
        return uid == null ? null : Long.valueOf(uid.toString());
    }

    public Long getSessionId(String token) {
        Object sid = parseClaims(token).get("sid");
        return sid == null ? null : Long.valueOf(sid.toString());
    }

    public boolean isTokenValid(String token, String username) {
        Claims claims = parseClaims(token);
        return username.equals(claims.getSubject())
                && "access".equals(claims.get("typ", String.class))
                && claims.getExpiration().after(new Date());
    }
}

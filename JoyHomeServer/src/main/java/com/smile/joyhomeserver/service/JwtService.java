package com.smile.joyhomeserver.service;

import com.smile.joyhomeserver.entity.Account;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtBuilder;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * JWT 签发与解析。
 */
@Component
public class JwtService {

    private final SecretKey key;

    private final long expireMinutes;

    public JwtService(@Value("${app.jwt.secret}") String secret,
                      @Value("${app.jwt.expire-minutes}") long expireMinutes) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expireMinutes = expireMinutes;
    }

    public String generateToken(Account account) {
        Date now = new Date();
        Date expiration = new Date(now.getTime() + expireMinutes * 60_000L);
        int tokenVersion = account.getTokenVersion() == null ? 0 : account.getTokenVersion();
        JwtBuilder builder = Jwts.builder()
                .subject(String.valueOf(account.getId()))
                .claim("phone", account.getPhone())
                .claim("ver", tokenVersion)
                .issuedAt(now)
                .expiration(expiration);
        if (account.getUserId() != null) {
            builder.claim("userId", account.getUserId());
        }
        return builder.signWith(key).compact();
    }

    /**
     * 解析 token。签名错误、过期、格式错误时抛 JwtException/IllegalArgumentException。
     */
    public TokenPayload parseToken(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        Long accountId = Long.valueOf(claims.getSubject());
        Integer version = claims.get("ver", Integer.class);
        return new TokenPayload(accountId, version == null ? 0 : version);
    }

    public long getExpiresInSeconds() {
        return expireMinutes * 60;
    }

    /**
     * token 中的身份信息。
     */
    public record TokenPayload(Long accountId, int version) {
    }
}

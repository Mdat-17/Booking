package vn.datlich.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

@Service
public class JwtService {

    private final SecretKey secretKey;
    private final long expirationMs;

    public JwtService(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiration-ms:86400000}") long expirationMs
    ) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalArgumentException("APP_JWT_SECRET must be at least 32 bytes");
        }
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMs = expirationMs;
    }

    public String generateToken(AuthPrincipal principal) {
        Instant now = Instant.now();
        var builder = Jwts.builder()
            .subject(String.valueOf(principal.userId()))
            .claim("email", principal.email())
            .claim("role", principal.role())
            .issuedAt(Date.from(now))
            .expiration(Date.from(now.plusMillis(expirationMs)))
            .signWith(secretKey);
        if (principal.shopId() != null) {
            builder.claim("shopId", principal.shopId());
        }
        return builder.compact();
    }

    public AuthPrincipal parseToken(String token) {
        Claims claims = Jwts.parser()
            .verifyWith(secretKey)
            .build()
            .parseSignedClaims(token)
            .getPayload();

        Long userId = Long.valueOf(claims.getSubject());
        Number shopIdClaim = claims.get("shopId", Number.class);
        Long shopId = shopIdClaim != null ? shopIdClaim.longValue() : null;
        String email = claims.get("email", String.class);
        String role = claims.get("role", String.class);
        return new AuthPrincipal(userId, shopId, email, role);
    }

    public boolean isValid(String token) {
        try {
            parseToken(token);
            return true;
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }

    public long getExpirationSeconds() {
        return expirationMs / 1000;
    }
}

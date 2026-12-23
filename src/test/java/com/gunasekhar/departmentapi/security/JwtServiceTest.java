package com.gunasekhar.departmentapi.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

import javax.crypto.SecretKey;

import org.junit.jupiter.api.Test;

import com.gunasekhar.departmentapi.config.JwtProperties;
import com.gunasekhar.departmentapi.user.Role;
import com.gunasekhar.departmentapi.user.UserAccount;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

class JwtServiceTest {

    private static final String SECRET = "test-only-jwt-secret-do-not-use-in-prod-0123456789";

    private final JwtService jwtService = new JwtService(new JwtProperties(SECRET, 3_600_000));

    @Test
    void generateAndReadAToken() {
        UserAccount user = UserAccount.create("ada", "ada@example.com", "encoded", Role.ADMIN);
        String token = jwtService.generateToken(user);

        assertThat(jwtService.extractUsername(token)).isEqualTo("ada");
        assertThat(jwtService.isTokenValid(token, new UserPrincipal(user))).isTrue();
        assertThat(token.split("\\.")).hasSize(3);
    }

    @Test
    void rejectsATamperedToken() {
        UserAccount user = UserAccount.create("ada", "ada@example.com", "encoded", Role.USER);
        String token = jwtService.generateToken(user);
        char flipped = token.charAt(20) == 'a' ? 'b' : 'a';
        String tampered = token.substring(0, 20) + flipped + token.substring(21);

        assertThatThrownBy(() -> jwtService.extractUsername(tampered)).isInstanceOf(JwtException.class);
    }

    @Test
    void rejectsATokenSignedWithAnotherSecret() {
        JwtService other = new JwtService(new JwtProperties(SECRET + "-other-key-material", 3_600_000));
        UserAccount user = UserAccount.create("ada", "ada@example.com", "encoded", Role.USER);
        String token = other.generateToken(user);

        assertThatThrownBy(() -> jwtService.extractUsername(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void rejectsAnExpiredToken() {
        SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        String token = Jwts.builder()
                .subject("ada")
                .issuedAt(Date.from(Instant.now().minusSeconds(120)))
                .expiration(Date.from(Instant.now().minusSeconds(60)))
                .signWith(key)
                .compact();

        assertThatThrownBy(() -> jwtService.extractUsername(token)).isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    void rejectsASecretShorterThan32Bytes() {
        assertThatThrownBy(() -> new JwtService(new JwtProperties("too-short", 1_000)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_SECRET");
    }

    @Test
    void rejectsANonPositiveExpiration() {
        assertThatThrownBy(() -> new JwtService(new JwtProperties(SECRET, 0)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_EXPIRATION_MS");
    }
}

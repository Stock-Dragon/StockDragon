package com.stockdragon.modules.auth.service;

import com.stockdragon.modules.auth.model.persistence.User;
import com.stockdragon.modules.auth.model.type.UserRole;
import com.stockdragon.modules.auth.security.UserPrincipal;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class JwtServiceTest {

    private static final String SECRET = "test-secret-key-min-32-characters-long-for-hs256";

    private JwtServiceImpl jwtService;

    @BeforeEach
    void setUp() {
        jwtService = service(60L);
    }

    @Test
    void storesUserIdAsSubjectWithEmailAndRoleClaims() {
        UserPrincipal principal = principal("admin@stockdragon.com", UserRole.ADMIN);

        String token = jwtService.generateToken(principal);

        var claims = Jwts.parser().verifyWith(Keys.hmacShaKeyFor(SECRET.getBytes())).build()
                .parseSignedClaims(token).getPayload();
        assertThat(claims.getSubject()).isEqualTo(principal.getUserId().toString());
        assertThat(claims.get("email", String.class)).isEqualTo("admin@stockdragon.com");
        assertThat(claims.get("role", String.class)).isEqualTo("ADMIN");
        assertThat(claims.getIssuedAt()).isNotNull();
        assertThat(claims.getExpiration()).isAfter(claims.getIssuedAt());
    }

    @Test
    void extractsUserId() {
        UserPrincipal principal = principal("test@stockdragon.com", UserRole.USER);

        String token = jwtService.generateToken(principal);

        assertThat(jwtService.extractUserId(token)).isEqualTo(principal.getUserId());
    }

    @Test
    void tokenIsValidForMatchingUser() {
        UserPrincipal principal = principal("test@stockdragon.com", UserRole.USER);

        String token = jwtService.generateToken(principal);

        assertThat(jwtService.isTokenValid(token, principal)).isTrue();
    }

    @Test
    void tokenIsInvalidForDifferentUser() {
        UserPrincipal original = principal("test@stockdragon.com", UserRole.USER);
        UserPrincipal different = principal("other@stockdragon.com", UserRole.USER);

        String token = jwtService.generateToken(original);

        assertThat(jwtService.isTokenValid(token, different)).isFalse();
    }

    @Test
    void rejectsTokenWithNonUuidSubject() {
        String legacyToken = Jwts.builder()
                .subject("test@stockdragon.com")
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes()))
                .compact();

        assertThatThrownBy(() -> jwtService.extractUserId(legacyToken))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void expiredTokenThrowsExpiredJwtException() {
        JwtServiceImpl expiring = service(-1L);
        UserPrincipal principal = principal("test@stockdragon.com", UserRole.USER);

        String token = expiring.generateToken(principal);

        assertThatThrownBy(() -> expiring.isTokenValid(token, principal))
                .isInstanceOf(ExpiredJwtException.class);
    }

    private JwtServiceImpl service(long expirationMinutes) {
        JwtServiceImpl service = new JwtServiceImpl();
        ReflectionTestUtils.setField(service, "secret", SECRET);
        ReflectionTestUtils.setField(service, "expirationMinutes", expirationMinutes);
        return service;
    }

    private UserPrincipal principal(String email, UserRole role) {
        User user = new User(email, "irrelevant", role);
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        return new UserPrincipal(user);
    }
}

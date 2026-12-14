package com.bootcamp.auth_service.security;

import com.bootcamp.auth_service.config.JwtProperties;
import com.bootcamp.auth_service.model.enums.Role;
import com.bootcamp.auth_service.model.document.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String SECRET = "test-secret-test-secret-test-secret-1234";
    private static final String LONG_SECRET = "test-secret-test-secret-test-secret-test-secret-test-secret-1234";

    private final JwtService jwtService = new JwtService(new JwtProperties(SECRET, Duration.ofHours(1)));

    @Test
    void generateToken_withCustomerUser_containsSubjectRoleAndOneHourExpiration() {
        String token = jwtService.generateToken(user("alice", Role.CUSTOMER));

        Jws<Claims> jws = parse(token, SECRET);
        Claims claims = jws.getPayload();
        assertThat(jws.getHeader().getAlgorithm()).isEqualTo("HS256");
        assertThat(claims.getSubject()).isEqualTo("alice");
        assertThat(claims.get(JwtService.ROLE_CLAIM, String.class)).isEqualTo("CUSTOMER");
        assertThat(claims.getIssuedAt()).isNotNull();
        assertThat(claims.getExpiration().getTime() - claims.getIssuedAt().getTime())
                .isEqualTo(Duration.ofHours(1).toMillis());
    }

    @Test
    void generateToken_withAdminUser_containsAdminRole() {
        String token = jwtService.generateToken(user("admin", Role.ADMIN));

        Claims claims = parse(token, SECRET).getPayload();
        assertThat(claims.getSubject()).isEqualTo("admin");
        assertThat(claims.get(JwtService.ROLE_CLAIM, String.class)).isEqualTo("ADMIN");
    }

    @Test
    void generateToken_withLongSecret_stillUsesHs256() {
        assertThat(LONG_SECRET).hasSize(64);
        JwtService longSecretService = new JwtService(new JwtProperties(LONG_SECRET, Duration.ofHours(1)));

        String token = longSecretService.generateToken(user("alice", Role.CUSTOMER));

        assertThat(parse(token, LONG_SECRET).getHeader().getAlgorithm()).isEqualTo("HS256");
    }

    @Test
    void getExpiresInSeconds_returnsConfiguredExpiration() {
        assertThat(jwtService.getExpiresInSeconds()).isEqualTo(3600L);
    }

    @Test
    void constructor_whenSecretIsNull_throwsIllegalStateException() {
        JwtProperties properties = new JwtProperties(null, Duration.ofHours(1));

        assertThatThrownBy(() -> new JwtService(properties))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32");
    }

    @Test
    void constructor_whenSecretIsShorterThan32Characters_throwsIllegalStateException() {
        JwtProperties properties = new JwtProperties("x".repeat(31), Duration.ofHours(1));

        assertThatThrownBy(() -> new JwtService(properties))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32");
    }

    @Test
    void constructor_whenSecretHasExactly32Characters_createsService() {
        JwtProperties properties = new JwtProperties("x".repeat(32), Duration.ofHours(1));

        assertThatNoException().isThrownBy(() -> new JwtService(properties));
    }

    private Jws<Claims> parse(String token, String secret) {
        return Jwts.parser()
                .verifyWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)))
                .build()
                .parseSignedClaims(token);
    }

    private User user(String username, Role role) {
        return User.builder()
                .id("user-1")
                .username(username)
                .password("irrelevant-hash")
                .role(role)
                .build();
    }
}

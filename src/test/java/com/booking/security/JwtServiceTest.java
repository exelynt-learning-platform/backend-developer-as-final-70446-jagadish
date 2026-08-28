package com.booking.security;

import com.booking.entity.User;
import com.booking.enums.Role;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class JwtServiceTest {

    private JwtService jwtService;

    private final String secret = "ZmlsZS1iYXNlZDY0LXNlY3JldC1rZXktZm9yLXJlc291cmNlLWJvb2tpbmctc3lzdGVtLXdpdGgtbW9yZS10aGFuLTI1Ni1iaXRzLXNlY3JldA==";

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();
        inject(jwtService, "jwtSecret", secret);
        inject(jwtService, "jwtExpirationMs", 86400000L);
    }

    private void inject(Object target, String fieldName, Object value) {
        try {
            java.lang.reflect.Field field = target.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(target, value);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private UserPrincipal makePrincipal(Role role) {
        User user = new User("testuser", "test@booking.com", "encoded", role, "Test User");
        return UserPrincipal.create(user);
    }

    @Test
    void generateToken_returnsValidToken() {
        UserPrincipal principal = makePrincipal(Role.USER);
        String token = jwtService.generateToken(principal);

        assertThat(token).isNotBlank();
        assertThat(jwtService.extractUsername(token)).isEqualTo("testuser");
        assertThat(jwtService.isTokenValid(token, principal)).isTrue();
    }

    @Test
    void generateToken_forAdmin_embedsAdminRole() {
        UserPrincipal principal = makePrincipal(Role.ADMIN);
        String token = jwtService.generateToken(principal);

        io.jsonwebtoken.Claims claims = Jwts.parserBuilder()
                .setSigningKey(io.jsonwebtoken.security.Keys.hmacShaKeyFor(
                        java.util.Base64.getDecoder().decode(secret)))
                .build()
                .parseClaimsJws(token)
                .getBody();

        assertThat(claims.get("role")).isEqualTo("ROLE_ADMIN");
    }

    @Test
    void tokenGeneration_tamperedToken_isInvalid() {
        UserPrincipal principal = makePrincipal(Role.USER);
        String token = jwtService.generateToken(principal) + "tampered";

        assertThatThrownBy(() -> jwtService.extractUsername(token))
                .isInstanceOf(io.jsonwebtoken.JwtException.class);
    }

    @Test
    void isTokenValid_wrongUser_returnsFalse() {
        UserPrincipal correct = makePrincipal(Role.USER);
        String token = jwtService.generateToken(correct);

        User other = new User("otheruser", "other@booking.com", "encoded", Role.USER, "Other");
        UserPrincipal otherPrincipal = UserPrincipal.create(other);

        assertThat(jwtService.isTokenValid(token, otherPrincipal)).isFalse();
    }
}

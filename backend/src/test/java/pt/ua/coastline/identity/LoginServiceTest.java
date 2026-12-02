package pt.ua.coastline.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

@ExtendWith(MockitoExtension.class)
class LoginServiceTest {

    private static final String PASSWORD = "Coastline-2026";

    @Mock
    private AppUserRepository users;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4); // low cost: fast tests
    private JwtDecoder decoder;
    private LoginService service;

    @BeforeEach
    void setUp() {
        JwtConfig jwtConfig = new JwtConfig();
        SecretKey key = jwtConfig.jwtSigningKey("unit-test-signing-key-of-at-least-32-bytes");
        decoder = jwtConfig.jwtDecoder(key);
        // Real clock: the decoder checks expiry against the current time.
        TokenService tokens = new TokenService(jwtConfig.jwtEncoder(key), Clock.system(ZoneOffset.UTC), Duration.ofHours(1));
        service = new LoginService(users, passwordEncoder, tokens);
    }

    private AppUser eva() {
        return new AppUser("eva@example.com", passwordEncoder.encode(PASSWORD), LocalDate.of(1992, 4, 20), Role.TOURIST);
    }

    @Test
    void theRightPasswordGivesASignedTokenForTheAccount() {
        when(users.findByEmail("eva@example.com")).thenReturn(Optional.of(eva()));

        TokenResponse response = service.login(new LoginRequest("Eva@Example.com", PASSWORD));

        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresIn()).isEqualTo(3600);
        Jwt token = decoder.decode(response.accessToken());
        assertThat(token.getSubject()).isEqualTo("eva@example.com");
        assertThat(token.getClaimAsStringList("roles")).containsExactly("TOURIST");
        assertThat(token.getExpiresAt()).isAfter(Instant.now());
    }

    @Test
    void aWrongPasswordIsRefused() {
        when(users.findByEmail("eva@example.com")).thenReturn(Optional.of(eva()));

        assertThatThrownBy(() -> service.login(new LoginRequest("eva@example.com", "Errada-2026")))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void anUnknownEmailIsRefusedWithTheSameError() {
        when(users.findByEmail("ninguem@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.login(new LoginRequest("ninguem@example.com", PASSWORD)))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Invalid email or password");
    }

    @Test
    void aTooShortJwtSecretIsRejectedAtStartup() {
        JwtConfig jwtConfig = new JwtConfig();

        assertThatThrownBy(() -> jwtConfig.jwtSigningKey("too-short"))
                .isInstanceOf(IllegalStateException.class);
        assertThat(jwtConfig.jwtSigningKey("").getEncoded()).hasSize(JwtConfig.MIN_SECRET_BYTES);
    }
}

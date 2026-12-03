package pt.ua.coastline.identity;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/**
 * HMAC-SHA256 signing key for access tokens, from {@code coastline.security.jwt-secret} (env JWT_SECRET).
 * The secret never lives in the repository. If it is not set (local development, tests) a random key is
 * generated at startup: tokens then stop working after a restart, which is fine there but not in production.
 */
@Slf4j
@Configuration
public class JwtConfig {

    static final int MIN_SECRET_BYTES = 32; // HS256 needs a 256-bit key

    /** One generator for the config, as SecureRandom is meant to be reused (Sonar S2119). */
    private final SecureRandom random = new SecureRandom();

    @Bean
    SecretKey jwtSigningKey(@Value("${coastline.security.jwt-secret:}") String secret) {
        byte[] bytes;
        if (secret.isBlank()) {
            log.warn("JWT_SECRET is not set: using a random signing key, tokens will not survive a restart");
            bytes = new byte[MIN_SECRET_BYTES];
            random.nextBytes(bytes);
        } else {
            bytes = secret.getBytes(StandardCharsets.UTF_8);
            if (bytes.length < MIN_SECRET_BYTES) {
                throw new IllegalStateException("JWT_SECRET must be at least " + MIN_SECRET_BYTES + " bytes long");
            }
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey jwtSigningKey) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(jwtSigningKey));
    }

    @Bean
    JwtDecoder jwtDecoder(SecretKey jwtSigningKey) {
        return NimbusJwtDecoder.withSecretKey(jwtSigningKey).macAlgorithm(MacAlgorithm.HS256).build();
    }
}

package gt.edu.cunoc.enrollment.infrastructure.security;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("enrollment.jwt")
record JwtSettings(String secret, String issuer, Duration validity) {
    private static final int MIN_SECRET_BYTES = 32;

    // Sin una clave segura la API no arranca
    JwtSettings {
        if (secret.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
            throw new IllegalArgumentException("JWT_SECRET debe tener al menos 32 bytes");
        }
    }

    SecretKey signingKey() {
        return new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }
}

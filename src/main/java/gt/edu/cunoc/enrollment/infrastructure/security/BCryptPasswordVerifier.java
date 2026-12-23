package gt.edu.cunoc.enrollment.infrastructure.security;

import gt.edu.cunoc.enrollment.usecases.login.core.IPasswordVerifier;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
class BCryptPasswordVerifier implements IPasswordVerifier {
    private final PasswordEncoder encoder;
    private final String decoyHash;

    BCryptPasswordVerifier(PasswordEncoder encoder) {
        this.encoder = encoder;
        this.decoyHash = encoder.encode(UUID.randomUUID().toString());
    }

    @Override
    public boolean matches(String rawPassword, String passwordHash) {
        return encoder.matches(rawPassword, passwordHash);
    }

    @Override
    public void simulateMatch(String rawPassword) {
        encoder.matches(rawPassword, decoyHash);
    }
}

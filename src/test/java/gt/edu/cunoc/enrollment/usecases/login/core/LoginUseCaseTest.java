package gt.edu.cunoc.enrollment.usecases.login.core;

import gt.edu.cunoc.enrollment.core.exception.InvalidCredentialsException;
import gt.edu.cunoc.enrollment.domain.Role;
import gt.edu.cunoc.enrollment.domain.User;
import java.time.Duration;
import java.util.Optional;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LoginUseCaseTest {
    private static final User ADMIN = new User("admin", "hash:secreta", Role.ADMIN);

    private final FakePasswordVerifier passwords = new FakePasswordVerifier();
    private final LoginUseCase useCase = new LoginUseCase(
            username -> Optional.of(ADMIN).filter(user -> user.username().equals(username)),
            passwords,
            user -> new AccessToken("token de " + user.username(), Duration.ofMinutes(30)));

    @Test
    void issuesTokenForValidCredentials() {
        AccessToken token = useCase.execute(new LoginCommand("admin", "secreta"));

        assertThat(token.value()).isEqualTo("token de admin");
    }

    @Test
    void rejectsWrongPassword() {
        assertThatThrownBy(() -> useCase.execute(new LoginCommand("admin", "otra")))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void rejectsUnknownUserAfterTheSameWork() {
        assertThatThrownBy(() -> useCase.execute(new LoginCommand("nadie", "secreta")))
                .isInstanceOf(InvalidCredentialsException.class);
        assertThat(passwords.simulated).isTrue();
    }

    private static final class FakePasswordVerifier implements IPasswordVerifier {
        private boolean simulated;

        @Override
        public boolean matches(String rawPassword, String passwordHash) {
            return passwordHash.equals("hash:" + rawPassword);
        }

        @Override
        public void simulateMatch(String rawPassword) {
            simulated = true;
        }
    }
}

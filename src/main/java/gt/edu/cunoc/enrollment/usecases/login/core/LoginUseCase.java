package gt.edu.cunoc.enrollment.usecases.login.core;

import gt.edu.cunoc.enrollment.core.exception.InvalidCredentialsException;
import gt.edu.cunoc.enrollment.domain.User;
import java.util.Optional;
import org.springframework.stereotype.Service;

// Caso de uso "iniciar sesión": comprueba las credenciales y entrega un token; no guarda sesión
@Service
public class LoginUseCase {
    private final IUserRepository users;
    private final IPasswordVerifier passwords;
    private final ITokenIssuer tokens;

    public LoginUseCase(IUserRepository users, IPasswordVerifier passwords, ITokenIssuer tokens) {
        this.users = users;
        this.passwords = passwords;
        this.tokens = tokens;
    }

    public AccessToken execute(LoginCommand command) {
        Optional<User> user = users.findByUsername(command.username());
        if (user.isEmpty()) {
            passwords.simulateMatch(command.password());
            throw new InvalidCredentialsException();
        }
        if (!passwords.matches(command.password(), user.get().passwordHash())) {
            throw new InvalidCredentialsException();
        }
        return tokens.issue(user.get());
    }
}

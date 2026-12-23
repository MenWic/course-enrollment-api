package gt.edu.cunoc.enrollment.usecases.login.http;

import gt.edu.cunoc.enrollment.usecases.login.core.AccessToken;
import gt.edu.cunoc.enrollment.usecases.login.core.LoginCommand;
import gt.edu.cunoc.enrollment.usecases.login.core.LoginUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// REPR: un Endpoint por operación; solo traduce HTTP y delega en el caso de uso
@RestController
class LoginEndpoint {
    private final LoginUseCase useCase;

    LoginEndpoint(LoginUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping("/api/auth/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return LoginWebMapper.toResponse(useCase.execute(LoginWebMapper.toCommand(request)));
    }

    private record LoginRequest(
            @NotBlank(message = "El usuario es obligatorio")
            String username,

            @NotBlank(message = "La contraseña es obligatoria")
            String password
    ) {
        // Sin la contraseña, para que un log no la exponga
        @Override
        public String toString() {
            return "LoginRequest[username=" + username + "]";
        }
    }

    private record LoginResponse(String accessToken, String tokenType, long expiresIn) {
    }

    // Traduce entre el contrato HTTP y el contrato del caso de uso
    private static final class LoginWebMapper {
        private LoginWebMapper() { }

        static LoginCommand toCommand(LoginRequest request) {
            return new LoginCommand(request.username(), request.password());
        }

        static LoginResponse toResponse(AccessToken token) {
            return new LoginResponse(token.value(), "Bearer", token.validity().toSeconds());
        }
    }
}

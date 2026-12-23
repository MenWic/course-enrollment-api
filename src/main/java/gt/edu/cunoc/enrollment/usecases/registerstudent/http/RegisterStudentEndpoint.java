package gt.edu.cunoc.enrollment.usecases.registerstudent.http;

import gt.edu.cunoc.enrollment.usecases.registerstudent.core.RegisterStudentCommand;
import gt.edu.cunoc.enrollment.usecases.registerstudent.core.RegisterStudentResult;
import gt.edu.cunoc.enrollment.usecases.registerstudent.core.RegisterStudentUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// REPR: un Endpoint por operación; solo traduce HTTP y delega en el caso de uso
@RestController
class RegisterStudentEndpoint {
    private final RegisterStudentUseCase useCase;

    RegisterStudentEndpoint(RegisterStudentUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping("/api/students")
    public ResponseEntity<RegisterStudentResponse> register(@Valid @RequestBody RegisterStudentRequest request) {
        RegisterStudentResult result = useCase.execute(RegisterStudentWebMapper.toCommand(request));
        return ResponseEntity.status(HttpStatus.CREATED).body(RegisterStudentWebMapper.toResponse(result));
    }

    private record RegisterStudentRequest(
            @NotBlank(message = "El carné es obligatorio")
            @Size(max = 20, message = "El carné admite como máximo 20 caracteres")
            String carnet,

            @NotBlank(message = "El nombre es obligatorio")
            @Size(max = 120, message = "El nombre admite como máximo 120 caracteres")
            String name,

            @NotBlank(message = "El correo es obligatorio")
            @Email(message = "El correo no tiene un formato válido")
            @Size(max = 254, message = "El correo admite como máximo 254 caracteres")
            String email
    ) {
    }

    private record RegisterStudentResponse(Long id, String carnet, String name, String email) {
    }

    // Traduce entre el contrato HTTP y el contrato del caso de uso
    private static final class RegisterStudentWebMapper {
        private RegisterStudentWebMapper() { }

        static RegisterStudentCommand toCommand(RegisterStudentRequest request) {
            return new RegisterStudentCommand(request.carnet(), request.name(), request.email());
        }

        static RegisterStudentResponse toResponse(RegisterStudentResult result) {
            return new RegisterStudentResponse(result.id(), result.carnet(), result.name(), result.email());
        }
    }
}

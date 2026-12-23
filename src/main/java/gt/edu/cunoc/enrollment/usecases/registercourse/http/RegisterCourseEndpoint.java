package gt.edu.cunoc.enrollment.usecases.registercourse.http;

import gt.edu.cunoc.enrollment.usecases.registercourse.core.RegisterCourseCommand;
import gt.edu.cunoc.enrollment.usecases.registercourse.core.RegisterCourseResult;
import gt.edu.cunoc.enrollment.usecases.registercourse.core.RegisterCourseUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// REPR: un Endpoint por operación; solo traduce HTTP y delega en el caso de uso
@RestController
class RegisterCourseEndpoint {
    private final RegisterCourseUseCase useCase;

    RegisterCourseEndpoint(RegisterCourseUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping("/api/courses")
    public ResponseEntity<RegisterCourseResponse> register(@Valid @RequestBody RegisterCourseRequest request) {
        RegisterCourseResult result = useCase.execute(RegisterCourseWebMapper.toCommand(request));
        return ResponseEntity.status(HttpStatus.CREATED).body(RegisterCourseWebMapper.toResponse(result));
    }

    private record RegisterCourseRequest(
            @NotBlank(message = "El código es obligatorio")
            @Size(max = 20, message = "El código admite como máximo 20 caracteres")
            String code,

            @NotBlank(message = "El nombre es obligatorio")
            @Size(max = 120, message = "El nombre admite como máximo 120 caracteres")
            String name,

            @NotNull(message = "El cupo es obligatorio")
            @Positive(message = "El cupo debe ser mayor que cero")
            Integer capacity
    ) {
    }

    private record RegisterCourseResponse(Long id, String code, String name, int capacity) {
    }

    // Traduce entre el contrato HTTP y el contrato del caso de uso
    private static final class RegisterCourseWebMapper {
        private RegisterCourseWebMapper() { }

        static RegisterCourseCommand toCommand(RegisterCourseRequest request) {
            return new RegisterCourseCommand(request.code(), request.name(), request.capacity());
        }

        static RegisterCourseResponse toResponse(RegisterCourseResult result) {
            return new RegisterCourseResponse(result.id(), result.code(), result.name(), result.capacity());
        }
    }
}

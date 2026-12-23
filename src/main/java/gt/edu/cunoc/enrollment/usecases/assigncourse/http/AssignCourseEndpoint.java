package gt.edu.cunoc.enrollment.usecases.assigncourse.http;

import gt.edu.cunoc.enrollment.usecases.assigncourse.core.AssignCourseCommand;
import gt.edu.cunoc.enrollment.usecases.assigncourse.core.AssignCourseResult;
import gt.edu.cunoc.enrollment.usecases.assigncourse.core.AssignCourseUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// REPR: un Endpoint por operación; solo traduce HTTP y delega en el caso de uso
@RestController
class AssignCourseEndpoint {
    private final AssignCourseUseCase useCase;

    AssignCourseEndpoint(AssignCourseUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping("/api/students/{id}/courses")
    public ResponseEntity<AssignCourseResponse> assign(@PathVariable Long id,
            @Valid @RequestBody AssignCourseRequest request) {
        AssignCourseResult result = useCase.execute(AssignCourseWebMapper.toCommand(id, request));
        return ResponseEntity.status(HttpStatus.CREATED).body(AssignCourseWebMapper.toResponse(result));
    }

    private record AssignCourseRequest(
            @NotBlank(message = "El código del curso es obligatorio")
            @Size(max = 20, message = "El código del curso admite como máximo 20 caracteres")
            String courseCode
    ) {
    }

    private record AssignCourseResponse(Long id, Long studentId, String courseCode, String courseName,
            Instant assignedAt) {
    }

    // Traduce entre el contrato HTTP y el contrato del caso de uso
    private static final class AssignCourseWebMapper {
        private AssignCourseWebMapper() { }

        static AssignCourseCommand toCommand(Long studentId, AssignCourseRequest request) {
            return new AssignCourseCommand(studentId, request.courseCode());
        }

        static AssignCourseResponse toResponse(AssignCourseResult result) {
            return new AssignCourseResponse(result.id(), result.studentId(), result.courseCode(), result.courseName(),
                    result.assignedAt());
        }
    }
}

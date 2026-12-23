package gt.edu.cunoc.enrollment.usecases.listcoursestudents.http;

import gt.edu.cunoc.enrollment.usecases.listcoursestudents.core.CourseStudent;
import gt.edu.cunoc.enrollment.usecases.listcoursestudents.core.ListCourseStudentsQuery;
import gt.edu.cunoc.enrollment.usecases.listcoursestudents.core.ListCourseStudentsUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

// REPR: un Endpoint por operación; solo traduce HTTP y delega en el caso de uso
@RestController
class ListCourseStudentsEndpoint {
    private final ListCourseStudentsUseCase useCase;

    ListCourseStudentsEndpoint(ListCourseStudentsUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping("/api/courses/{code}/students")
    public List<CourseStudentResponse> list(@PathVariable String code,
            @Valid @ModelAttribute AssignmentDatesRequest dates) {
        return useCase.execute(new ListCourseStudentsQuery(code, dates.from(), dates.to())).stream()
                .map(CourseStudentResponse::from)
                .toList();
    }

    private record AssignmentDatesRequest(
            @NotNull(message = "La fecha inicial es obligatoria")
            @DateTimeFormat(iso = ISO.DATE)
            LocalDate from,
            @NotNull(message = "La fecha final es obligatoria")
            @DateTimeFormat(iso = ISO.DATE)
            LocalDate to
    ) {
    }

    private record CourseStudentResponse(Long id, String carnet, String name, Instant assignedAt) {
        static CourseStudentResponse from(CourseStudent student) {
            return new CourseStudentResponse(student.id(), student.carnet(), student.name(), student.assignedAt());
        }
    }
}

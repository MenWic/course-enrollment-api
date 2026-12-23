package gt.edu.cunoc.enrollment.usecases.listcoursestudents.core;

import gt.edu.cunoc.enrollment.core.exception.CourseNotFoundException;
import gt.edu.cunoc.enrollment.core.exception.InvalidDateRangeException;
import gt.edu.cunoc.enrollment.core.port.out.ICourseRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.springframework.stereotype.Service;

// Caso de uso "estudiantes asignados": el rango incluye completos el primer y el último día
@Service
public class ListCourseStudentsUseCase {
    // Los días del rango son días de la unidad académica, no del servidor
    private static final ZoneId ACADEMIC_ZONE = ZoneId.of("America/Guatemala");

    private final ICourseRepository courses;
    private final ICourseStudentsQueryRepository courseStudents;

    public ListCourseStudentsUseCase(ICourseRepository courses, ICourseStudentsQueryRepository courseStudents) {
        this.courses = courses;
        this.courseStudents = courseStudents;
    }

    public List<CourseStudent> execute(ListCourseStudentsQuery query) {
        if (query.from().isAfter(query.to())) {
            throw new InvalidDateRangeException();
        }
        String code = query.courseCode().strip();
        if (!courses.existsByCode(code)) {
            throw new CourseNotFoundException(code);
        }
        return courseStudents.findAssignedBetween(code, startOf(query.from()), startOf(query.to().plusDays(1)));
    }

    private static Instant startOf(LocalDate day) {
        return day.atStartOfDay(ACADEMIC_ZONE).toInstant();
    }
}

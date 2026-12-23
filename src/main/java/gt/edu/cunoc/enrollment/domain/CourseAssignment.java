package gt.edu.cunoc.enrollment.domain;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

// Asignación de un curso a un estudiante en una fecha; referencia a ambos por su id
public record CourseAssignment(Long id, Long studentId, Long courseId, Instant assignedAt) {

    // En microsegundos, la precisión con la que se guarda: la fecha devuelta es la misma que se consulta después
    public static CourseAssignment assignNow(Long studentId, Long courseId) {
        return new CourseAssignment(null, studentId, courseId, Instant.now().truncatedTo(ChronoUnit.MICROS));
    }
}

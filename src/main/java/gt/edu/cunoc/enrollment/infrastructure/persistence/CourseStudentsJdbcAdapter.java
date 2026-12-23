package gt.edu.cunoc.enrollment.infrastructure.persistence;

import gt.edu.cunoc.enrollment.usecases.listcoursestudents.core.CourseStudent;
import gt.edu.cunoc.enrollment.usecases.listcoursestudents.core.ICourseStudentsQueryRepository;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

// Adaptador de lectura: SQL propio con parámetros con nombre, nunca texto concatenado
@Component
class CourseStudentsJdbcAdapter implements ICourseStudentsQueryRepository {
    private final JdbcClient jdbc;

    CourseStudentsJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<CourseStudent> findAssignedBetween(String courseCode, Instant start, Instant end) {
        return jdbc.sql("""
                SELECT s.id, s.carnet, s.name, a.assigned_at
                FROM course_assignments a
                JOIN courses c ON c.id = a.course_id
                JOIN students s ON s.id = a.student_id
                WHERE c.code = :courseCode
                  AND a.assigned_at >= :start AND a.assigned_at < :end
                ORDER BY a.assigned_at, a.id
                """)
                .param("courseCode", courseCode)
                .param("start", start.atOffset(ZoneOffset.UTC))
                .param("end", end.atOffset(ZoneOffset.UTC))
                .query((row, index) -> new CourseStudent(row.getLong("id"), row.getString("carnet"),
                        row.getString("name"), row.getObject("assigned_at", OffsetDateTime.class).toInstant()))
                .list();
    }
}

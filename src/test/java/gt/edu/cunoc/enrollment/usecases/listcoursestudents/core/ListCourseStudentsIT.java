package gt.edu.cunoc.enrollment.usecases.listcoursestudents.core;

import gt.edu.cunoc.enrollment.PostgresTestConfiguration;
import gt.edu.cunoc.enrollment.core.port.out.ICourseAssignmentRepository;
import gt.edu.cunoc.enrollment.core.port.out.ICourseRepository;
import gt.edu.cunoc.enrollment.core.port.out.IStudentRepository;
import gt.edu.cunoc.enrollment.domain.Course;
import gt.edu.cunoc.enrollment.domain.CourseAssignment;
import gt.edu.cunoc.enrollment.domain.Student;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;

// Los límites del rango dependen de la zona horaria y del SQL: se prueban juntos con PostgreSQL real
@SpringBootTest
@Import(PostgresTestConfiguration.class)
class ListCourseStudentsIT {
    @Autowired
    private ListCourseStudentsUseCase useCase;
    @Autowired
    private IStudentRepository students;
    @Autowired
    private ICourseRepository courses;
    @Autowired
    private ICourseAssignmentRepository assignments;

    @Test
    void listsTheWholeFirstAndLastDayInGuatemalaOldestFirst() {
        Long course = registerCourse("LS-1");
        assignAt("2026-12-01T05:59:59Z", "LS-1A", course);
        assignAt("2026-12-03T05:59:59Z", "LS-1C", course);
        assignAt("2026-12-01T06:00:00Z", "LS-1B", course);
        assignAt("2026-12-03T06:00:00Z", "LS-1D", course);

        assertThat(useCase.execute(new ListCourseStudentsQuery("LS-1", LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 2)))).extracting(CourseStudent::carnet).containsExactly("LS-1B", "LS-1C");
    }

    @Test
    void ignoresStudentsOfOtherCourses() {
        registerCourse("LS-2");
        assignAt("2026-12-01T12:00:00Z", "LS-2", registerCourse("LS-3"));

        assertThat(useCase.execute(new ListCourseStudentsQuery("LS-2", LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 1)))).isEmpty();
    }

    private Long registerCourse(String code) {
        return courses.save(Course.register(code, "Software Avanzado", 5)).id();
    }

    private void assignAt(String moment, String carnet, Long course) {
        Long student = students.save(Student.register(carnet, "Ana López", "ana@cunoc.edu.gt")).id();
        assignments.save(new CourseAssignment(null, student, course, Instant.parse(moment)));
    }
}

package gt.edu.cunoc.enrollment.infrastructure.persistence;

import gt.edu.cunoc.enrollment.PostgresTestConfiguration;
import gt.edu.cunoc.enrollment.core.exception.CarnetAlreadyRegisteredException;
import gt.edu.cunoc.enrollment.core.exception.CourseAlreadyAssignedException;
import gt.edu.cunoc.enrollment.core.exception.CourseCodeAlreadyRegisteredException;
import gt.edu.cunoc.enrollment.core.port.out.ICourseAssignmentRepository;
import gt.edu.cunoc.enrollment.core.port.out.ICourseRepository;
import gt.edu.cunoc.enrollment.core.port.out.IStudentRepository;
import gt.edu.cunoc.enrollment.domain.Course;
import gt.edu.cunoc.enrollment.domain.CourseAssignment;
import gt.edu.cunoc.enrollment.domain.Student;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Guardar directo en el puerto reproduce la carrera: dos peticiones que pasaron la consulta previa
@SpringBootTest
@Import(PostgresTestConfiguration.class)
@ExtendWith(OutputCaptureExtension.class)
class DatabaseConstraintsIT {
    @Autowired
    private IStudentRepository students;
    @Autowired
    private ICourseRepository courses;
    @Autowired
    private ICourseAssignmentRepository assignments;

    @Test
    void translatesRepeatedCarnet() {
        students.save(Student.register("UC-1", "Ana", "ana@cunoc.edu.gt"));

        assertThatThrownBy(() -> students.save(Student.register("UC-1", "Luis", "luis@cunoc.edu.gt")))
                .isInstanceOf(CarnetAlreadyRegisteredException.class);
    }

    @Test
    void keepsTheRepeatedCarnetOutOfTheLog(CapturedOutput output) {
        students.save(Student.register("UC-4", "Ana", "ana@cunoc.edu.gt"));

        assertThatThrownBy(() -> students.save(Student.register("UC-4", "Luis", "luis@cunoc.edu.gt")))
                .isInstanceOf(CarnetAlreadyRegisteredException.class);
        assertThat(output).contains("uk_students_carnet").doesNotContain("UC-4");
    }

    @Test
    void translatesRepeatedCourseCode() {
        courses.save(Course.register("UC-1", "Software Avanzado", 1));

        assertThatThrownBy(() -> courses.save(Course.register("UC-1", "Otro curso", 1)))
                .isInstanceOf(CourseCodeAlreadyRegisteredException.class);
    }

    @Test
    void translatesRepeatedAssignment() {
        Student student = students.save(Student.register("UC-2", "Ana", "ana@cunoc.edu.gt"));
        Course course = courses.save(Course.register("UC-2", "Software Avanzado", 5));
        assignments.save(CourseAssignment.assignNow(student.id(), course.id()));

        assertThatThrownBy(() -> assignments.save(CourseAssignment.assignNow(student.id(), course.id())))
                .isInstanceOf(CourseAlreadyAssignedException.class);
    }

    @Test
    void rejectsNegativeAvailableSeats() {
        Course overbooked = new Course(null, "UC-3", "Software Avanzado", 1, -1);

        assertThatThrownBy(() -> courses.save(overbooked))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ck_courses_available_seats");
    }
}

package gt.edu.cunoc.enrollment.infrastructure.persistence;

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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Guardar directo en el puerto reproduce la carrera: dos peticiones que pasaron la consulta previa
@SpringBootTest
class UniqueConstraintsTest {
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
    void translatesRepeatedCourseCode() {
        courses.save(Course.register("UC-1", "Software Avanzado", 1));

        assertThatThrownBy(() -> courses.save(Course.register("UC-1", "Otro curso", 1)))
                .isInstanceOf(CourseCodeAlreadyRegisteredException.class);
    }

    @Test
    void translatesRepeatedAssignment() {
        assignments.save(CourseAssignment.of(900L, 900L));

        assertThatThrownBy(() -> assignments.save(CourseAssignment.of(900L, 900L)))
                .isInstanceOf(CourseAlreadyAssignedException.class);
    }
}

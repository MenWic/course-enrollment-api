package gt.edu.cunoc.enrollment.usecases.assigncourse.core;

import gt.edu.cunoc.enrollment.core.exception.CourseAlreadyAssignedException;
import gt.edu.cunoc.enrollment.core.exception.CourseNotFoundException;
import gt.edu.cunoc.enrollment.core.exception.StudentNotFoundException;
import gt.edu.cunoc.enrollment.core.port.out.ICourseAssignmentRepository;
import gt.edu.cunoc.enrollment.core.port.out.ICourseRepository;
import gt.edu.cunoc.enrollment.core.port.out.IStudentRepository;
import gt.edu.cunoc.enrollment.domain.Course;
import gt.edu.cunoc.enrollment.domain.CourseAssignment;
import gt.edu.cunoc.enrollment.domain.CourseFullException;
import gt.edu.cunoc.enrollment.domain.Student;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Las reglas se prueban sin Spring, HTTP ni base de datos: el caso de uso solo conoce sus puertos
class AssignCourseUseCaseTest {
    private static final Long ANA = 1L;
    private static final Long LUIS = 2L;

    private final FakeAssignments assignments = new FakeAssignments();
    private final AssignCourseUseCase useCase =
            new AssignCourseUseCase(new FakeStudents(), new FakeCourses(), assignments);

    @Test
    void assignsTheCourseToTheStudent() {
        AssignCourseResult result = useCase.execute(new AssignCourseCommand(ANA, "sa-1"));

        assertThat(result.courseCode()).isEqualTo("SA-1");
        assertThat(assignments.exists(ANA, FakeCourses.ONE_SEAT.id())).isTrue();
    }

    @Test
    void rejectsUnknownStudent() {
        assertThatThrownBy(() -> useCase.execute(new AssignCourseCommand(99L, "SA-1")))
                .isInstanceOf(StudentNotFoundException.class);
    }

    @Test
    void rejectsUnknownCourse() {
        assertThatThrownBy(() -> useCase.execute(new AssignCourseCommand(ANA, "NOPE")))
                .isInstanceOf(CourseNotFoundException.class);
    }

    @Test
    void reportsRepeatedCourseEvenWhenItIsFull() {
        useCase.execute(new AssignCourseCommand(ANA, "SA-1"));

        assertThatThrownBy(() -> useCase.execute(new AssignCourseCommand(ANA, "SA-1")))
                .isInstanceOf(CourseAlreadyAssignedException.class);
    }

    @Test
    void rejectsAssignmentWithoutSavingWhenThereAreNoSeats() {
        useCase.execute(new AssignCourseCommand(ANA, "SA-1"));

        assertThatThrownBy(() -> useCase.execute(new AssignCourseCommand(LUIS, "SA-1")))
                .isInstanceOf(CourseFullException.class);
        assertThat(assignments.countByCourseId(FakeCourses.ONE_SEAT.id())).isEqualTo(1);
    }

    private static class FakeStudents implements IStudentRepository {
        @Override
        public Student save(Student student) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean existsById(Long id) {
            return ANA.equals(id) || LUIS.equals(id);
        }

        @Override
        public boolean existsByCarnet(String carnet) {
            throw new UnsupportedOperationException();
        }
    }

    private static class FakeCourses implements ICourseRepository {
        static final Course ONE_SEAT = new Course(10L, "SA-1", "Software Avanzado", 1);

        @Override
        public Course save(Course course) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean existsByCode(String code) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<Course> findByCode(String code) {
            return Optional.of(ONE_SEAT).filter(course -> course.code().equals(code));
        }
    }

    private static class FakeAssignments implements ICourseAssignmentRepository {
        private final List<CourseAssignment> saved = new ArrayList<>();

        @Override
        public CourseAssignment save(CourseAssignment assignment) {
            saved.add(assignment);
            return assignment;
        }

        @Override
        public boolean exists(Long studentId, Long courseId) {
            return saved.contains(CourseAssignment.of(studentId, courseId));
        }

        @Override
        public long countByCourseId(Long courseId) {
            return saved.stream().filter(assignment -> assignment.courseId().equals(courseId)).count();
        }

        @Override
        public List<Course> findCoursesByStudentId(Long studentId) {
            throw new UnsupportedOperationException();
        }
    }
}

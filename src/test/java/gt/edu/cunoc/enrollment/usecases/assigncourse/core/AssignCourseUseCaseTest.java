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
    private static final Course ONE_SEAT = new Course(10L, "SA-1", "Software Avanzado", 1, 1);

    private final FakeCourses courses = new FakeCourses();
    private final FakeAssignments assignments = new FakeAssignments();
    private final AssignCourseUseCase useCase =
            new AssignCourseUseCase(new FakeStudents(), courses, assignments);

    @Test
    void assignsTheCourseToTheStudent() {
        AssignCourseResult result = useCase.execute(new AssignCourseCommand(ANA, " SA-1 "));

        assertThat(result.courseCode()).isEqualTo("SA-1");
        assertThat(assignments.exists(ANA, ONE_SEAT.id())).isTrue();
        assertThat(courses.stored.availableSeats()).isZero();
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
        assertThat(assignments.exists(LUIS, ONE_SEAT.id())).isFalse();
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
        private Course stored = ONE_SEAT;

        @Override
        public Course save(Course course) {
            stored = course;
            return course;
        }

        @Override
        public boolean existsByCode(String code) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<Course> findByCodeForUpdate(String code) {
            return Optional.of(stored).filter(course -> course.code().equals(code));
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
            return saved.stream().anyMatch(assignment ->
                    assignment.studentId().equals(studentId) && assignment.courseId().equals(courseId));
        }

        @Override
        public List<Course> findCoursesByStudentId(Long studentId) {
            throw new UnsupportedOperationException();
        }
    }
}

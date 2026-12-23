package gt.edu.cunoc.enrollment.usecases.assigncourse.core;

import gt.edu.cunoc.enrollment.PostgresTestConfiguration;
import gt.edu.cunoc.enrollment.core.port.out.ICourseAssignmentRepository;
import gt.edu.cunoc.enrollment.core.port.out.ICourseRepository;
import gt.edu.cunoc.enrollment.core.port.out.IStudentRepository;
import gt.edu.cunoc.enrollment.domain.Course;
import gt.edu.cunoc.enrollment.domain.CourseFullException;
import gt.edu.cunoc.enrollment.domain.Student;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

// Lo que solo se comprueba con PostgreSQL real: atomicidad y peticiones simultáneas
@SpringBootTest
@Import(PostgresTestConfiguration.class)
class AssignCourseTransactionIT {
    @Autowired
    private AssignCourseUseCase useCase;
    @Autowired
    private IStudentRepository students;
    @Autowired
    private ICourseRepository courses;
    @MockitoSpyBean
    private ICourseAssignmentRepository assignments;
    @Autowired
    private JdbcClient jdbc;

    @Test
    void takesOneSeatPerAssignment() {
        registerCourse("TX-1", 3);

        useCase.execute(new AssignCourseCommand(registerStudent("TX-1"), "TX-1"));

        assertThat(availableSeats("TX-1")).isEqualTo(2);
    }

    @Test
    void returnsTheSeatWhenTheAssignmentCannotBeSaved() {
        Long student = registerStudent("TX-2");
        registerCourse("TX-2", 1);
        doThrow(new IllegalStateException("fallo simulado")).when(assignments).save(any());

        assertThatThrownBy(() -> useCase.execute(new AssignCourseCommand(student, "TX-2")))
                .isInstanceOf(IllegalStateException.class);

        assertThat(availableSeats("TX-2")).isEqualTo(1);
        assertThat(assignedStudents("TX-2")).isZero();
    }

    @Test
    void neverAssignsMoreStudentsThanSeatsUnderConcurrency() throws Exception {
        int seats = 3;
        registerCourse("TX-3", seats);
        List<Callable<AssignCourseResult>> requests = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            Long student = registerStudent("TX-3-" + i);
            requests.add(() -> useCase.execute(new AssignCourseCommand(student, "TX-3")));
        }

        List<Throwable> failures = failuresOf(requests);

        assertThat(failures).hasSize(requests.size() - seats).allMatch(CourseFullException.class::isInstance);
        assertThat(availableSeats("TX-3")).isZero();
        assertThat(assignedStudents("TX-3")).isEqualTo(seats);
    }

    private static List<Throwable> failuresOf(List<Callable<AssignCourseResult>> requests) throws Exception {
        List<Throwable> failures = new ArrayList<>();
        try (ExecutorService executor = Executors.newFixedThreadPool(requests.size())) {
            for (Future<AssignCourseResult> response : executor.invokeAll(requests)) {
                try {
                    response.get();
                } catch (ExecutionException failure) {
                    failures.add(failure.getCause());
                }
            }
        }
        return failures;
    }

    private Long registerStudent(String carnet) {
        return students.save(Student.register(carnet, "Ana López", "ana@cunoc.edu.gt")).id();
    }

    private void registerCourse(String code, int capacity) {
        courses.save(Course.register(code, "Software Avanzado", capacity));
    }

    private int availableSeats(String code) {
        return jdbc.sql("SELECT available_seats FROM courses WHERE code = :code")
                .param("code", code).query(Integer.class).single();
    }

    private int assignedStudents(String code) {
        return jdbc.sql("""
                SELECT COUNT(*) FROM course_assignments a JOIN courses c ON c.id = a.course_id WHERE c.code = :code
                """).param("code", code).query(Integer.class).single();
    }
}

package gt.edu.cunoc.enrollment.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CourseTest {

    @Test
    void rejectsCapacityThatIsNotPositive() {
        assertThatThrownBy(() -> Course.register("SA-1", "Software Avanzado", 0))
                .isInstanceOf(InvalidCourseCapacityException.class);
    }

    @Test
    void normalizesTheCode() {
        assertThat(Course.register(" sa-1 ", "Software Avanzado", 1).code()).isEqualTo("SA-1");
    }

    @Test
    void acceptsStudentsUntilTheLastSeat() {
        Course course = Course.register("SA-1", "Software Avanzado", 2);

        assertThatCode(() -> course.ensureSeatAvailable(1)).doesNotThrowAnyException();
        assertThatThrownBy(() -> course.ensureSeatAvailable(2)).isInstanceOf(CourseFullException.class);
    }
}

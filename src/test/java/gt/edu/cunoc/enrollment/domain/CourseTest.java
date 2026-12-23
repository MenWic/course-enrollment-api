package gt.edu.cunoc.enrollment.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CourseTest {

    @Test
    void rejectsCapacityThatIsNotPositive() {
        assertThatThrownBy(() -> Course.register("SA-1", "Software Avanzado", 0))
                .isInstanceOf(InvalidCourseCapacityException.class);
    }

    @Test
    void trimsTheCode() {
        assertThat(Course.register(" SA-1 ", "Software Avanzado", 1).code()).isEqualTo("SA-1");
    }

    @Test
    void takesSeatsUntilNoneIsLeft() {
        Course full = Course.register("SA-1", "Software Avanzado", 2).takeSeat().takeSeat();

        assertThat(full.availableSeats()).isZero();
        assertThatThrownBy(full::takeSeat).isInstanceOf(CourseFullException.class);
    }
}

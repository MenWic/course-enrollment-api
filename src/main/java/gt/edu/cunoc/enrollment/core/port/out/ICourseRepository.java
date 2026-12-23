package gt.edu.cunoc.enrollment.core.port.out;

import gt.edu.cunoc.enrollment.domain.Course;
import java.util.Optional;

public interface ICourseRepository {

    Course save(Course course);

    boolean existsByCode(String code);

    Optional<Course> findByCode(String code);
}

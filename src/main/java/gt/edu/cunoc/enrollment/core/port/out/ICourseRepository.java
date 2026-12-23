package gt.edu.cunoc.enrollment.core.port.out;

import gt.edu.cunoc.enrollment.domain.Course;
import java.util.Optional;

public interface ICourseRepository {

    Course save(Course course);

    boolean existsByCode(String code);

    // Reserva el curso hasta que termine la transacción: nadie más toma un lugar mientras tanto
    Optional<Course> findByCodeForUpdate(String code);
}

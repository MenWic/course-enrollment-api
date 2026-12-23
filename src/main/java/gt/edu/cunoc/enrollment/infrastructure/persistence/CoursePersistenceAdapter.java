package gt.edu.cunoc.enrollment.infrastructure.persistence;

import gt.edu.cunoc.enrollment.core.exception.CourseCodeAlreadyRegisteredException;
import gt.edu.cunoc.enrollment.core.port.out.ICourseRepository;
import gt.edu.cunoc.enrollment.domain.Course;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

// Adaptador de salida: implementa el puerto con Spring Data JPA
@Component
class CoursePersistenceAdapter implements ICourseRepository {
    private final CourseJpaRepository jpa;

    CoursePersistenceAdapter(CourseJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Course save(Course course) {
        try {
            return jpa.saveAndFlush(CourseJpaEntity.from(course)).toDomain();
        } catch (DataIntegrityViolationException violation) {
            if (UniqueViolations.matches(violation, CourseJpaEntity.UNIQUE_CONSTRAINT)) {
                throw new CourseCodeAlreadyRegisteredException(course.code());
            }
            throw violation;
        }
    }

    @Override
    public boolean existsByCode(String code) {
        return jpa.existsByCode(code);
    }

    @Override
    public Optional<Course> findByCodeForUpdate(String code) {
        return jpa.findForUpdateByCode(code).map(CourseJpaEntity::toDomain);
    }
}

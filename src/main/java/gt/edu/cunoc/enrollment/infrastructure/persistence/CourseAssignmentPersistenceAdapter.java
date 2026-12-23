package gt.edu.cunoc.enrollment.infrastructure.persistence;

import gt.edu.cunoc.enrollment.core.exception.CourseAlreadyAssignedException;
import gt.edu.cunoc.enrollment.core.port.out.ICourseAssignmentRepository;
import gt.edu.cunoc.enrollment.domain.Course;
import gt.edu.cunoc.enrollment.domain.CourseAssignment;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

// Adaptador de salida: implementa el puerto con Spring Data JPA
@Component
class CourseAssignmentPersistenceAdapter implements ICourseAssignmentRepository {
    private final CourseAssignmentJpaRepository jpa;

    CourseAssignmentPersistenceAdapter(CourseAssignmentJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public CourseAssignment save(CourseAssignment assignment) {
        try {
            return jpa.saveAndFlush(CourseAssignmentJpaEntity.from(assignment)).toDomain();
        } catch (DataIntegrityViolationException violation) {
            if (UniqueViolations.matches(violation, CourseAssignmentJpaEntity.UNIQUE_CONSTRAINT)) {
                throw new CourseAlreadyAssignedException();
            }
            throw violation;
        }
    }

    @Override
    public boolean exists(Long studentId, Long courseId) {
        return jpa.existsByStudentIdAndCourseId(studentId, courseId);
    }

    @Override
    public long countByCourseId(Long courseId) {
        return jpa.countByCourseId(courseId);
    }

    @Override
    public List<Course> findCoursesByStudentId(Long studentId) {
        return jpa.findCoursesByStudentId(studentId).stream().map(CourseJpaEntity::toDomain).toList();
    }
}

package gt.edu.cunoc.enrollment.infrastructure.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface CourseAssignmentJpaRepository extends JpaRepository<CourseAssignmentJpaEntity, Long> {

    boolean existsByStudentIdAndCourseId(Long studentId, Long courseId);

    long countByCourseId(Long courseId);

    @Query("""
            SELECT course FROM CourseJpaEntity course
            JOIN CourseAssignmentJpaEntity assignment ON assignment.courseId = course.id
            WHERE assignment.studentId = :studentId
            ORDER BY course.code
            """)
    List<CourseJpaEntity> findCoursesByStudentId(Long studentId);
}

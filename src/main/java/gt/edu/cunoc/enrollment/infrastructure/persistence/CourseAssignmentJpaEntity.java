package gt.edu.cunoc.enrollment.infrastructure.persistence;

import gt.edu.cunoc.enrollment.domain.CourseAssignment;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "course_assignments", uniqueConstraints = @UniqueConstraint(
        name = CourseAssignmentJpaEntity.UNIQUE_CONSTRAINT, columnNames = {"student_id", "course_id"}))
class CourseAssignmentJpaEntity {
    static final String UNIQUE_CONSTRAINT = "uk_course_assignments_student_course";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "course_id", nullable = false)
    private Long courseId;

    protected CourseAssignmentJpaEntity() { }

    static CourseAssignmentJpaEntity from(CourseAssignment assignment) {
        CourseAssignmentJpaEntity entity = new CourseAssignmentJpaEntity();
        entity.id = assignment.id();
        entity.studentId = assignment.studentId();
        entity.courseId = assignment.courseId();
        return entity;
    }

    CourseAssignment toDomain() {
        return new CourseAssignment(id, studentId, courseId);
    }
}

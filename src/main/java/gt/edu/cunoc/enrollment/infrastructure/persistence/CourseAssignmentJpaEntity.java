package gt.edu.cunoc.enrollment.infrastructure.persistence;

import gt.edu.cunoc.enrollment.domain.CourseAssignment;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "course_assignments")
class CourseAssignmentJpaEntity {
    static final String UNIQUE_CONSTRAINT = "uk_course_assignments_student_course";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "course_id", nullable = false)
    private Long courseId;

    @Column(name = "assigned_at", nullable = false)
    private Instant assignedAt;

    protected CourseAssignmentJpaEntity() { }

    static CourseAssignmentJpaEntity from(CourseAssignment assignment) {
        CourseAssignmentJpaEntity entity = new CourseAssignmentJpaEntity();
        entity.id = assignment.id();
        entity.studentId = assignment.studentId();
        entity.courseId = assignment.courseId();
        entity.assignedAt = assignment.assignedAt();
        return entity;
    }

    CourseAssignment toDomain() {
        return new CourseAssignment(id, studentId, courseId, assignedAt);
    }
}

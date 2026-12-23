package gt.edu.cunoc.enrollment.infrastructure.persistence;

import gt.edu.cunoc.enrollment.domain.Course;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "courses")
class CourseJpaEntity {
    static final String UNIQUE_CONSTRAINT = "uk_courses_code";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 20)
    private String code;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false)
    private int capacity;

    @Column(name = "available_seats", nullable = false)
    private int availableSeats;

    protected CourseJpaEntity() { }

    static CourseJpaEntity from(Course course) {
        CourseJpaEntity entity = new CourseJpaEntity();
        entity.id = course.id();
        entity.code = course.code();
        entity.name = course.name();
        entity.capacity = course.capacity();
        entity.availableSeats = course.availableSeats();
        return entity;
    }

    Course toDomain() {
        return new Course(id, code, name, capacity, availableSeats);
    }
}

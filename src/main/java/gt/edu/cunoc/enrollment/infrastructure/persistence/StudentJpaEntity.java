package gt.edu.cunoc.enrollment.infrastructure.persistence;

import gt.edu.cunoc.enrollment.domain.Student;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "students", uniqueConstraints = @UniqueConstraint(
        name = StudentJpaEntity.UNIQUE_CONSTRAINT, columnNames = "carnet"))
class StudentJpaEntity {
    static final String UNIQUE_CONSTRAINT = "uk_students_carnet";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 20)
    private String carnet;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 254)
    private String email;

    protected StudentJpaEntity() { }

    static StudentJpaEntity from(Student student) {
        StudentJpaEntity entity = new StudentJpaEntity();
        entity.id = student.id();
        entity.carnet = student.carnet();
        entity.name = student.name();
        entity.email = student.email();
        return entity;
    }

    Student toDomain() {
        return new Student(id, carnet, name, email);
    }
}

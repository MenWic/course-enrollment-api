package gt.edu.cunoc.enrollment.infrastructure.persistence;

import gt.edu.cunoc.enrollment.core.exception.CarnetAlreadyRegisteredException;
import gt.edu.cunoc.enrollment.core.port.out.IStudentRepository;
import gt.edu.cunoc.enrollment.domain.Student;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

// Adaptador de salida: implementa el puerto con Spring Data JPA
@Component
class StudentPersistenceAdapter implements IStudentRepository {
    private final StudentJpaRepository jpa;

    StudentPersistenceAdapter(StudentJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Student save(Student student) {
        try {
            return jpa.saveAndFlush(StudentJpaEntity.from(student)).toDomain();
        } catch (DataIntegrityViolationException violation) {
            if (UniqueViolations.matches(violation, StudentJpaEntity.UNIQUE_CONSTRAINT)) {
                throw new CarnetAlreadyRegisteredException(student.carnet());
            }
            throw violation;
        }
    }

    @Override
    public boolean existsById(Long id) {
        return jpa.existsById(id);
    }

    @Override
    public boolean existsByCarnet(String carnet) {
        return jpa.existsByCarnet(carnet);
    }
}

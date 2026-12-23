package gt.edu.cunoc.enrollment.infrastructure.persistence;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface CourseJpaRepository extends JpaRepository<CourseJpaEntity, Long> {

    boolean existsByCode(String code);

    Optional<CourseJpaEntity> findByCode(String code);
}

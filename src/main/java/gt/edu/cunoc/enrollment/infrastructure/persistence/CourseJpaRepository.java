package gt.edu.cunoc.enrollment.infrastructure.persistence;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

interface CourseJpaRepository extends JpaRepository<CourseJpaEntity, Long> {

    boolean existsByCode(String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<CourseJpaEntity> findForUpdateByCode(String code);
}

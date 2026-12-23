package gt.edu.cunoc.enrollment.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

interface StudentJpaRepository extends JpaRepository<StudentJpaEntity, Long> {

    boolean existsByCarnet(String carnet);
}

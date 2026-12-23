package gt.edu.cunoc.enrollment.core.port.out;

import gt.edu.cunoc.enrollment.domain.Student;

public interface IStudentRepository {

    Student save(Student student);

    boolean existsById(Long id);

    boolean existsByCarnet(String carnet);
}

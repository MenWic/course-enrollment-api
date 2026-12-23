package gt.edu.cunoc.enrollment.core.exception;

import gt.edu.cunoc.enrollment.shared.errors.NotFoundException;

public class StudentNotFoundException extends NotFoundException {

    public StudentNotFoundException(Long id) {
        super("No existe un estudiante con id " + id);
    }
}

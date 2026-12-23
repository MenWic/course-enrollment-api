package gt.edu.cunoc.enrollment.domain;

import gt.edu.cunoc.enrollment.shared.errors.InvalidInputException;

public class InvalidCourseCapacityException extends InvalidInputException {

    public InvalidCourseCapacityException() {
        super("El cupo debe ser mayor que cero");
    }
}

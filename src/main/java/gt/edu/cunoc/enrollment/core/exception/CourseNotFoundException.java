package gt.edu.cunoc.enrollment.core.exception;

import gt.edu.cunoc.enrollment.shared.errors.NotFoundException;

public class CourseNotFoundException extends NotFoundException {

    public CourseNotFoundException(String code) {
        super("No existe un curso con código " + code);
    }
}

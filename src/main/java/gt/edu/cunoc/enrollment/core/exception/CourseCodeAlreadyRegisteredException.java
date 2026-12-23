package gt.edu.cunoc.enrollment.core.exception;

import gt.edu.cunoc.enrollment.shared.errors.ConflictException;

public class CourseCodeAlreadyRegisteredException extends ConflictException {

    public CourseCodeAlreadyRegisteredException(String code) {
        super("Ya existe un curso con código " + code);
    }
}

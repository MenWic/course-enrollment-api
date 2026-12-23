package gt.edu.cunoc.enrollment.core.exception;

import gt.edu.cunoc.enrollment.shared.errors.ConflictException;

public class CourseAlreadyAssignedException extends ConflictException {

    public CourseAlreadyAssignedException() {
        super("El estudiante ya tiene asignado este curso");
    }
}

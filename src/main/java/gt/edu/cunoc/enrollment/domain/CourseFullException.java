package gt.edu.cunoc.enrollment.domain;

import gt.edu.cunoc.enrollment.shared.errors.BusinessRuleException;

public class CourseFullException extends BusinessRuleException {

    public CourseFullException(String code) {
        super("El curso " + code + " no tiene cupo disponible");
    }
}

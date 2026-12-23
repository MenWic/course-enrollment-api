package gt.edu.cunoc.enrollment.core.exception;

import gt.edu.cunoc.enrollment.shared.errors.InvalidInputException;

public class InvalidDateRangeException extends InvalidInputException {
    public InvalidDateRangeException() {
        super("La fecha inicial no puede ser posterior a la final");
    }
}

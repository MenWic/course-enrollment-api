package gt.edu.cunoc.enrollment.core.exception;

import gt.edu.cunoc.enrollment.shared.errors.ConflictException;

public class CarnetAlreadyRegisteredException extends ConflictException {

    public CarnetAlreadyRegisteredException(String carnet) {
        super("Ya existe un estudiante con carné " + carnet);
    }
}

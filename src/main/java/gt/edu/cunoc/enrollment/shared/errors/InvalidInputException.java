package gt.edu.cunoc.enrollment.shared.errors;

// La entrada no cumple una condición básica del modelo
public abstract class InvalidInputException extends RuntimeException {

    protected InvalidInputException(String message) {
        super(message);
    }
}

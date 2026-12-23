package gt.edu.cunoc.enrollment.shared.errors;

// No se pudo comprobar la identidad de quien llama
public abstract class UnauthenticatedException extends RuntimeException {

    protected UnauthenticatedException(String message) {
        super(message);
    }
}

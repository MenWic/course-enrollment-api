package gt.edu.cunoc.enrollment.shared.errors;

// El recurso solicitado no existe
public abstract class NotFoundException extends RuntimeException {

    protected NotFoundException(String message) {
        super(message);
    }
}

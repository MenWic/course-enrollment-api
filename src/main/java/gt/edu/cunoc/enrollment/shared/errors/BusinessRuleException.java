package gt.edu.cunoc.enrollment.shared.errors;

// La petición es válida, pero incumple una regla de negocio
public abstract class BusinessRuleException extends ApplicationException {

    protected BusinessRuleException(String message) {
        super(message);
    }
}

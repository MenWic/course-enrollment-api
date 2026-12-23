package gt.edu.cunoc.enrollment.infrastructure.persistence;

import java.util.Locale;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;

// Reconoce qué restricción única se violó: consultar antes de guardar no evita dos peticiones simultáneas
final class UniqueViolations {
    private UniqueViolations() { }

    static boolean matches(DataIntegrityViolationException violation, String constraint) {
        return violation.getCause() instanceof ConstraintViolationException cause
                && cause.getConstraintName() != null
                && cause.getConstraintName().toLowerCase(Locale.ROOT).contains(constraint);
    }
}

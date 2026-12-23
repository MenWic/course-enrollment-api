package gt.edu.cunoc.enrollment.infrastructure.persistence;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;

// Reconoce qué restricción se incumplió por el nombre que le da la migración
final class UniqueViolations {
    private UniqueViolations() { }

    static boolean matches(DataIntegrityViolationException violation, String constraint) {
        return violation.getCause() instanceof ConstraintViolationException cause
                && constraint.equals(cause.getConstraintName());
    }
}

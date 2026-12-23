package gt.edu.cunoc.enrollment.core.exception;

import gt.edu.cunoc.enrollment.shared.errors.UnauthenticatedException;

// Mismo mensaje si falla el usuario o la contraseña, para no revelar qué usuarios existen
public class InvalidCredentialsException extends UnauthenticatedException {

    public InvalidCredentialsException() {
        super("Usuario o contraseña incorrectos");
    }
}

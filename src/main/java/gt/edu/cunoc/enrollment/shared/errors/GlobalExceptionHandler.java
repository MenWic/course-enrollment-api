package gt.edu.cunoc.enrollment.shared.errors;

import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.util.List;
import org.apache.tomcat.util.http.InvalidParameterException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

// Único traductor de errores: excepción a código HTTP y Problem Details (RFC 9457)
@RestControllerAdvice
class GlobalExceptionHandler extends ResponseEntityExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final String TYPE_BASE = "https://course-enrollment.example/problems/";

    private record Violation(String field, String message) {
    }

    @ExceptionHandler
    ProblemDetail invalidInput(InvalidInputException ex, HttpServletRequest request) {
        return problem(HttpStatus.BAD_REQUEST, ex.getMessage(), request);
    }

    @ExceptionHandler
    ResponseEntity<ProblemDetail> invalidCredentials(UnauthenticatedException ex, HttpServletRequest request) {
        return unauthorized(ex.getMessage(), request);
    }

    // Un parámetro ilegible es error del cliente; como 500, su valor quedaría en la traza del log
    @ExceptionHandler
    ProblemDetail undecodableParameter(InvalidParameterException ex, HttpServletRequest request) {
        return problem(HttpStatus.BAD_REQUEST, detailFor(HttpStatus.BAD_REQUEST), request);
    }

    // El token falta, venció, fue alterado o es de otro emisor
    @ExceptionHandler
    ResponseEntity<ProblemDetail> invalidToken(AuthenticationException ex, HttpServletRequest request) {
        return unauthorized("Se requiere un token válido", request);
    }

    @ExceptionHandler
    ProblemDetail accessDenied(AccessDeniedException ex, HttpServletRequest request) {
        return problem(HttpStatus.FORBIDDEN, "No tiene permiso para realizar esta operación", request);
    }

    @ExceptionHandler
    ProblemDetail notFound(NotFoundException ex, HttpServletRequest request) {
        return problem(HttpStatus.NOT_FOUND, ex.getMessage(), request);
    }

    @ExceptionHandler
    ProblemDetail conflict(ConflictException ex, HttpServletRequest request) {
        return problem(HttpStatus.CONFLICT, ex.getMessage(), request);
    }

    @ExceptionHandler
    ProblemDetail businessRule(BusinessRuleException ex, HttpServletRequest request) {
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, ex.getMessage(), request);
    }

    // La traza queda en el log; el cliente no recibe detalles internos
    @ExceptionHandler
    ProblemDetail unexpected(Exception ex, HttpServletRequest request) {
        log.error("Fallo inesperado en {}", request.getRequestURI(), ex);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo procesar la solicitud", request);
    }

    // Errores propios de Spring MVC (validación, JSON ilegible, ruta o método inexistente): mismo formato
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        HttpServletRequest servletRequest = ((ServletWebRequest) request).getRequest();
        if (status.is5xxServerError()) {
            return ResponseEntity.status(status).body(unexpected(ex, servletRequest));
        }

        ProblemDetail problem = ex instanceof MethodArgumentNotValidException invalid
                ? validationProblem(invalid, servletRequest)
                : problem(HttpStatus.valueOf(status.value()), detailFor(status), servletRequest);
        return super.handleExceptionInternal(ex, problem, headers, status, request);
    }

    private static ProblemDetail validationProblem(MethodArgumentNotValidException ex, HttpServletRequest request) {
        List<Violation> violations = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> new Violation(error.getField(), messageOf(error)))
                .toList();
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "La petición tiene campos inválidos", request);
        problem.setProperty("errors", violations);
        return problem;
    }

    // El mensaje propio de un fallo de conversión expone nombres de clases
    private static String messageOf(FieldError error) {
        return error.isBindingFailure() ? "El valor no tiene el formato esperado" : error.getDefaultMessage();
    }

    private static String detailFor(HttpStatusCode status) {
        return switch (status.value()) {
            case 400 -> "La petición no es un JSON válido o tiene un valor con formato incorrecto";
            case 404 -> "La ruta solicitada no existe";
            case 405 -> "La ruta no admite este método HTTP";
            case 415 -> "El cuerpo debe enviarse como application/json";
            default -> "La petición no se puede atender";
        };
    }

    // HTTP exige que un 401 indique cómo autenticarse
    private static ResponseEntity<ProblemDetail> unauthorized(String detail, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .header(HttpHeaders.WWW_AUTHENTICATE, "Bearer")
                .body(problem(HttpStatus.UNAUTHORIZED, detail, request));
    }

    private static ProblemDetail problem(HttpStatus status, String detail, HttpServletRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(URI.create(TYPE_BASE + typeFor(status)));
        problem.setTitle(titleFor(status));
        problem.setInstance(URI.create(request.getRequestURI()));
        return problem;
    }

    private static String typeFor(HttpStatus status) {
        return switch (status) {
            case BAD_REQUEST -> "invalid-input";
            case UNAUTHORIZED -> "unauthorized";
            case FORBIDDEN -> "forbidden";
            case NOT_FOUND -> "not-found";
            case CONFLICT -> "conflict";
            case UNPROCESSABLE_CONTENT -> "business-rule";
            case INTERNAL_SERVER_ERROR -> "internal-error";
            default -> "request-not-supported";
        };
    }

    private static String titleFor(HttpStatus status) {
        return switch (status) {
            case BAD_REQUEST -> "Entrada inválida";
            case UNAUTHORIZED -> "No autenticado";
            case FORBIDDEN -> "Acceso denegado";
            case NOT_FOUND -> "Recurso no encontrado";
            case CONFLICT -> "Conflicto con el estado actual";
            case UNPROCESSABLE_CONTENT -> "Regla de negocio incumplida";
            case INTERNAL_SERVER_ERROR -> "Error interno";
            default -> "Petición no admitida";
        };
    }
}

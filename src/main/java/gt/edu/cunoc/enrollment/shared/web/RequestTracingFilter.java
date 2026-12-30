package gt.edu.cunoc.enrollment.shared.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.slf4j.event.Level;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

// Va antes que la seguridad, para que un 401 también tenga su traceId
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
class RequestTracingFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(RequestTracingFilter.class);
    private static final String HEADER = "X-Trace-Id";
    private static final String TRACE_ID = "traceId";
    private static final String HEALTH_PATH = "/actuator/health";
    // Lo que envía el cliente termina en el log: solo se acepta corto y sin caracteres especiales
    private static final Pattern SAFE_ID = Pattern.compile("[A-Za-z0-9-]{1,64}");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long start = System.nanoTime();
        String traceId = traceIdOf(request);
        MDC.put(TRACE_ID, traceId);
        response.setHeader(HEADER, traceId);
        try {
            chain.doFilter(request, response);
        } finally {
            logCompletion(request, response, start);
            // El hilo se reutiliza y la siguiente petición no debe heredar este id
            MDC.remove(TRACE_ID);
        }
    }

    private static String traceIdOf(HttpServletRequest request) {
        String received = request.getHeader(HEADER);
        return received != null && SAFE_ID.matcher(received).matches() ? received : UUID.randomUUID().toString();
    }

    // Sin parámetros, cuerpo ni cabeceras: pueden traer datos personales o el token
    private static void logCompletion(HttpServletRequest request, HttpServletResponse response, long start) {
        log.atLevel(levelFor(request, response)).log("{} {} -> {} ({} ms)", request.getMethod(),
                request.getRequestURI(), response.getStatus(),
                TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start));
    }

    // Docker consulta la salud cada pocos segundos: solo interesa cuando falla
    private static Level levelFor(HttpServletRequest request, HttpServletResponse response) {
        boolean healthy = HEALTH_PATH.equals(request.getRequestURI()) && response.getStatus() < 400;
        return healthy ? Level.DEBUG : Level.INFO;
    }
}

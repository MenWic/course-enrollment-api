package gt.edu.cunoc.enrollment;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.logging.LoggingSystem;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static com.jayway.jsonpath.JsonPath.read;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Lo que se puede saber de una petición leyendo solo el log del contenedor
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("docker")
@Import(PostgresTestConfiguration.class)
@ExtendWith(OutputCaptureExtension.class)
class RequestTracingIT {
    private static final String TRACE_HEADER = "X-Trace-Id";

    @Autowired
    private MockMvc mvc;

    // Spring configura el log una vez por JVM: sin esto conserva el formato de las pruebas anteriores
    @BeforeAll
    static void applyLogFormatOfTheProfile() {
        LoggingSystem.get(RequestTracingIT.class.getClassLoader()).cleanUp();
    }

    @Test
    void logsTheRequestAsJsonWithTheTraceIdOfTheClient(CapturedOutput output) throws Exception {
        mvc.perform(get("/api/students/1/courses").header(TRACE_HEADER, "client-trace-1"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(TRACE_HEADER, "client-trace-1"));

        String line = lineWith(output, "client-trace-1");
        assertThat(read(line, "$.traceId").toString()).isEqualTo("client-trace-1");
        assertThat(read(line, "$.message").toString()).startsWith("GET /api/students/1/courses -> 401");
    }

    @Test
    void generatesTraceIdWhenTheClientSendsNone() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(header().string(TRACE_HEADER, matchesPattern("[a-f0-9-]{36}")));
    }

    @Test
    void replacesUnsafeTraceId(CapturedOutput output) throws Exception {
        mvc.perform(get("/api/students/2/courses").header(TRACE_HEADER, "falso\" nivel=ERROR"))
                .andExpect(header().string(TRACE_HEADER, matchesPattern("[a-f0-9-]{36}")));

        assertThat(output).contains("/api/students/2/courses").doesNotContain("falso");
    }

    @Test
    void keepsCredentialsAndParametersOutOfTheLog(CapturedOutput output) throws Exception {
        mvc.perform(post("/api/auth/login?origen=parametro-privado").header(TRACE_HEADER, "client-trace-2")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"username": "usuario-privado", "password": "clave-privada"}"""))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/students/3/courses").header(HttpHeaders.AUTHORIZATION, "Bearer token-privado"))
                .andExpect(status().isUnauthorized());

        assertThat(output).contains("client-trace-2", "/api/students/3/courses")
                .doesNotContain("parametro-privado", "usuario-privado", "clave-privada", "token-privado");
    }

    @Test
    void doesNotLogSuccessfulHealthChecks(CapturedOutput output) throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());

        assertThat(output).doesNotContain("/actuator/health");
    }

    private static String lineWith(CapturedOutput output, String text) {
        return output.getOut().lines().filter(line -> line.contains(text)).findFirst().orElseThrow();
    }
}

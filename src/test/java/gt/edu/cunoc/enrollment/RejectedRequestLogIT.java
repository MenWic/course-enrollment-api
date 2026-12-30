package gt.edu.cunoc.enrollment;

import java.io.IOException;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;

// Peticiones que Tomcat no puede leer: hace falta un servidor real para ver qué queda en el log
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(PostgresTestConfiguration.class)
@ExtendWith(OutputCaptureExtension.class)
class RejectedRequestLogIT {
    @LocalServerPort
    private int port;

    @Test
    void keepsParametersOfMalformedUrlOutOfTheLog(CapturedOutput output) throws IOException {
        String response = send("GET /api/courses/A/students?from=[parametro-privado| HTTP/1.1\r\n"
                + "Host: localhost\r\n\r\n");

        assertThat(response).startsWith("HTTP/1.1 400");
        assertThat(output).doesNotContain("parametro-privado");
    }

    @Test
    void keepsMalformedAuthorizationHeaderOutOfTheLog(CapturedOutput output) throws IOException {
        send("GET /actuator/health HTTP/1.1\r\nHost: localhost\r\nAuthorization Bearer token-privado\r\n"
                + "Connection: close\r\n\r\n");

        assertThat(output).doesNotContain("token-privado");
    }

    @Test
    void keepsUndecodableParametersOutOfTheLog(CapturedOutput output) throws IOException {
        String response = send("GET /swagger-ui.html?clave=valor-privado%zz HTTP/1.1\r\nHost: localhost\r\n"
                + "Connection: close\r\n\r\n");

        assertThat(response).startsWith("HTTP/1.1 400");
        assertThat(output).doesNotContain("valor-privado");
    }

    private String send(String request) throws IOException {
        try (Socket socket = new Socket("localhost", port)) {
            socket.setSoTimeout(5000);
            socket.getOutputStream().write(request.getBytes(StandardCharsets.US_ASCII));
            return new String(socket.getInputStream().readAllBytes(), StandardCharsets.US_ASCII);
        }
    }
}

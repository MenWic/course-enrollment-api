package gt.edu.cunoc.enrollment;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static com.jayway.jsonpath.JsonPath.read;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Inicio de sesión real y tokens firmados: quién entra, quién no y con qué respuesta
@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestConfiguration.class)
class SecurityIT {
    private static final String ISSUER = "course-enrollment-api";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcClient jdbc;

    @Value("${enrollment.jwt.secret}")
    private String secret;

    @Value("${enrollment.initial-users.admin-password}")
    private String adminPassword;

    @Value("${enrollment.initial-users.assistant-password}")
    private String assistantPassword;

    @Test
    void adminRegistersCourses() throws Exception {
        registerCourse("SEC-1", tokenOf("admin", adminPassword)).andExpect(status().isCreated());
    }

    @Test
    void assistantWithoutThePermissionCannotRegisterCourses() throws Exception {
        expectProblem(registerCourse("SEC-2", tokenOf("asistente", assistantPassword)), 403, "forbidden")
                .andExpect(jsonPath("$.instance").value("/api/courses"));
    }

    @Test
    void assistantUsesTheOperationsThatOnlyNeedAuthentication() throws Exception {
        mvc.perform(json(post("/api/students"), """
                {"carnet": "SEC-3", "name": "Ana López", "email": "ana@cunoc.edu.gt"}""")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenOf("asistente", assistantPassword)))
                .andExpect(status().isCreated());
    }

    @Test
    void everyOperationRequiresToken() throws Exception {
        expectUnauthorized(mvc.perform(post("/api/students")));
        expectUnauthorized(mvc.perform(post("/api/courses")));
        expectUnauthorized(mvc.perform(post("/api/students/1/courses")));
        expectUnauthorized(mvc.perform(get("/api/students/1/courses")));
        expectUnauthorized(mvc.perform(get("/api/courses/SEC-1/students")));
        expectUnauthorized(mvc.perform(get("/logout")));
        expectUnauthorized(mvc.perform(get("/ruta-no-declarada")));
    }

    @Test
    void acceptsTokenWithValidSignatureExpirationAndIssuer() throws Exception {
        registerCourse("SEC-4", sign(secret, ISSUER, Duration.ofMinutes(5))).andExpect(status().isCreated());
    }

    @Test
    void rejectsTokenSignedWithAnotherKey() throws Exception {
        expectUnauthorized(registerCourse("SEC-5", sign("x".repeat(32), ISSUER, Duration.ofMinutes(5))));
    }

    @Test
    void rejectsExpiredToken() throws Exception {
        expectUnauthorized(registerCourse("SEC-6", sign(secret, ISSUER, Duration.ofMinutes(-5))));
    }

    @Test
    void rejectsTokenFromAnotherIssuer() throws Exception {
        expectUnauthorized(registerCourse("SEC-7", sign(secret, "otra-api", Duration.ofMinutes(5))));
    }

    @Test
    void answersTheSameForWrongPasswordAndUnknownUser() throws Exception {
        for (String username : List.of("admin", "nadie")) {
            expectUnauthorized(login(username, "incorrecta"))
                    .andExpect(jsonPath("$.detail").value("Usuario o contraseña incorrectos"));
        }
    }

    @Test
    void requiresUsernameAndPassword() throws Exception {
        expectProblem(mvc.perform(json(post("/api/auth/login"), "{}")), 400, "invalid-input")
                .andExpect(jsonPath("$.errors[*].field", containsInAnyOrder("username", "password")));
    }

    @Test
    void documentationIsPublic() throws Exception {
        mvc.perform(get("/openapi.yaml")).andExpect(status().isOk());
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs/swagger-config")).andExpect(status().isOk());
    }

    @Test
    void healthIsPublicAndOnlyTellsTheStatus() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk())
                .andExpect(content().string("{\"status\":\"UP\"}"));
    }

    @Test
    void doesNotExposeOtherActuatorEndpoints() throws Exception {
        String token = tokenOf("admin", adminPassword);
        for (String path : List.of("/actuator", "/actuator/env", "/actuator/info", "/actuator/loggers",
                "/actuator/health/db", "/actuator/health/readiness")) {
            expectUnauthorized(mvc.perform(get(path)));
            mvc.perform(get(path).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isNotFound());
        }
    }

    @Test
    void storesPasswordsAsBCryptHashes() {
        List<String> hashes = jdbc.sql("SELECT password_hash FROM users").query(String.class).list();

        assertThat(hashes).hasSize(2).allMatch(hash -> hash.startsWith("$2"));
    }

    private ResultActions login(String username, String password) throws Exception {
        return mvc.perform(json(post("/api/auth/login"), """
                {"username": "%s", "password": "%s"}""".formatted(username, password)));
    }

    private String tokenOf(String username, String password) throws Exception {
        ResultActions response = login(username, password).andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(1800));
        return read(response.andReturn().getResponse().getContentAsString(), "$.accessToken");
    }

    private ResultActions registerCourse(String code, String token) throws Exception {
        return mvc.perform(json(post("/api/courses"), """
                {"code": "%s", "name": "Software Avanzado", "capacity": 30}""".formatted(code))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    // Token propio de la prueba, para variar la clave, el emisor o la expiración
    private static String sign(String key, String issuer, Duration untilExpiration) {
        Instant expiresAt = Instant.now().plus(untilExpiration);
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer(issuer).subject("admin")
                .issuedAt(expiresAt.minus(Duration.ofMinutes(30))).expiresAt(expiresAt)
                .claim("permissions", List.of("courses:write")).build();
        SecretKeySpec signingKey = new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        return new NimbusJwtEncoder(new ImmutableSecret<>(signingKey))
                .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }

    private static ResultActions expectUnauthorized(ResultActions response) throws Exception {
        return expectProblem(response, 401, "unauthorized")
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"));
    }

    private static ResultActions expectProblem(ResultActions response, int status, String type) throws Exception {
        return response.andExpect(status().is(status))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://course-enrollment.example/problems/" + type))
                .andExpect(jsonPath("$.status").value(status))
                .andExpect(jsonPath("$.detail").isNotEmpty());
    }
}

package gt.edu.cunoc.enrollment;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static com.jayway.jsonpath.JsonPath.read;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Contrato HTTP completo: cada prueba usa sus propios carnés y códigos para no depender del orden
@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestConfiguration.class)
class EnrollmentApiIT {
    @Autowired
    private MockMvc mvc;

    @Test
    void registersStudent() throws Exception {
        registerStudent("API-1").andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.carnet").value("API-1"));
    }

    @Test
    void rejectsRepeatedCarnet() throws Exception {
        registerStudent("API-7");

        expectProblem(registerStudent("API-7"), 409, "conflict");
    }

    @Test
    void registersCourse() throws Exception {
        registerCourse("API-1", 30).andExpect(status().isCreated())
                .andExpect(jsonPath("$.capacity").value(30));
    }

    @Test
    void rejectsRepeatedCourseCode() throws Exception {
        registerCourse("API-7", 30);

        expectProblem(registerCourse("API-7", 10), 409, "conflict");
    }

    @Test
    void listsEveryInvalidFieldOfTheStudent() throws Exception {
        expectInvalidFields(postJson("/api/students", """
                {"carnet": " ", "email": "no-es-correo"}"""), "carnet", "name", "email");
    }

    @Test
    void listsEveryMissingFieldOfTheCourse() throws Exception {
        expectInvalidFields(postJson("/api/courses", "{}"), "code", "name", "capacity");
    }

    @Test
    void requiresTheCourseCodeToAssign() throws Exception {
        expectInvalidFields(postJson("/api/students/1/courses", "{}"), "courseCode");
    }

    @Test
    void rejectsTextLongerThanTheContractAllows() throws Exception {
        expectInvalidFields(registerStudent("9".repeat(21)), "carnet");
        expectInvalidFields(registerCourse("9".repeat(21), 5), "code");
    }

    @Test
    void rejectsCapacityThatIsNotAnInteger() throws Exception {
        for (String capacity : new String[] {"1.5", "\"5\""}) {
            expectProblem(postJson("/api/courses", """
                    {"code": "API-8", "name": "Software Avanzado", "capacity": %s}""".formatted(capacity)),
                    400, "invalid-input");
        }
    }

    @Test
    void rejectsCapacityThatIsNotPositive() throws Exception {
        expectInvalidFields(registerCourse("API-2", 0), "capacity");
    }

    @Test
    void assignsCourseAndListsIt() throws Exception {
        int student = idOf(registerStudent("API-3"));
        registerCourse("API-3", 1);

        assign(student, "API-3").andExpect(status().isCreated())
                .andExpect(jsonPath("$.studentId").value(student))
                .andExpect(jsonPath("$.courseCode").value("API-3"))
                .andExpect(jsonPath("$.assignedAt").isNotEmpty());

        mvc.perform(get("/api/students/{id}/courses", student)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].code").value("API-3"));
    }

    @Test
    void listsCoursesOrderedByCode() throws Exception {
        int student = idOf(registerStudent("API-9"));
        registerCourse("API-9B", 5);
        registerCourse("API-9A", 5);
        assign(student, "API-9B");
        assign(student, "API-9A");

        mvc.perform(get("/api/students/{id}/courses", student))
                .andExpect(jsonPath("$[*].code", contains("API-9A", "API-9B")));
    }

    @Test
    void rejectsRepeatedCourse() throws Exception {
        int student = idOf(registerStudent("API-4"));
        registerCourse("API-4", 5);
        assign(student, "API-4");

        expectProblem(assign(student, "API-4"), 409, "conflict");
    }

    @Test
    void rejectsCourseWithoutSeats() throws Exception {
        int first = idOf(registerStudent("API-5A"));
        int second = idOf(registerStudent("API-5B"));
        registerCourse("API-5", 1);
        assign(first, "API-5");

        expectProblem(assign(second, "API-5"), 422, "business-rule");
    }

    @Test
    void reportsMissingStudentAndMissingCourse() throws Exception {
        int student = idOf(registerStudent("API-6"));

        expectProblem(assign(student, "NO-EXISTE"), 404, "not-found");
        expectProblem(assign(999999, "NO-EXISTE"), 404, "not-found");
        expectProblem(mvc.perform(get("/api/students/999999/courses")), 404, "not-found");
    }

    @Test
    void keepsTheErrorFormatForFrameworkErrors() throws Exception {
        expectProblem(postJson("/api/students", "{no es json"), 400, "invalid-input");
        expectProblem(mvc.perform(get("/api/students/abc/courses")), 400, "invalid-input");
        expectProblem(mvc.perform(get("/api/ruta-inexistente")), 404, "not-found");
        expectProblem(mvc.perform(get("/api/students")), 405, "request-not-supported");
    }

    private ResultActions registerStudent(String carnet) throws Exception {
        return postJson("/api/students", """
                {"carnet": "%s", "name": "Ana López", "email": "ana@cunoc.edu.gt"}""".formatted(carnet));
    }

    private ResultActions registerCourse(String code, int capacity) throws Exception {
        return postJson("/api/courses", """
                {"code": "%s", "name": "Software Avanzado", "capacity": %d}""".formatted(code, capacity));
    }

    private ResultActions assign(int student, String code) throws Exception {
        return postJson("/api/students/" + student + "/courses", """
                {"courseCode": "%s"}""".formatted(code));
    }

    private ResultActions postJson(String path, String body) throws Exception {
        return mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static int idOf(ResultActions response) throws Exception {
        return read(response.andReturn().getResponse().getContentAsString(), "$.id");
    }

    private static void expectInvalidFields(ResultActions response, String... fields) throws Exception {
        expectProblem(response, 400, "invalid-input")
                .andExpect(jsonPath("$.errors[*].field", containsInAnyOrder(fields)));
    }

    private static ResultActions expectProblem(ResultActions response, int status, String type) throws Exception {
        return response.andExpect(status().is(status))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://course-enrollment.example/problems/" + type))
                .andExpect(jsonPath("$.title").isNotEmpty())
                .andExpect(jsonPath("$.status").value(status))
                .andExpect(jsonPath("$.detail").isNotEmpty())
                .andExpect(jsonPath("$.instance").isNotEmpty());
    }
}

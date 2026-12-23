package gt.edu.cunoc.enrollment.usecases.liststudentcourses.http;

import gt.edu.cunoc.enrollment.usecases.liststudentcourses.core.ListStudentCoursesQuery;
import gt.edu.cunoc.enrollment.usecases.liststudentcourses.core.ListStudentCoursesUseCase;
import gt.edu.cunoc.enrollment.usecases.liststudentcourses.core.StudentCourse;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

// REPR: un Endpoint por operación; solo traduce HTTP y delega en el caso de uso
@RestController
class ListStudentCoursesEndpoint {
    private final ListStudentCoursesUseCase useCase;

    ListStudentCoursesEndpoint(ListStudentCoursesUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping("/api/students/{id}/courses")
    public List<StudentCourseResponse> list(@PathVariable Long id) {
        return useCase.execute(new ListStudentCoursesQuery(id)).stream()
                .map(StudentCourseResponse::from)
                .toList();
    }

    private record StudentCourseResponse(String code, String name, int capacity) {

        static StudentCourseResponse from(StudentCourse course) {
            return new StudentCourseResponse(course.code(), course.name(), course.capacity());
        }
    }
}

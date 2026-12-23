package gt.edu.cunoc.enrollment.usecases.registercourse.core;

import gt.edu.cunoc.enrollment.core.exception.CourseCodeAlreadyRegisteredException;
import gt.edu.cunoc.enrollment.core.port.out.ICourseRepository;
import gt.edu.cunoc.enrollment.domain.Course;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "registrar curso": el código es único y el cupo es mayor que cero
@Service
public class RegisterCourseUseCase {
    private final ICourseRepository courses;

    public RegisterCourseUseCase(ICourseRepository courses) {
        this.courses = courses;
    }

    @Transactional
    public RegisterCourseResult execute(RegisterCourseCommand command) {
        Course course = Course.register(command.code(), command.name(), command.capacity());
        if (courses.existsByCode(course.code())) {
            throw new CourseCodeAlreadyRegisteredException(course.code());
        }

        Course saved = courses.save(course);
        return new RegisterCourseResult(saved.id(), saved.code(), saved.name(), saved.capacity());
    }
}

package gt.edu.cunoc.enrollment.usecases.assigncourse.core;

import gt.edu.cunoc.enrollment.core.exception.CourseAlreadyAssignedException;
import gt.edu.cunoc.enrollment.core.exception.CourseNotFoundException;
import gt.edu.cunoc.enrollment.core.exception.StudentNotFoundException;
import gt.edu.cunoc.enrollment.core.port.out.ICourseAssignmentRepository;
import gt.edu.cunoc.enrollment.core.port.out.ICourseRepository;
import gt.edu.cunoc.enrollment.core.port.out.IStudentRepository;
import gt.edu.cunoc.enrollment.domain.Course;
import gt.edu.cunoc.enrollment.domain.CourseAssignment;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "asignar curso": estudiante y curso existen, el curso no se repite y hay cupo
@Service
public class AssignCourseUseCase {
    private final IStudentRepository students;
    private final ICourseRepository courses;
    private final ICourseAssignmentRepository assignments;

    public AssignCourseUseCase(IStudentRepository students, ICourseRepository courses,
            ICourseAssignmentRepository assignments) {
        this.students = students;
        this.courses = courses;
        this.assignments = assignments;
    }

    @Transactional
    public AssignCourseResult execute(AssignCourseCommand command) {
        if (!students.existsById(command.studentId())) {
            throw new StudentNotFoundException(command.studentId());
        }
        String code = Course.normalizeCode(command.courseCode());
        Course course = courses.findByCode(code).orElseThrow(() -> new CourseNotFoundException(code));
        if (assignments.exists(command.studentId(), course.id())) {
            throw new CourseAlreadyAssignedException();
        }
        course.ensureSeatAvailable(assignments.countByCourseId(course.id()));

        CourseAssignment saved = assignments.save(CourseAssignment.of(command.studentId(), course.id()));
        return new AssignCourseResult(saved.id(), saved.studentId(), course.code(), course.name());
    }
}

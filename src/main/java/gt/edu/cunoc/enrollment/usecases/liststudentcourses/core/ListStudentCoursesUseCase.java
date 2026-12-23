package gt.edu.cunoc.enrollment.usecases.liststudentcourses.core;

import gt.edu.cunoc.enrollment.core.exception.StudentNotFoundException;
import gt.edu.cunoc.enrollment.core.port.out.ICourseAssignmentRepository;
import gt.edu.cunoc.enrollment.core.port.out.IStudentRepository;
import java.util.List;
import org.springframework.stereotype.Service;

// Caso de uso "cursos del estudiante": un estudiante sin cursos es una lista vacía, no un error
@Service
public class ListStudentCoursesUseCase {
    private final IStudentRepository students;
    private final ICourseAssignmentRepository assignments;

    public ListStudentCoursesUseCase(IStudentRepository students, ICourseAssignmentRepository assignments) {
        this.students = students;
        this.assignments = assignments;
    }

    public List<StudentCourse> execute(ListStudentCoursesQuery query) {
        if (!students.existsById(query.studentId())) {
            throw new StudentNotFoundException(query.studentId());
        }
        return assignments.findCoursesByStudentId(query.studentId()).stream()
                .map(course -> new StudentCourse(course.code(), course.name(), course.capacity()))
                .toList();
    }
}

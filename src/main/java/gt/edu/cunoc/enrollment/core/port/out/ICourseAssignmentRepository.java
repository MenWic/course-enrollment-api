package gt.edu.cunoc.enrollment.core.port.out;

import gt.edu.cunoc.enrollment.domain.Course;
import gt.edu.cunoc.enrollment.domain.CourseAssignment;
import java.util.List;

public interface ICourseAssignmentRepository {

    CourseAssignment save(CourseAssignment assignment);

    boolean exists(Long studentId, Long courseId);

    long countByCourseId(Long courseId);

    List<Course> findCoursesByStudentId(Long studentId);
}

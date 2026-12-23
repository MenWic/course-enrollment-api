package gt.edu.cunoc.enrollment.usecases.listcoursestudents.core;

import java.time.Instant;
import java.util.List;

public interface ICourseStudentsQueryRepository {
    // Rango semiabierto: incluye start y excluye end
    List<CourseStudent> findAssignedBetween(String courseCode, Instant start, Instant end);
}

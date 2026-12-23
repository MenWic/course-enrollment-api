package gt.edu.cunoc.enrollment.usecases.assigncourse.core;

import java.time.Instant;

public record AssignCourseResult(Long id, Long studentId, String courseCode, String courseName, Instant assignedAt) {
}

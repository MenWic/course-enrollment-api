package gt.edu.cunoc.enrollment.usecases.listcoursestudents.core;

import java.time.LocalDate;

public record ListCourseStudentsQuery(String courseCode, LocalDate from, LocalDate to) {
}

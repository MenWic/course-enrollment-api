package gt.edu.cunoc.enrollment.domain;

// Curso con un cupo máximo; decide si todavía admite estudiantes
public record Course(Long id, String code, String name, int capacity) {

    public Course {
        if (capacity <= 0) {
            throw new InvalidCourseCapacityException();
        }
    }

    public static Course register(String code, String name, int capacity) {
        return new Course(null, code.strip(), name.strip(), capacity);
    }

    public void ensureSeatAvailable(long assignedStudents) {
        if (assignedStudents >= capacity) {
            throw new CourseFullException(code);
        }
    }
}

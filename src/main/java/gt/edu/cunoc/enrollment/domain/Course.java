package gt.edu.cunoc.enrollment.domain;

import java.util.Locale;

// Curso con un cupo máximo; decide si todavía admite estudiantes
public record Course(Long id, String code, String name, int capacity) {

    public Course {
        if (capacity <= 0) {
            throw new InvalidCourseCapacityException();
        }
    }

    public static Course register(String code, String name, int capacity) {
        return new Course(null, normalizeCode(code), name.strip(), capacity);
    }

    // Quien busca por código debe normalizar igual que quien lo registra
    public static String normalizeCode(String code) {
        return code.strip().toUpperCase(Locale.ROOT);
    }

    public void ensureSeatAvailable(long assignedStudents) {
        if (assignedStudents >= capacity) {
            throw new CourseFullException(code);
        }
    }
}

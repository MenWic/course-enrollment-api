package gt.edu.cunoc.enrollment.domain;

// Asignación de un curso a un estudiante; referencia a ambos por su id
public record CourseAssignment(Long id, Long studentId, Long courseId) {

    public static CourseAssignment of(Long studentId, Long courseId) {
        return new CourseAssignment(null, studentId, courseId);
    }
}

package gt.edu.cunoc.enrollment.domain;

// Curso con un cupo máximo; cada asignación ocupa uno de sus lugares disponibles
public record Course(Long id, String code, String name, int capacity, int availableSeats) {

    public Course {
        if (capacity <= 0) {
            throw new InvalidCourseCapacityException();
        }
    }

    public static Course register(String code, String name, int capacity) {
        return new Course(null, code.strip(), name.strip(), capacity, capacity);
    }

    public Course takeSeat() {
        if (availableSeats == 0) {
            throw new CourseFullException(code);
        }
        return new Course(id, code, name, capacity, availableSeats - 1);
    }
}

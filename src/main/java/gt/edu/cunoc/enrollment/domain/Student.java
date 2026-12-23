package gt.edu.cunoc.enrollment.domain;

import java.util.Locale;

// Estudiante de la unidad académica; el carné lo identifica ante el negocio
public record Student(Long id, String carnet, String name, String email) {

    public static Student register(String carnet, String name, String email) {
        return new Student(null, carnet.strip(), name.strip(), email.strip().toLowerCase(Locale.ROOT));
    }
}

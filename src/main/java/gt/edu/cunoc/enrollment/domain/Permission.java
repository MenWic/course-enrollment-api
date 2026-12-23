package gt.edu.cunoc.enrollment.domain;

// Lo que un usuario puede hacer; el código es el que viaja en el token
public enum Permission {
    COURSES_WRITE("courses:write");

    private final String code;

    Permission(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}

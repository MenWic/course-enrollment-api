package gt.edu.cunoc.enrollment.domain;

import java.util.Set;

// Agrupa permisos; la API autoriza por permiso, nunca por rol
public enum Role {
    ADMIN(Set.of(Permission.COURSES_WRITE)),
    ASSISTANT(Set.of());

    private final Set<Permission> permissions;

    Role(Set<Permission> permissions) {
        this.permissions = permissions;
    }

    public Set<Permission> permissions() {
        return permissions;
    }
}

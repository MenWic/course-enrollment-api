package gt.edu.cunoc.enrollment.domain;

public record User(String username, String passwordHash, Role role) {
}

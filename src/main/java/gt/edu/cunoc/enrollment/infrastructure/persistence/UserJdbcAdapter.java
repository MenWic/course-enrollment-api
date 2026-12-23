package gt.edu.cunoc.enrollment.infrastructure.persistence;

import gt.edu.cunoc.enrollment.domain.Role;
import gt.edu.cunoc.enrollment.domain.User;
import gt.edu.cunoc.enrollment.usecases.login.core.IUserRepository;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

// Adaptador de lectura de los usuarios que pueden iniciar sesión
@Component
class UserJdbcAdapter implements IUserRepository {
    private final JdbcClient jdbc;

    UserJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return jdbc.sql("SELECT username, password_hash, role FROM users WHERE username = :username")
                .param("username", username)
                .query((row, index) -> new User(row.getString("username"), row.getString("password_hash"),
                        Role.valueOf(row.getString("role"))))
                .optional();
    }
}

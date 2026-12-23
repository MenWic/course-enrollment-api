package gt.edu.cunoc.enrollment.infrastructure.security;

import gt.edu.cunoc.enrollment.domain.Role;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

// Crea los usuarios al arrancar y no en una migración, para que sus contraseñas queden fuera de Git
@Component
class InitialUsersLoader implements ApplicationRunner {
    private final JdbcClient jdbc;
    private final PasswordEncoder encoder;
    private final InitialUsersSettings settings;

    InitialUsersLoader(JdbcClient jdbc, PasswordEncoder encoder, InitialUsersSettings settings) {
        this.jdbc = jdbc;
        this.encoder = encoder;
        this.settings = settings;
    }

    @Override
    public void run(ApplicationArguments args) {
        createIfMissing("admin", settings.adminPassword(), Role.ADMIN);
        createIfMissing("asistente", settings.assistantPassword(), Role.ASSISTANT);
    }

    private void createIfMissing(String username, String password, Role role) {
        jdbc.sql("""
                INSERT INTO users (username, password_hash, role) VALUES (:username, :passwordHash, :role)
                ON CONFLICT (username) DO NOTHING
                """)
                .param("username", username)
                .param("passwordHash", encoder.encode(password))
                .param("role", role.name())
                .update();
    }
}

package gt.edu.cunoc.enrollment.usecases.login.core;

public interface IPasswordVerifier {

    boolean matches(String rawPassword, String passwordHash);

    // Tarda lo mismo que una comparación real: el tiempo no revela qué usuarios existen
    void simulateMatch(String rawPassword);
}

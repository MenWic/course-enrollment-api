package gt.edu.cunoc.enrollment.usecases.login.core;

import gt.edu.cunoc.enrollment.domain.User;
import java.util.Optional;

public interface IUserRepository {

    Optional<User> findByUsername(String username);
}

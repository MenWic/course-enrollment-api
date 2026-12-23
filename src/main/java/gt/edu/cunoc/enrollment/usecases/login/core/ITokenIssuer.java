package gt.edu.cunoc.enrollment.usecases.login.core;

import gt.edu.cunoc.enrollment.domain.User;

public interface ITokenIssuer {

    AccessToken issue(User user);
}

package gt.edu.cunoc.enrollment.usecases.login.core;

import java.time.Duration;

public record AccessToken(String value, Duration validity) {
}

package gt.edu.cunoc.enrollment.infrastructure.security;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("enrollment.initial-users")
record InitialUsersSettings(
        @NotBlank(message = "ADMIN_PASSWORD es obligatoria")
        String adminPassword,

        @NotBlank(message = "ASSISTANT_PASSWORD es obligatoria")
        String assistantPassword
) {
}

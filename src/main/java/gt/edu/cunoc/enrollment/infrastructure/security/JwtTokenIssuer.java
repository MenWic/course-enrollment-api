package gt.edu.cunoc.enrollment.infrastructure.security;

import gt.edu.cunoc.enrollment.domain.Permission;
import gt.edu.cunoc.enrollment.domain.User;
import gt.edu.cunoc.enrollment.usecases.login.core.AccessToken;
import gt.edu.cunoc.enrollment.usecases.login.core.ITokenIssuer;
import java.time.Instant;
import java.util.List;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

// Firma el token con los permisos del usuario; quien lo valida no vuelve a consultar la base
@Component
class JwtTokenIssuer implements ITokenIssuer {
    private final JwtEncoder encoder;
    private final JwtSettings settings;

    JwtTokenIssuer(JwtEncoder encoder, JwtSettings settings) {
        this.encoder = encoder;
        this.settings = settings;
    }

    @Override
    public AccessToken issue(User user) {
        Instant now = Instant.now();
        List<String> permissions = user.role().permissions().stream().map(Permission::code).toList();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(settings.issuer())
                .subject(user.username())
                .issuedAt(now)
                .expiresAt(now.plus(settings.validity()))
                .claim(SecurityConfig.PERMISSIONS_CLAIM, permissions)
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new AccessToken(token, settings.validity());
    }
}

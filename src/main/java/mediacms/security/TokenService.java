package mediacms.security;

import mediacms.user.User;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class TokenService {

    private final JwtEncoder encoder;
    private final JwtProperties properties;
    private final RevokedTokenStore revokedTokens;
    private final Clock clock;

    public TokenService(JwtEncoder encoder, JwtProperties properties, RevokedTokenStore revokedTokens, Clock clock) {
        this.encoder = encoder;
        this.properties = properties;
        this.revokedTokens = revokedTokens;
        this.clock = clock;
    }

    /**
     * Токен с id пользователя и ролью. jti нужен, чтобы отозвать токен при выходе,
     * ver - чтобы отозвать все токены пользователя при смене роли.
     */
    public IssuedToken issue(User user) {
        Instant now = clock.instant();
        Instant expiresAt = now.plus(properties.ttl());
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(properties.issuer())
                .subject(user.getUsername())
                .id(UUID.randomUUID().toString())
                .issuedAt(now)
                .expiresAt(expiresAt)
                .claim(AuthUser.USER_ID_CLAIM, user.getId())
                .claim(AuthUser.ROLES_CLAIM, List.of(user.getRole().name()))
                .claim(AuthUser.TOKEN_VERSION_CLAIM, revokedTokens.currentVersion(user.getId()))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String value = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new IssuedToken(value, expiresAt);
    }
}

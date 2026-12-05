package mediacms.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import mediacms.user.Role;
import mediacms.user.User;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TokenServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-05T12:00:00Z");
    private final SecretKey key = new SecretKeySpec(
            "unit-test-secret-0123456789-abcdefghij".getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    private final RevokedTokenStore revokedTokens = mock(RevokedTokenStore.class);
    private final TokenService service = new TokenService(new NimbusJwtEncoder(new ImmutableSecret<>(key)),
            new JwtProperties("unused", "media-cms", Duration.ofMinutes(30)), revokedTokens,
            Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void tokenCarriesUserIdRoleAndExpiry() {
        User user = new User("anna", "hash", Role.EDITOR);
        ReflectionTestUtils.setField(user, "id", 42L);
        when(revokedTokens.currentVersion(42L)).thenReturn(3L);

        IssuedToken token = service.issue(user);
        Jwt jwt = decoder().decode(token.value());

        assertThat(token.expiresAt()).isEqualTo(NOW.plus(Duration.ofMinutes(30)));
        assertThat(jwt.getSubject()).isEqualTo("anna");
        assertThat(jwt.getClaimAsString("iss")).isEqualTo("media-cms");
        assertThat(jwt.getId()).isNotBlank();
        assertThat(jwt.getExpiresAt()).isEqualTo(token.expiresAt());
        assertThat(((Number) jwt.getClaim(AuthUser.TOKEN_VERSION_CLAIM)).longValue()).isEqualTo(3);
        AuthUser authUser = AuthUser.from(jwt);
        assertThat(authUser).isEqualTo(new AuthUser(42, "anna", Role.EDITOR));
        assertThat(authUser.isAdmin()).isFalse();
    }

    @Test
    void everyTokenHasItsOwnId() {
        User user = new User("anna", "hash", Role.READER);
        ReflectionTestUtils.setField(user, "id", 1L);

        assertThat(decoder().decode(service.issue(user).value()).getId())
                .isNotEqualTo(decoder().decode(service.issue(user).value()).getId());
    }

    @Test
    void tokenWithoutRolesIsReader() {
        Jwt jwt = Jwt.withTokenValue("t").header("alg", "HS256").subject("x").claim(AuthUser.USER_ID_CLAIM, 7).build();

        assertThat(AuthUser.from(jwt).role()).isEqualTo(Role.READER);
    }

    private NimbusJwtDecoder decoder() {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        // время в тесте зафиксировано, срок действия проверяется отдельно, через expiresAt
        decoder.setJwtValidator(jwt -> OAuth2TokenValidatorResult.success());
        return decoder;
    }
}

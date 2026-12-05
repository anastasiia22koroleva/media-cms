package mediacms.security;

import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

class NotRevokedValidator implements OAuth2TokenValidator<Jwt> {

    private final RevokedTokenStore store;

    NotRevokedValidator(RevokedTokenStore store) {
        this.store = store;
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {
        if (store.isRevoked(jwt.getId())) {
            return failure("токен отозван: выполнен выход");
        }
        Number userId = jwt.getClaim(AuthUser.USER_ID_CLAIM);
        Number version = jwt.getClaim(AuthUser.TOKEN_VERSION_CLAIM);
        long tokenVersion = version == null ? 0 : version.longValue();
        if (userId != null && tokenVersion != store.currentVersion(userId.longValue())) {
            return failure("роль пользователя изменилась, нужен новый вход");
        }
        return OAuth2TokenValidatorResult.success();
    }

    private static OAuth2TokenValidatorResult failure(String description) {
        return OAuth2TokenValidatorResult.failure(new OAuth2Error(OAuth2ErrorCodes.INVALID_TOKEN, description, null));
    }
}

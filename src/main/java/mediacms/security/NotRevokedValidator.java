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
            return OAuth2TokenValidatorResult.failure(
                    new OAuth2Error(OAuth2ErrorCodes.INVALID_TOKEN, "токен отозван: выполнен выход", null));
        }
        return OAuth2TokenValidatorResult.success();
    }
}

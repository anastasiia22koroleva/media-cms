package mediacms.security;

import mediacms.user.UserRoleChangedEvent;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
class TokenRevocationListener {

    private final RevokedTokenStore revokedTokens;

    TokenRevocationListener(RevokedTokenStore revokedTokens) {
        this.revokedTokens = revokedTokens;
    }

    /** После commit смены роли: старые токены пользователя с прежней ролью больше не принимаются. */
    @TransactionalEventListener
    void onRoleChanged(UserRoleChangedEvent event) {
        revokedTokens.revokeAllForUser(event.userId());
    }
}

package mediacms.security;

import mediacms.user.Role;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;

/** Текущий пользователь, восстановленный из JWT. */
public record AuthUser(long id, String username, Role role) {

    public static final String USER_ID_CLAIM = "uid";
    public static final String ROLES_CLAIM = "roles";
    public static final String TOKEN_VERSION_CLAIM = "ver";

    public static AuthUser from(Jwt jwt) {
        Number id = jwt.getClaim(USER_ID_CLAIM);
        List<String> roles = jwt.getClaimAsStringList(ROLES_CLAIM);
        Role role = roles == null || roles.isEmpty() ? Role.READER : Role.valueOf(roles.get(0));
        return new AuthUser(id.longValue(), jwt.getSubject(), role);
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }
}

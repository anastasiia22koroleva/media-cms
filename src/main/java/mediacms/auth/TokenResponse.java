package mediacms.auth;

import mediacms.user.Role;

public record TokenResponse(String accessToken, String tokenType, long expiresIn, Role role) {
}

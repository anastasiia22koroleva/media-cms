package mediacms.auth;

import mediacms.security.IssuedToken;
import mediacms.security.RevokedTokenStore;
import mediacms.security.TokenService;
import mediacms.user.User;
import mediacms.user.UserRepository;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokens;
    private final RevokedTokenStore revokedTokens;
    private final Clock clock;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, TokenService tokens,
                       RevokedTokenStore revokedTokens, Clock clock) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.tokens = tokens;
        this.revokedTokens = revokedTokens;
        this.clock = clock;
    }

    /** Одинаковый ответ и для неизвестного имени, и для неверного пароля - не подсказываем, что есть в базе. */
    @Transactional(readOnly = true)
    public TokenResponse login(String username, String password) {
        User user = users.findByUsername(username)
                .filter(u -> fitsBcrypt(password) && passwordEncoder.matches(password, u.getPasswordHash()))
                .orElseThrow(() -> new BadCredentialsException("Неверное имя пользователя или пароль"));
        IssuedToken token = tokens.issue(user);
        long expiresIn = Duration.between(clock.instant(), token.expiresAt()).toSeconds();
        return new TokenResponse(token.value(), "Bearer", expiresIn, user.getRole());
    }

    public void logout(Jwt jwt) {
        revokedTokens.revoke(jwt.getId(), jwt.getExpiresAt());
    }

    private static boolean fitsBcrypt(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
}

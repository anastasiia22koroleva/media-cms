package mediacms.auth;

import org.springframework.web.bind.annotation.ResponseStatus;
import mediacms.config.ApiErrors;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import mediacms.config.OpenApiConfig;
import mediacms.security.AuthUser;
import mediacms.user.UserResponse;
import mediacms.user.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Аутентификация", description = "Регистрация, вход и выход")
public class AuthController {

    private final UserService users;
    private final AuthService auth;

    public AuthController(UserService users, AuthService auth) {
        this.users = users;
        this.auth = auth;
    }

    @PostMapping("/register")
    @Operation(operationId = "register", summary = "Регистрация", description = "Новый пользователь получает роль READER")
    @ResponseStatus(HttpStatus.CREATED)
    @ApiErrors({400, 409})
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return UserResponse.from(users.register(request.username(), request.password()));
    }

    @PostMapping("/login")
    @Operation(operationId = "login", summary = "Вход", description = "Возвращает JWT для заголовка Authorization: Bearer <token>")
    @ApiErrors({400, 401})
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        return auth.login(request.username(), request.password());
    }

    @PostMapping("/logout")
    @Operation(operationId = "logout", summary = "Выход", description = "Отзывает текущий токен до конца его срока действия")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiErrors({401})
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    public void logout(@AuthenticationPrincipal Jwt jwt) {
        auth.logout(jwt);
    }

    @GetMapping("/me")
    @Operation(operationId = "currentUser", summary = "Текущий пользователь")
    @ApiErrors({401})
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    public UserResponse me(@AuthenticationPrincipal Jwt jwt) {
        return UserResponse.from(users.get(AuthUser.from(jwt).id()));
    }
}

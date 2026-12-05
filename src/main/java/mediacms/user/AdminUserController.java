package mediacms.user;

import mediacms.config.ApiErrors;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import mediacms.common.PageResponse;
import mediacms.config.OpenApiConfig;
import mediacms.security.AuthUser;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/users")
@Tag(name = "Администрирование", description = "Только для ADMIN")
@SecurityRequirement(name = OpenApiConfig.BEARER)
public class AdminUserController {

    private final UserService users;

    public AdminUserController(UserService users) {
        this.users = users;
    }

    @GetMapping
    @Operation(operationId = "listUsers", summary = "Список пользователей", description = "sort: id, username, role, createdAt")
    @ApiErrors({400, 401, 403})
    public PageResponse<UserResponse> list(@ParameterObject @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return users.list(pageable);
    }

    @PatchMapping("/{id}/role")
    @Operation(operationId = "changeUserRole", summary = "Изменить роль пользователя",
            description = "Все выданные пользователю токены сразу перестают действовать: с новой ролью нужно войти заново. Себе роль менять нельзя")
    @ApiErrors({400, 401, 403, 404, 409})
    public UserResponse changeRole(@PathVariable long id, @Valid @RequestBody ChangeRoleRequest request,
                                   @AuthenticationPrincipal Jwt jwt) {
        return UserResponse.from(users.changeRole(id, request.role(), AuthUser.from(jwt)));
    }
}

package mediacms.user;

import mediacms.common.ConflictException;
import mediacms.common.NotFoundException;
import mediacms.common.PageResponse;
import mediacms.security.AuthUser;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    /** Новый пользователь всегда READER: права редактора выдаёт администратор. */
    @Transactional
    public User register(String username, String rawPassword) {
        return create(username, rawPassword, Role.READER);
    }

    /** Создаёт администратора при первом запуске; если такой пользователь уже есть, ничего не делает. */
    @Transactional
    public boolean createAdminIfMissing(String username, String rawPassword) {
        if (users.existsByUsername(username)) {
            return false;
        }
        create(username, rawPassword, Role.ADMIN);
        return true;
    }

    @Transactional(readOnly = true)
    public User get(long id) {
        return users.findById(id).orElseThrow(() -> NotFoundException.user(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> list(Pageable pageable) {
        return PageResponse.of(users.findAll(pageable).map(UserResponse::from));
    }

    @Transactional
    public User changeRole(long userId, Role role, AuthUser actor) {
        if (actor.id() == userId) {
            throw new ConflictException("Нельзя менять роль самому себе");
        }
        User user = get(userId);
        user.changeRole(role);
        return user;
    }

    private User create(String username, String rawPassword, Role role) {
        if (users.existsByUsername(username)) {
            throw new ConflictException("Пользователь " + username + " уже существует");
        }
        try {
            return users.saveAndFlush(new User(username, passwordEncoder.encode(rawPassword), role));
        } catch (DataIntegrityViolationException e) {
            // два одновременных запроса с одним именем: второй упрётся в unique-индекс
            throw new ConflictException("Пользователь " + username + " уже существует");
        }
    }
}

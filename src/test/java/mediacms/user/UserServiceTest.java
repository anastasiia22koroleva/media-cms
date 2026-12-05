package mediacms.user;

import mediacms.common.ConflictException;
import mediacms.common.NotFoundException;
import mediacms.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserServiceTest extends IntegrationTest {

    @Autowired
    private UserService userService;

    @Test
    void adminIsCreatedOnlyOnce() {
        assertThat(userService.createAdminIfMissing("root", "root-password")).isTrue();
        assertThat(userService.createAdminIfMissing("root", "other-password")).isFalse();

        User root = users.findByUsername("root").orElseThrow();
        assertThat(root.getRole()).isEqualTo(Role.ADMIN);
        assertThat(passwordEncoder.matches("root-password", root.getPasswordHash())).isTrue();
    }

    @Test
    void registerRejectsTakenName() {
        userService.register("anna", "secret-pass-1");

        assertThatThrownBy(() -> userService.register("anna", "secret-pass-2")).isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> userService.get(999)).isInstanceOf(NotFoundException.class);
    }
}

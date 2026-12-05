package mediacms.user;

import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminInitializerTest {

    private final UserService users = mock(UserService.class);

    @Test
    void createsAdminWhenConfigured() {
        when(users.createAdminIfMissing("admin", "admin-password")).thenReturn(true);

        new AdminInitializer(new AdminProperties("admin", "admin-password"), users)
                .run(new DefaultApplicationArguments());

        verify(users).createAdminIfMissing("admin", "admin-password");
    }

    @Test
    void doesNothingWithoutCredentials() {
        new AdminInitializer(new AdminProperties("admin", " "), users).run(new DefaultApplicationArguments());
        new AdminInitializer(new AdminProperties(null, null), users).run(new DefaultApplicationArguments());

        verify(users, never()).createAdminIfMissing(anyString(), anyString());
    }
}

package mediacms.content;

import mediacms.content.model.Video;
import mediacms.security.AuthUser;
import mediacms.user.Role;
import mediacms.user.User;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ContentPermissionsTest {

    private final ContentPermissions permissions = new ContentPermissions();
    private final Video video = new Video("Видео", user(10), "https://video.example.com/v.mp4", 60);

    @Test
    void ownerEditorCanModify() {
        assertThat(permissions.canModify(video, new AuthUser(10, "owner", Role.EDITOR))).isTrue();
    }

    @Test
    void otherEditorCannot() {
        AuthUser other = new AuthUser(11, "other", Role.EDITOR);

        assertThat(permissions.canModify(video, other)).isFalse();
        assertThatThrownBy(() -> permissions.checkCanModify(video, other))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("только свой");
    }

    @Test
    void readerCannotEvenOwnContent() {
        // бывший редактор, у которого забрали роль
        assertThat(permissions.canModify(video, new AuthUser(10, "owner", Role.READER))).isFalse();
    }

    @Test
    void adminCanModifyAnything() {
        assertThat(permissions.canModify(video, new AuthUser(99, "admin", Role.ADMIN))).isTrue();
    }

    private static User user(long id) {
        User user = new User("user" + id, "hash", Role.EDITOR);
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }
}

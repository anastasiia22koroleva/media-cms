package mediacms.content;

import mediacms.content.model.Content;
import mediacms.security.AuthUser;
import mediacms.user.Role;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

/** ADMIN меняет и удаляет любой контент, EDITOR - только созданный им самим. */
@Component
public class ContentPermissions {

    public boolean canModify(Content content, AuthUser actor) {
        if (actor.isAdmin()) {
            return true;
        }
        return actor.role() == Role.EDITOR && content.getCreatedBy().getId() == actor.id();
    }

    public void checkCanModify(Content content, AuthUser actor) {
        if (!canModify(content, actor)) {
            throw new AccessDeniedException("Менять и удалять можно только свой контент");
        }
    }
}

package mediacms.user;

/**
 * READER - только читает, EDITOR - создаёт контент и меняет свой, ADMIN - меняет любой контент и роли.
 */
public enum Role {
    READER,
    EDITOR,
    ADMIN
}

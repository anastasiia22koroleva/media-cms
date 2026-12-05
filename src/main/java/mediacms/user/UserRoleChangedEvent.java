package mediacms.user;

/** Администратор сменил роль: уже выданные пользователю токены должны перестать действовать. */
public record UserRoleChangedEvent(long userId) {
}

package mediacms.common;

public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }

    public static NotFoundException content(long id) {
        return new NotFoundException("Контент " + id + " не найден");
    }

    public static NotFoundException user(long id) {
        return new NotFoundException("Пользователь " + id + " не найден");
    }
}

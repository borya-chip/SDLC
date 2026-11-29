package by.bsuir.carkeeper.app.common;

/** Ошибка проверки поля формы; сообщение показывается рядом с полем (REQ-INT-002). */
public class ValidationException extends RuntimeException {

    private final String field;

    public ValidationException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String field() {
        return field;
    }
}

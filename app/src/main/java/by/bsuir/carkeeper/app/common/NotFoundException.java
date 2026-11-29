package by.bsuir.carkeeper.app.common;

/** Объект не найден или принадлежит другому пользователю – ответ 404 (REQ-FUNC-002, REQ-SEC-003). */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String what) {
        super("Не найдено: " + what);
    }
}

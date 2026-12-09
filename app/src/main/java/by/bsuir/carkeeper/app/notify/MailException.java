package by.bsuir.carkeeper.app.notify;

/** Ошибка SMTP или таймаут отправки письма. */
public class MailException extends RuntimeException {

    public MailException(String message) {
        super(message);
    }
}

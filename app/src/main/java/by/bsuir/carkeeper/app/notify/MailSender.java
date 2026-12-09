package by.bsuir.carkeeper.app.notify;

/**
 * Порт отправки письма (интерфейс IF-2). В приложении реализуется адаптером SMTP
 * (STARTTLS, порт 587, таймаут 10 с – REQ-INT-004), в тестах – заглушкой.
 */
public interface MailSender {

    /** @throws MailException если SMTP-сервер не принял письмо или истёк таймаут */
    void send(String to, String subject, String body);
}

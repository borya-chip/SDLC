package by.bsuir.carkeeper.app.notify;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Задание на письмо из outbox (ADR-0003, диаграмма SM-02): одно письмо владельцу со списком переходов.
 * После первой неудачной попытки выполняются три повтора через 1, 5 и 25 минут (REQ-REL-002).
 *
 * @param attempts число неудачных попыток
 */
public record MailJob(long id, long userId, String body, MailState state, int attempts,
                      Instant nextAttemptAt) {

    static final List<Duration> RETRY_DELAYS = List.of(Duration.ofMinutes(1), Duration.ofMinutes(5), Duration.ofMinutes(25));

    public static MailJob pending(long userId, String body, Instant now) {
        return new MailJob(0, userId, body, MailState.PENDING, 0, now);
    }

    public MailJob withId(long newId) {
        return new MailJob(newId, userId, body, state, attempts, nextAttemptAt);
    }

    public boolean isDue(Instant now) {
        return state == MailState.PENDING && !nextAttemptAt.isAfter(now);
    }

    /** SMTP принял письмо – «Отправлено». */
    public MailJob sent() {
        return new MailJob(id, userId, body, MailState.SENT, attempts, nextAttemptAt);
    }

    /** Ошибка SMTP: [повторов < 3] – следующая попытка через 1, 5 или 25 мин, иначе «Ошибка». */
    public MailJob failedAttempt(Instant now) {
        int n = attempts + 1;
        if (n > RETRY_DELAYS.size()) {
            return new MailJob(id, userId, body, MailState.FAILED, n, nextAttemptAt);
        }
        return new MailJob(id, userId, body, MailState.PENDING, n, now.plus(RETRY_DELAYS.get(n - 1)));
    }
}

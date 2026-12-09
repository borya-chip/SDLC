package by.bsuir.carkeeper.app.notify;

import by.bsuir.carkeeper.app.access.UserAccount;
import by.bsuir.carkeeper.app.access.UserRepository;
import by.bsuir.carkeeper.app.common.NotFoundException;
import by.bsuir.carkeeper.app.common.Tx;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.time.Clock;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicLong;

/**
 * UC-14 «Отправить письмо-напоминание» (REQ-FUNC-011, REQ-REL-002), диаграммы SD-02 и SM-02.
 * Запускается раз в минуту; в журнал не пишется e-mail получателя (REQ-OBS-001).
 */
public class MailDispatcher {

    static final String SUBJECT = "CarKeeper: напоминание о техническом обслуживании";
    private static final Logger LOG = System.getLogger(MailDispatcher.class.getName());

    private final MailJobRepository jobs;
    private final UserRepository users;
    private final MailSender sender;
    private final Tx tx;
    private final Clock clock;
    private final AtomicLong sent = new AtomicLong();
    private final AtomicLong failed = new AtomicLong();

    public MailDispatcher(MailJobRepository jobs, UserRepository users, MailSender sender, Tx tx, Clock clock) {
        this.jobs = jobs;
        this.users = users;
        this.sender = sender;
        this.tx = tx;
        this.clock = clock;
    }

    /** @return число писем, принятых SMTP-сервером за этот запуск */
    public int dispatch() {
        Instant now = clock.instant();
        return tx.inTransaction(() -> {
            int accepted = 0;
            for (MailJob job : jobs.findDueMailJobs(now)) {
                String to = users.findUser(job.userId()).map(UserAccount::email)
                        .orElseThrow(() -> new NotFoundException("пользователь " + job.userId()));
                try {
                    sender.send(to, SUBJECT, job.body());
                    jobs.saveMailJob(job.sent());
                    sent.incrementAndGet();
                    accepted++;
                } catch (MailException e) {
                    MailJob next = jobs.saveMailJob(job.failedAttempt(now));
                    if (next.state() == MailState.FAILED) {
                        failed.incrementAndGet();
                        LOG.log(Level.WARNING, "Письмо не доставлено: задание {0}, попыток {1}", next.id(), next.attempts());
                    }
                }
            }
            return accepted;
        });
    }

    /** Метрика отправленных писем (REQ-OBS-002). */
    public long sentTotal() {
        return sent.get();
    }

    /** Метрика неудачных писем (REQ-OBS-002). */
    public long failedTotal() {
        return failed.get();
    }
}

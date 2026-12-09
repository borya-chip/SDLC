package by.bsuir.carkeeper.app.notify;

import java.time.Instant;
import java.util.List;

public interface MailJobRepository {

    MailJob saveMailJob(MailJob job);

    /**
     * Ожидающие задания, срок попытки которых наступил; в PostgreSQL строки выбираются
     * {@code FOR UPDATE SKIP LOCKED}, чтобы два запуска отправки не взяли одно задание (009-concurrency).
     */
    List<MailJob> findDueMailJobs(Instant now);

    List<MailJob> findMailJobs(long userId);
}

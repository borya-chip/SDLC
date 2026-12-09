package by.bsuir.carkeeper.app.notify;

import by.bsuir.carkeeper.app.access.UserAccount;
import by.bsuir.carkeeper.app.access.UserRepository;
import by.bsuir.carkeeper.app.common.Tx;
import by.bsuir.carkeeper.app.garage.Car;
import by.bsuir.carkeeper.app.garage.CarRepository;
import by.bsuir.carkeeper.app.plan.PlanItemRepository;
import by.bsuir.carkeeper.app.plan.PlanStatusService;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * UC-13 «Проверить сроки ежедневно» (REQ-FUNC-011, 012, REQ-PERF-004, REQ-REL-001), диаграммы AD-02 и SD-02.
 * Вызывается планировщиком в 08:00; повторный запуск в тот же день новых событий и писем не создаёт.
 */
public class ReminderScheduler {

    static final int BATCH_SIZE = 500;

    /** Итог проверки; длительность – метрика REQ-OBS-002. */
    public record CheckReport(int cars, int events, int mailJobs, Duration duration) {
    }

    private final CarRepository cars;
    private final UserRepository users;
    private final PlanStatusService statuses;
    private final PlanItemRepository items;
    private final NotificationRepository notifications;
    private final MailJobRepository mailJobs;
    private final Tx tx;
    private final Clock clock;
    private final int batchSize;

    public ReminderScheduler(CarRepository cars, UserRepository users, PlanStatusService statuses,
                             PlanItemRepository items, NotificationRepository notifications,
                             MailJobRepository mailJobs, Tx tx, Clock clock, int batchSize) {
        this.cars = cars;
        this.users = users;
        this.statuses = statuses;
        this.items = items;
        this.notifications = notifications;
        this.mailJobs = mailJobs;
        this.tx = tx;
        this.clock = clock;
        this.batchSize = batchSize;
    }

    public ReminderScheduler(CarRepository cars, UserRepository users, PlanStatusService statuses,
                             PlanItemRepository items, NotificationRepository notifications,
                             MailJobRepository mailJobs, Tx tx, Clock clock) {
        this(cars, users, statuses, items, notifications, mailJobs, tx, clock, BATCH_SIZE);
    }

    public CheckReport dailyCheck(LocalDate today) {
        Instant started = clock.instant();
        Map<Long, List<Notification>> byOwner = new LinkedHashMap<>();
        int checked = 0;
        long after = 0;
        List<Car> batch;
        while (!(batch = cars.findActiveCars(after, batchSize)).isEmpty()) {
            CheckBatch b = new CheckBatch(batch, statuses, items, notifications);
            List<Notification> events = tx.inTransaction(() -> b.run(today, started));
            events.forEach(e -> byOwner.computeIfAbsent(e.userId(), k -> new ArrayList<>()).add(e));
            checked += batch.size();
            after = batch.get(batch.size() - 1).id();
        }
        int jobs = 0;
        for (Map.Entry<Long, List<Notification>> e : byOwner.entrySet()) {
            boolean mailEnabled = users.findUser(e.getKey()).map(UserAccount::mailEnabled).orElse(false);
            if (mailEnabled) {
                mailJobs.saveMailJob(MailJob.pending(e.getKey(), body(e.getValue()), started));
                jobs++;
            }
        }
        int events = byOwner.values().stream().mapToInt(List::size).sum();
        return new CheckReport(checked, events, jobs, Duration.between(started, clock.instant()));
    }

    /** Одно письмо владельцу со списком всех его переходов с прошлой проверки (REQ-FUNC-011). */
    static String body(List<Notification> events) {
        return events.stream().map(n -> "– " + n.message())
                .collect(Collectors.joining("\n", "Позиции плана ТО, требующие внимания:\n", ""));
    }
}

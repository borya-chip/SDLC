package by.bsuir.carkeeper.app;

import by.bsuir.carkeeper.app.access.UserAccount;
import by.bsuir.carkeeper.app.common.NotFoundException;
import by.bsuir.carkeeper.app.garage.Car;
import by.bsuir.carkeeper.app.journal.RecordForm;
import by.bsuir.carkeeper.app.notify.MailDispatcher;
import by.bsuir.carkeeper.app.notify.MailException;
import by.bsuir.carkeeper.app.notify.MailJob;
import by.bsuir.carkeeper.app.notify.MailSender;
import by.bsuir.carkeeper.app.notify.MailState;
import by.bsuir.carkeeper.app.notify.Notification;
import by.bsuir.carkeeper.app.notify.ReminderScheduler;
import by.bsuir.carkeeper.app.notify.ReminderScheduler.CheckReport;
import by.bsuir.carkeeper.app.plan.PlanItem;
import by.bsuir.carkeeper.core.MaintenanceStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * UC-13, UC-14, UC-15: REQ-FUNC-011, 012, REQ-REL-001, 002 (ADR-0003, ADR-0005), диаграммы AD-02, SD-02, SM-02.
 * Автомобиль добавлен 01.08.2026 с пробегом 50 000 км; 01.11.2026 одометр показывает 59 100 км,
 * v ≈ 99 км/сут, поэтому замене масла и масляного фильтра (интервал 10 000 км) осталось 900 км – «Скоро».
 */
class ReminderTest {

    /** Заглушка SMTP: принимает письма или отвечает ошибкой, пока {@code failures > 0}. */
    static final class FakeSender implements MailSender {
        final List<String> accepted = new ArrayList<>();
        int calls;
        int failures;

        @Override
        public void send(String to, String subject, String body) {
            calls++;
            if (failures > 0) {
                failures--;
                throw new MailException("421 Service not available");
            }
            accepted.add(to + "|" + body);
        }
    }

    private final Fixture f = new Fixture();
    private final FakeSender smtp = new FakeSender();
    private final MailDispatcher dispatcher = new MailDispatcher(f.store, f.store, smtp, f.store, f.clock);
    private final UserAccount owner = f.owner("owner@mail.by");
    private Car car;
    private PlanItem oil;

    @BeforeEach
    void oilChangeIsNear() {
        f.setToday(LocalDate.of(2026, 8, 1));
        car = f.petrolCar(owner, 50_000);
        f.setToday(Fixture.TODAY);
        f.mileage.add(owner.id(), car.id(), Fixture.TODAY, 59_100);
        oil = f.store.findPlanItems(car.id()).get(0);
    }

    private PlanItem item(PlanItem i) {
        return f.store.findPlanItem(i.id()).orElseThrow();
    }

    @Test
    void transitionsToSoonBecomeNotificationsAndOneMail() {
        CheckReport r = f.reminders.dailyCheck(Fixture.TODAY);
        assertEquals(1, r.cars());
        assertEquals(2, r.events());
        assertEquals(1, r.mailJobs());
        List<Notification> list = f.notifications.list(owner.id());
        assertEquals(2, list.size());
        assertTrue(list.stream().allMatch(n -> n.status() == MaintenanceStatus.SOON));
        assertEquals("Volkswagen Polo: «Замена моторного масла» – Скоро, срок 11.11.2026",
                list.stream().filter(n -> n.planItemId() == oil.id()).findFirst().orElseThrow().message());
        assertEquals(MaintenanceStatus.SOON, item(oil).lastStatus());
        MailJob job = f.store.findMailJobs(owner.id()).get(0);
        assertEquals(MailState.PENDING, job.state());
        assertEquals(3, job.body().lines().count());
    }

    @Test
    void secondCheckSameDayCreatesNothing() {
        f.reminders.dailyCheck(Fixture.TODAY);
        CheckReport again = f.reminders.dailyCheck(Fixture.TODAY);
        assertEquals(0, again.events());
        assertEquals(0, again.mailJobs());
        assertEquals(1, f.store.findMailJobs(owner.id()).size());
    }

    @Test
    void restartWithLostLastStatusDoesNotDuplicateEvent() {
        f.reminders.dailyCheck(Fixture.TODAY);
        f.store.savePlanItem(item(oil).withLastStatus(MaintenanceStatus.OK));
        CheckReport afterRestart = f.reminders.dailyCheck(Fixture.TODAY);
        assertEquals(0, afterRestart.events());
        assertEquals(2, f.notifications.list(owner.id()).size());
        assertEquals(MaintenanceStatus.SOON, item(oil).lastStatus());
    }

    @Test
    void soonThenOverdueGivesSecondEvent() {
        f.reminders.dailyCheck(Fixture.TODAY);
        f.setToday(LocalDate.of(2026, 11, 10));
        f.mileage.add(owner.id(), car.id(), LocalDate.of(2026, 11, 10), 60_100);
        CheckReport r = f.reminders.dailyCheck(LocalDate.of(2026, 11, 10));
        assertEquals(2, r.events());
        assertEquals(MaintenanceStatus.OVERDUE, item(oil).lastStatus());
        assertEquals(4, f.notifications.list(owner.id()).size());
    }

    @Test
    void closingItemStartsNewCycleAndAllowsNextReminder() {
        f.reminders.dailyCheck(Fixture.TODAY);
        f.journal.save(owner.id(), new RecordForm(car.id(), Fixture.TODAY, 59_100, null, List.of("Замена масла"),
                List.of(), BigDecimal.ZERO, null, Set.of(oil.id())));
        PlanItem closed = item(oil);
        assertEquals(2, closed.cycleNo());
        assertEquals(MaintenanceStatus.OK, closed.lastStatus());
        assertEquals(1, f.reminders.dailyCheck(Fixture.TODAY).cars());
        Notification nextCycle = new Notification(0, owner.id(), oil.id(), 2, MaintenanceStatus.SOON, "x", null, false);
        assertTrue(f.store.insertNotification(nextCycle).isPresent());
        assertFalse(f.store.insertNotification(nextCycle).isPresent());
    }

    @Test
    void mailDisabledGivesOnlyNotifications() {
        f.notifications.setMailEnabled(owner.id(), false);
        CheckReport r = f.reminders.dailyCheck(Fixture.TODAY);
        assertEquals(2, r.events());
        assertEquals(0, r.mailJobs());
        assertThrows(NotFoundException.class, () -> f.notifications.setMailEnabled(999_999, true));
    }

    @Test
    void archivedCarIsSkipped() {
        f.cars.archive(owner.id(), car.id());
        assertEquals(0, f.reminders.dailyCheck(Fixture.TODAY).cars());
    }

    @Test
    void carsAreCheckedInBatchesAndMailIsPerOwner() {
        UserAccount second = f.owner("second@mail.by");
        f.setToday(LocalDate.of(2026, 8, 1));
        Car other = f.petrolCar(second, 50_000);
        f.setToday(Fixture.TODAY);
        f.mileage.add(second.id(), other.id(), Fixture.TODAY, 59_100);
        ReminderScheduler byOne = new ReminderScheduler(f.store, f.store, f.statuses, f.store, f.store, f.store,
                f.store, f.clock, 1);
        CheckReport r = byOne.dailyCheck(Fixture.TODAY);
        assertEquals(2, r.cars());
        assertEquals(4, r.events());
        assertEquals(2, r.mailJobs());
    }

    @Test
    void unreadCounterAndMarkRead() {
        f.reminders.dailyCheck(Fixture.TODAY);
        assertEquals(2, f.notifications.unreadCount(owner.id()));
        long id = f.notifications.list(owner.id()).get(0).id();
        assertTrue(f.notifications.markRead(owner.id(), id).read());
        f.notifications.markRead(owner.id(), id);
        assertEquals(1, f.notifications.unreadCount(owner.id()));
        UserAccount stranger = f.owner("stranger@mail.by");
        assertThrows(NotFoundException.class, () -> f.notifications.markRead(stranger.id(), id));
        assertTrue(f.notifications.list(stranger.id()).isEmpty());
    }

    @Test
    void dispatchSendsPendingJobOnce() {
        f.reminders.dailyCheck(Fixture.TODAY);
        assertEquals(1, dispatcher.dispatch());
        assertEquals(0, dispatcher.dispatch());
        assertEquals(1, smtp.accepted.size());
        assertTrue(smtp.accepted.get(0).startsWith("owner@mail.by|Позиции плана ТО"));
        assertEquals(MailState.SENT, f.store.findMailJobs(owner.id()).get(0).state());
        assertEquals(1, dispatcher.sentTotal());
    }

    @Test
    void smtpErrorIsRetriedAfter1And5And25MinutesThenFailed() {
        f.reminders.dailyCheck(Fixture.TODAY);
        smtp.failures = 10;
        assertEquals(0, dispatcher.dispatch());
        assertEquals(1, f.store.findMailJobs(owner.id()).get(0).attempts());
        assertEquals(0, dispatcher.dispatch());
        assertEquals(1, smtp.calls);
        for (int minutes : new int[] {1, 5, 25}) {
            f.clock.advanceMinutes(minutes - 1);
            dispatcher.dispatch();
            f.clock.advanceMinutes(1);
            dispatcher.dispatch();
        }
        MailJob job = f.store.findMailJobs(owner.id()).get(0);
        assertEquals(MailState.FAILED, job.state());
        assertEquals(4, job.attempts());
        assertEquals(4, smtp.calls);
        assertEquals(1, dispatcher.failedTotal());
        assertEquals(2, f.notifications.unreadCount(owner.id()));
    }

    @Test
    void retrySucceedsAfterOneError() {
        f.reminders.dailyCheck(Fixture.TODAY);
        smtp.failures = 1;
        dispatcher.dispatch();
        f.clock.advanceMinutes(1);
        assertEquals(1, dispatcher.dispatch());
        assertEquals(MailState.SENT, f.store.findMailJobs(owner.id()).get(0).state());
        assertEquals(0, dispatcher.failedTotal());
    }
}

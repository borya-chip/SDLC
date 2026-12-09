package by.bsuir.carkeeper.app;

import by.bsuir.carkeeper.app.access.PasswordHasher;
import by.bsuir.carkeeper.app.access.RegistrationService;
import by.bsuir.carkeeper.app.access.UserAccount;
import by.bsuir.carkeeper.app.garage.Car;
import by.bsuir.carkeeper.app.garage.CarForm;
import by.bsuir.carkeeper.app.garage.CarService;
import by.bsuir.carkeeper.app.garage.EngineType;
import by.bsuir.carkeeper.app.garage.MileageService;
import by.bsuir.carkeeper.app.journal.ServiceRecordService;
import by.bsuir.carkeeper.app.notify.NotificationService;
import by.bsuir.carkeeper.app.notify.ReminderScheduler;
import by.bsuir.carkeeper.app.plan.DefaultRegulation;
import by.bsuir.carkeeper.app.plan.PlanService;
import by.bsuir.carkeeper.app.plan.PlanStatusService;
import by.bsuir.carkeeper.app.plan.RegulationService;
import by.bsuir.carkeeper.app.store.MemoryStore;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;

/** Сборка сервисов на хранилище в памяти; «сегодня» – 01.11.2026, как в приложении Б SRS. */
final class Fixture {

    static final LocalDate TODAY = LocalDate.of(2026, 11, 1);
    static final ZoneId ZONE = ZoneOffset.UTC;

    final MutableClock clock = new MutableClock(TODAY.atStartOfDay(ZONE).toInstant(), ZONE);
    final MemoryStore store = new MemoryStore();
    final PasswordHasher hasher = new PasswordHasher();
    final RegistrationService registration = new RegistrationService(store, hasher);
    final PlanService plans = new PlanService(store, store, store, clock);
    final CarService cars = new CarService(store, store, plans, store, clock);
    final MileageService mileage = new MileageService(cars, store, store, clock);
    final PlanStatusService statuses = new PlanStatusService(cars, store, store, store);
    final ServiceRecordService journal = new ServiceRecordService(cars, mileage, store, store, statuses, store, clock);
    final RegulationService regulations = new RegulationService(store);
    final NotificationService notifications = new NotificationService(store, store);
    final ReminderScheduler reminders = new ReminderScheduler(store, store, statuses, store, store, store, store, clock);

    Fixture() {
        store.saveRegulation(EngineType.PETROL, DefaultRegulation.petrol());
    }

    UserAccount owner(String email) {
        return registration.register(email, "secret123", true);
    }

    Car petrolCar(UserAccount owner, int mileage) {
        return cars.add(owner.id(), new CarForm("Volkswagen", "Polo", 2018, EngineType.PETROL,
                "WVWZZZ6RZJY123456", "1234 AB-7", mileage, null));
    }

    void setToday(LocalDate date) {
        clock.set(date.atStartOfDay(ZONE).toInstant());
    }

    static final class MutableClock extends Clock {
        private Instant now;
        private final ZoneId zone;

        MutableClock(Instant now, ZoneId zone) {
            this.now = now;
            this.zone = zone;
        }

        void set(Instant instant) {
            now = instant;
        }

        void advanceMinutes(long minutes) {
            now = now.plusSeconds(minutes * 60);
        }

        @Override
        public ZoneId getZone() {
            return zone;
        }

        @Override
        public Clock withZone(ZoneId z) {
            return new MutableClock(now, z);
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}

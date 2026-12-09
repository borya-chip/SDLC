package by.bsuir.carkeeper.app.store;

import by.bsuir.carkeeper.app.access.UserAccount;
import by.bsuir.carkeeper.app.access.UserRepository;
import by.bsuir.carkeeper.app.common.Tx;
import by.bsuir.carkeeper.app.garage.Car;
import by.bsuir.carkeeper.app.garage.CarRepository;
import by.bsuir.carkeeper.app.garage.EngineType;
import by.bsuir.carkeeper.app.garage.MileageReading;
import by.bsuir.carkeeper.app.garage.MileageRepository;
import by.bsuir.carkeeper.app.journal.ServiceRecord;
import by.bsuir.carkeeper.app.journal.ServiceRecordRepository;
import by.bsuir.carkeeper.app.notify.MailJob;
import by.bsuir.carkeeper.app.notify.MailJobRepository;
import by.bsuir.carkeeper.app.notify.Notification;
import by.bsuir.carkeeper.app.notify.NotificationRepository;
import by.bsuir.carkeeper.app.plan.PlanItem;
import by.bsuir.carkeeper.app.plan.PlanItemRepository;
import by.bsuir.carkeeper.app.plan.RegulationItem;
import by.bsuir.carkeeper.app.plan.RegulationRepository;

import java.time.Instant;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Supplier;

/**
 * Хранилище в памяти с транзакциями «всё или ничего» – для тестов сервисов и демонстрации
 * итераций I и II. Реализует те же интерфейсы репозиториев, что и будущие репозитории PostgreSQL
 * (схема – db/migration/V1__init.sql). Записи неизменяемы, поэтому снимок – копия карт.
 */
public class MemoryStore implements Tx, UserRepository, CarRepository, MileageRepository,
        RegulationRepository, PlanItemRepository, ServiceRecordRepository, NotificationRepository, MailJobRepository {

    private static final class State {
        long seq;
        TreeMap<Long, UserAccount> users = new TreeMap<>();
        TreeMap<Long, Car> cars = new TreeMap<>();
        TreeMap<Long, MileageReading> readings = new TreeMap<>();
        EnumMap<EngineType, List<RegulationItem>> regulations = new EnumMap<>(EngineType.class);
        TreeMap<Long, PlanItem> planItems = new TreeMap<>();
        TreeMap<Long, ServiceRecord> records = new TreeMap<>();
        TreeMap<Long, Notification> notifications = new TreeMap<>();
        TreeMap<Long, MailJob> mailJobs = new TreeMap<>();

        State copy() {
            State s = new State();
            s.seq = seq;
            s.users = new TreeMap<>(users);
            s.cars = new TreeMap<>(cars);
            s.readings = new TreeMap<>(readings);
            s.regulations = new EnumMap<>(regulations);
            s.planItems = new TreeMap<>(planItems);
            s.records = new TreeMap<>(records);
            s.notifications = new TreeMap<>(notifications);
            s.mailJobs = new TreeMap<>(mailJobs);
            return s;
        }
    }

    private State state = new State();
    private int depth;

    @Override
    public synchronized <T> T inTransaction(Supplier<T> work) {
        if (depth > 0) {
            return work.get();
        }
        State snapshot = state.copy();
        depth++;
        try {
            return work.get();
        } catch (RuntimeException e) {
            state = snapshot;
            throw e;
        } finally {
            depth--;
        }
    }

    private long nextId() {
        return ++state.seq;
    }

    @Override
    public synchronized UserAccount saveUser(UserAccount user) {
        UserAccount u = user.id() == 0 ? user.withId(nextId()) : user;
        state.users.put(u.id(), u);
        return u;
    }

    @Override
    public synchronized Optional<UserAccount> findUser(long id) {
        return Optional.ofNullable(state.users.get(id));
    }

    @Override
    public synchronized Optional<UserAccount> findUserByEmail(String email) {
        return state.users.values().stream().filter(u -> u.email().equals(email)).findFirst();
    }

    @Override
    public synchronized Car saveCar(Car car) {
        Car c = car.id() == 0 ? car.withId(nextId()) : car;
        state.cars.put(c.id(), c);
        return c;
    }

    @Override
    public synchronized Optional<Car> findCar(long id) {
        return Optional.ofNullable(state.cars.get(id));
    }

    @Override
    public synchronized List<Car> findCarsByOwner(long ownerId) {
        return state.cars.values().stream().filter(c -> c.ownerId() == ownerId).toList();
    }

    @Override
    public synchronized List<Car> findActiveCars(long afterId, int limit) {
        return state.cars.tailMap(afterId, false).values().stream().filter(c -> !c.archived()).limit(limit).toList();
    }

    @Override
    public synchronized MileageReading saveReading(MileageReading reading) {
        MileageReading r = reading.id() == 0 ? reading.withId(nextId()) : reading;
        state.readings.put(r.id(), r);
        return r;
    }

    @Override
    public synchronized List<MileageReading> findReadings(long carId) {
        return state.readings.values().stream().filter(r -> r.carId() == carId)
                .sorted(Comparator.comparing(MileageReading::date)).toList();
    }

    @Override
    public synchronized void saveRegulation(EngineType engine, List<RegulationItem> items) {
        state.regulations.put(engine, List.copyOf(items));
    }

    @Override
    public synchronized List<RegulationItem> findRegulation(EngineType engine) {
        return state.regulations.getOrDefault(engine, List.of());
    }

    @Override
    public synchronized PlanItem savePlanItem(PlanItem item) {
        PlanItem i = item.id() == 0 ? item.withId(nextId()) : item;
        state.planItems.put(i.id(), i);
        return i;
    }

    @Override
    public synchronized Optional<PlanItem> findPlanItem(long id) {
        return Optional.ofNullable(state.planItems.get(id));
    }

    @Override
    public synchronized List<PlanItem> findPlanItems(long carId) {
        return state.planItems.values().stream().filter(i -> i.carId() == carId).toList();
    }

    @Override
    public synchronized ServiceRecord saveRecord(ServiceRecord record) {
        ServiceRecord r = record.id() == 0 ? record.withId(nextId()) : record;
        state.records.put(r.id(), r);
        return r;
    }

    @Override
    public synchronized Optional<ServiceRecord> findRecord(long id) {
        return Optional.ofNullable(state.records.get(id));
    }

    @Override
    public synchronized List<ServiceRecord> findRecords(long carId) {
        return state.records.values().stream().filter(r -> r.carId() == carId)
                .sorted(Comparator.comparing(ServiceRecord::date).reversed()).toList();
    }

    @Override
    public synchronized Optional<Notification> insertNotification(Notification notification) {
        if (state.notifications.values().stream().anyMatch(n -> n.sameEvent(notification))) {
            return Optional.empty();
        }
        return Optional.of(saveNotification(notification));
    }

    @Override
    public synchronized Notification saveNotification(Notification notification) {
        Notification n = notification.id() == 0 ? notification.withId(nextId()) : notification;
        state.notifications.put(n.id(), n);
        return n;
    }

    @Override
    public synchronized Optional<Notification> findNotification(long id) {
        return Optional.ofNullable(state.notifications.get(id));
    }

    @Override
    public synchronized List<Notification> findNotifications(long userId) {
        return state.notifications.descendingMap().values().stream().filter(n -> n.userId() == userId).toList();
    }

    @Override
    public synchronized MailJob saveMailJob(MailJob job) {
        MailJob j = job.id() == 0 ? job.withId(nextId()) : job;
        state.mailJobs.put(j.id(), j);
        return j;
    }

    @Override
    public synchronized List<MailJob> findDueMailJobs(Instant now) {
        return state.mailJobs.values().stream().filter(j -> j.isDue(now)).toList();
    }

    @Override
    public synchronized List<MailJob> findMailJobs(long userId) {
        return state.mailJobs.values().stream().filter(j -> j.userId() == userId).toList();
    }
}

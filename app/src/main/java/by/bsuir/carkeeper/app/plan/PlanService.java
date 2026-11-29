package by.bsuir.carkeeper.app.plan;

import by.bsuir.carkeeper.app.common.NotFoundException;
import by.bsuir.carkeeper.app.common.ValidationException;
import by.bsuir.carkeeper.app.garage.Car;
import by.bsuir.carkeeper.app.garage.CarRepository;
import by.bsuir.carkeeper.core.Interval;
import by.bsuir.carkeeper.core.Reading;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/** UC-04 «Создать план ТО по регламенту» и UC-07 «Настроить план ТО» (REQ-FUNC-006). */
public class PlanService {

    private final RegulationRepository regulations;
    private final PlanItemRepository items;
    private final CarRepository cars;
    private final Clock clock;

    public PlanService(RegulationRepository regulations, PlanItemRepository items, CarRepository cars, Clock clock) {
        this.regulations = regulations;
        this.items = items;
        this.cars = cars;
        this.clock = clock;
    }

    /** Копия регламента: последующие изменения регламента план не меняют (REQ-FUNC-005). */
    public List<PlanItem> createFromRegulation(Car car) {
        return regulations.findRegulation(car.engine()).stream()
                .map(r -> items.savePlanItem(new PlanItem(0, car.id(), r.work(), r.category(), r.interval(), null, false)))
                .toList();
    }

    public PlanItem changeInterval(long ownerId, long itemId, Integer km, Integer months) {
        PlanItem item = requireOwned(ownerId, itemId);
        return items.savePlanItem(item.withInterval(interval(km, months)));
    }

    public PlanItem setDisabled(long ownerId, long itemId, boolean disabled) {
        return items.savePlanItem(requireOwned(ownerId, itemId).withDisabled(disabled));
    }

    public PlanItem addCustom(long ownerId, long carId, String work, Category category, Integer km, Integer months) {
        ownedCar(ownerId, carId);
        if (work == null || work.isBlank()) {
            throw new ValidationException("work", "Укажите название работы");
        }
        return items.savePlanItem(new PlanItem(0, carId, work.trim(), category, interval(km, months), null, false));
    }

    /** Данные последнего выполнения для автомобиля, добавленного не новым. */
    public PlanItem setLastService(long ownerId, long itemId, LocalDate date, int mileage) {
        PlanItem item = requireOwned(ownerId, itemId);
        if (date.isAfter(LocalDate.now(clock))) {
            throw new ValidationException("date", "Дата выполнения не может быть в будущем");
        }
        return items.savePlanItem(item.withLastService(Reading.of(date, mileage)));
    }

    /** Позиция своего автомобиля, иначе 404 (REQ-SEC-003). */
    public PlanItem requireOwned(long ownerId, long itemId) {
        PlanItem item = items.findPlanItem(itemId).orElseThrow(() -> new NotFoundException("позиция плана " + itemId));
        ownedCar(ownerId, item.carId());
        return item;
    }

    private void ownedCar(long ownerId, long carId) {
        cars.findCar(carId).filter(c -> c.ownerId() == ownerId)
                .orElseThrow(() -> new NotFoundException("автомобиль " + carId));
    }

    private static Interval interval(Integer km, Integer months) {
        try {
            return Interval.of(km, months);
        } catch (IllegalArgumentException e) {
            throw new ValidationException("interval", e.getMessage());
        }
    }
}

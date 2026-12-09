package by.bsuir.carkeeper.app.journal;

import by.bsuir.carkeeper.app.common.NotFoundException;
import by.bsuir.carkeeper.app.common.Tx;
import by.bsuir.carkeeper.app.common.ValidationException;
import by.bsuir.carkeeper.app.garage.Car;
import by.bsuir.carkeeper.app.garage.CarService;
import by.bsuir.carkeeper.app.garage.MileageService;
import by.bsuir.carkeeper.app.plan.PlanItem;
import by.bsuir.carkeeper.app.plan.PlanItemRepository;
import by.bsuir.carkeeper.app.plan.PlanItemView;
import by.bsuir.carkeeper.app.plan.PlanStatusService;
import by.bsuir.carkeeper.core.Reading;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/**
 * UC-09 «Внести запись обслуживания» с расширением UC-10 «Закрыть позиции плана»
 * (REQ-FUNC-009, 010). Сценарий 1 представления 006-interaction, диаграммы AD-01 и SD-01:
 * запись, показание пробега и закрытие позиций – в одной транзакции (ADR-0002).
 */
public class ServiceRecordService {

    static final String SELF_SERVICE = "своими силами";

    public record SaveResult(ServiceRecord record, List<PlanItemView> plan) {
    }

    private final CarService cars;
    private final MileageService mileage;
    private final ServiceRecordRepository records;
    private final PlanItemRepository items;
    private final PlanStatusService statuses;
    private final Tx tx;
    private final Clock clock;

    public ServiceRecordService(CarService cars, MileageService mileage, ServiceRecordRepository records,
                                PlanItemRepository items, PlanStatusService statuses, Tx tx, Clock clock) {
        this.cars = cars;
        this.mileage = mileage;
        this.records = records;
        this.items = items;
        this.statuses = statuses;
        this.tx = tx;
        this.clock = clock;
    }

    public SaveResult save(long ownerId, RecordForm form) {
        LocalDate today = LocalDate.now(clock);
        validate(form, today);
        ServiceRecord saved = tx.inTransaction(() -> {
            Car car = cars.requireOwned(ownerId, form.carId());
            ServiceRecord record = records.saveRecord(new ServiceRecord(0, car.id(), form.date(), form.mileage(),
                    place(form.place()), List.copyOf(form.works()), List.copyOf(form.parts()), form.laborCost(),
                    form.comment(), total(form.laborCost(), form.parts())));
            mileage.record(car.id(), form.date(), form.mileage());
            Reading done = Reading.of(form.date(), form.mileage());
            for (long itemId : closed(form.closedItems())) {
                PlanItem item = items.findPlanItem(itemId)
                        .filter(i -> i.carId() == car.id())
                        .orElseThrow(() -> new NotFoundException("позиция плана " + itemId));
                items.savePlanItem(item.withLastService(done));
            }
            return record;
        });
        return new SaveResult(saved, statuses.statuses(ownerId, form.carId(), today));
    }

    public List<ServiceRecord> journal(long ownerId, long carId) {
        cars.requireOwned(ownerId, carId);
        return records.findRecords(carId);
    }

    static BigDecimal total(BigDecimal laborCost, List<RecordPart> parts) {
        return parts.stream().map(RecordPart::cost).reduce(laborCost, BigDecimal::add);
    }

    static void validate(RecordForm f, LocalDate today) {
        if (f.date() == null) {
            throw new ValidationException("date", "Укажите дату");
        }
        if (f.date().isAfter(today)) {
            throw new ValidationException("date", "Дата записи не может быть в будущем");
        }
        if (f.mileage() < 0) {
            throw new ValidationException("mileage", "Пробег не может быть отрицательным");
        }
        if (f.works() == null || f.works().isEmpty()) {
            throw new ValidationException("works", "Укажите хотя бы одну работу");
        }
        if (f.laborCost() == null || f.laborCost().signum() < 0) {
            throw new ValidationException("laborCost", "Стоимость работ не может быть отрицательной");
        }
        for (RecordPart p : f.parts()) {
            if (p.name() == null || p.name().isBlank()) {
                throw new ValidationException("parts", "Укажите наименование расходника");
            }
            if (p.quantity().signum() <= 0 || p.price().signum() < 0) {
                throw new ValidationException("parts", "Количество – больше 0, цена – не меньше 0");
            }
        }
    }

    private static String place(String place) {
        return place == null || place.isBlank() ? SELF_SERVICE : place.trim();
    }

    private static Set<Long> closed(Set<Long> ids) {
        return ids == null ? Set.of() : ids;
    }
}

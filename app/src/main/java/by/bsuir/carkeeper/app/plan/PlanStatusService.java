package by.bsuir.carkeeper.app.plan;

import by.bsuir.carkeeper.app.access.UserAccount;
import by.bsuir.carkeeper.app.access.UserRepository;
import by.bsuir.carkeeper.app.common.NotFoundException;
import by.bsuir.carkeeper.app.garage.Car;
import by.bsuir.carkeeper.app.garage.CarService;
import by.bsuir.carkeeper.app.garage.MileageReading;
import by.bsuir.carkeeper.app.garage.MileageRepository;
import by.bsuir.carkeeper.core.DailyMileage;
import by.bsuir.carkeeper.core.DueDateCalculator;
import by.bsuir.carkeeper.core.Reading;
import by.bsuir.carkeeper.core.Thresholds;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/**
 * UC-06 «Рассчитать сроки и статусы» и UC-08 «Просмотреть панель и план» (REQ-FUNC-007, 008).
 * Загружает данные и вызывает maintenance-core; сам ничего не считает (ADR-0001).
 */
public class PlanStatusService {

    private static final Comparator<PlanItemView> PANEL_ORDER = Comparator
            .comparing((PlanItemView v) -> v.forecast().status())
            .thenComparing(v -> v.forecast().dueDate());

    private final CarService cars;
    private final MileageRepository readings;
    private final PlanItemRepository items;
    private final UserRepository users;

    public PlanStatusService(CarService cars, MileageRepository readings, PlanItemRepository items, UserRepository users) {
        this.cars = cars;
        this.readings = readings;
        this.items = items;
        this.users = users;
    }

    /** Позиции плана автомобиля: «Просрочено», затем «Скоро» по сроку, затем «В норме». */
    public List<PlanItemView> statuses(long ownerId, long carId, LocalDate today) {
        Car car = cars.requireOwned(ownerId, carId);
        Thresholds thresholds = users.findUser(ownerId).map(UserAccount::thresholds)
                .orElseThrow(() -> new NotFoundException("пользователь " + ownerId));
        List<Reading> history = readings.findReadings(carId).stream().map(MileageReading::toReading).toList();
        Reading current = history.stream().max(Comparator.comparing(Reading::date))
                .orElse(Reading.of(car.addedOn(), car.mileageAtAdd()));
        double v = DailyMileage.of(history, car.annualMileage());
        Reading added = Reading.of(car.addedOn(), car.mileageAtAdd());
        return items.findPlanItems(carId).stream()
                .filter(i -> !i.disabled())
                .map(i -> new PlanItemView(i, DueDateCalculator.forecast(i.interval(),
                        i.lastService() == null ? added : i.lastService(), current, v, today, thresholds)))
                .sorted(PANEL_ORDER)
                .toList();
    }
}

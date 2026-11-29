package by.bsuir.carkeeper.app.garage;

import by.bsuir.carkeeper.app.common.NotFoundException;
import by.bsuir.carkeeper.app.common.Tx;
import by.bsuir.carkeeper.app.common.ValidationException;
import by.bsuir.carkeeper.app.plan.PlanService;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/** UC-03 «Вести гараж» с включением UC-04 «Создать план ТО по регламенту» (REQ-FUNC-003, 006). */
public class CarService {

    static final int DEFAULT_ANNUAL_MILEAGE = 15_000;

    private final CarRepository cars;
    private final MileageRepository readings;
    private final PlanService plans;
    private final Tx tx;
    private final Clock clock;

    public CarService(CarRepository cars, MileageRepository readings, PlanService plans, Tx tx, Clock clock) {
        this.cars = cars;
        this.readings = readings;
        this.plans = plans;
        this.tx = tx;
        this.clock = clock;
    }

    public Car add(long ownerId, CarForm form) {
        validate(form);
        LocalDate today = LocalDate.now(clock);
        int annual = form.annualMileage() == null ? DEFAULT_ANNUAL_MILEAGE : form.annualMileage();
        String vin = blankToNull(form.vin());
        return tx.inTransaction(() -> {
            Car car = cars.saveCar(new Car(0, ownerId, form.make().trim(), form.model().trim(), form.year(),
                    form.engine(), vin == null ? null : vin.toUpperCase(), blankToNull(form.plate()), annual,
                    today, form.currentMileage(), false));
            readings.saveReading(new MileageReading(0, car.id(), today, form.currentMileage()));
            plans.createFromRegulation(car);
            return car;
        });
    }

    /** Чужой или несуществующий автомобиль – 404 (REQ-SEC-003). */
    public Car requireOwned(long ownerId, long carId) {
        return cars.findCar(carId)
                .filter(c -> c.ownerId() == ownerId)
                .orElseThrow(() -> new NotFoundException("автомобиль " + carId));
    }

    public List<Car> garage(long ownerId) {
        return cars.findCarsByOwner(ownerId);
    }

    /** Удаление – перевод в архив: история доступна, напоминания не создаются. */
    public Car archive(long ownerId, long carId) {
        return cars.saveCar(requireOwned(ownerId, carId).archive());
    }

    static void validate(CarForm f) {
        if (f.make() == null || f.make().isBlank()) {
            throw new ValidationException("make", "Укажите марку");
        }
        if (f.model() == null || f.model().isBlank()) {
            throw new ValidationException("model", "Укажите модель");
        }
        if (f.engine() == null) {
            throw new ValidationException("engine", "Выберите тип двигателя");
        }
        if (f.year() < 1950 || f.year() > 2100) {
            throw new ValidationException("year", "Год выпуска указан неверно");
        }
        String vin = blankToNull(f.vin());
        if (vin != null && vin.length() != 17) {
            throw new ValidationException("vin", "VIN должен содержать 17 символов");
        }
        if (f.currentMileage() < 0) {
            throw new ValidationException("currentMileage", "Пробег не может быть отрицательным");
        }
        if (f.annualMileage() != null && f.annualMileage() <= 0) {
            throw new ValidationException("annualMileage", "Годовой пробег должен быть больше 0 км");
        }
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}

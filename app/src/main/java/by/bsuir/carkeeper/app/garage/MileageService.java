package by.bsuir.carkeeper.app.garage;

import by.bsuir.carkeeper.app.common.Tx;
import by.bsuir.carkeeper.app.common.ValidationException;

import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;

/** UC-05 «Внести показание пробега» (REQ-FUNC-004). */
public class MileageService {

    static final int MAX_KM_PER_DAY = 5_000;

    private final CarService cars;
    private final MileageRepository readings;
    private final Tx tx;
    private final Clock clock;

    public MileageService(CarService cars, MileageRepository readings, Tx tx, Clock clock) {
        this.cars = cars;
        this.readings = readings;
        this.tx = tx;
        this.clock = clock;
    }

    public MileageReading add(long ownerId, long carId, LocalDate date, int mileage) {
        return tx.inTransaction(() -> {
            cars.requireOwned(ownerId, carId);
            return record(carId, date, mileage);
        });
    }

    /** Проверяет и сохраняет показание; вызывается и из сохранения записи журнала (ADR-0002). */
    public MileageReading record(long carId, LocalDate date, int mileage) {
        if (date == null || date.isAfter(LocalDate.now(clock))) {
            throw new ValidationException("date", "Дата показания не может быть в будущем");
        }
        List<MileageReading> all = readings.findReadings(carId);
        all.stream().filter(r -> !r.date().isAfter(date)).max(Comparator.comparing(MileageReading::date))
                .ifPresent(prev -> {
                    if (mileage < prev.mileage()) {
                        throw new ValidationException("mileage", "Пробег не может уменьшаться");
                    }
                    long days = Math.max(1, ChronoUnit.DAYS.between(prev.date(), date));
                    if (mileage - prev.mileage() > MAX_KM_PER_DAY * days) {
                        throw new ValidationException("mileage", "Пробег не может расти больше чем на 5000 км в сутки");
                    }
                });
        all.stream().filter(r -> r.date().isAfter(date)).min(Comparator.comparing(MileageReading::date))
                .ifPresent(next -> {
                    if (mileage > next.mileage()) {
                        throw new ValidationException("mileage", "Пробег больше более позднего показания");
                    }
                });
        return readings.saveReading(new MileageReading(0, carId, date, mileage));
    }
}

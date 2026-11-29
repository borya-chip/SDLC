package by.bsuir.carkeeper.app.garage;

import by.bsuir.carkeeper.core.Reading;

import java.time.LocalDate;

/** Показание пробега автомобиля (сущность MileageReading, 004-information). */
public record MileageReading(long id, long carId, LocalDate date, int mileage) {

    public MileageReading withId(long newId) {
        return new MileageReading(newId, carId, date, mileage);
    }

    public Reading toReading() {
        return Reading.of(date, mileage);
    }
}

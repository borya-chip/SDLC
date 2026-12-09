package by.bsuir.carkeeper.app.garage;

import java.time.LocalDate;

/**
 * Автомобиль гаража (REQ-FUNC-003). Дата и пробег добавления служат «последним выполнением»
 * позиций плана, которые ещё ни разу не выполнялись (REQ-FUNC-007).
 */
public record Car(long id, long ownerId, String make, String model, int year, EngineType engine,
                  String vin, String plate, int annualMileage, LocalDate addedOn, int mileageAtAdd,
                  boolean archived) {

    public Car withId(long newId) {
        return new Car(newId, ownerId, make, model, year, engine, vin, plate, annualMileage, addedOn, mileageAtAdd, archived);
    }

    public Car archive() {
        return new Car(id, ownerId, make, model, year, engine, vin, plate, annualMileage, addedOn, mileageAtAdd, true);
    }
}

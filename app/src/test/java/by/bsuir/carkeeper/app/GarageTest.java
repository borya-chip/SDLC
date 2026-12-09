package by.bsuir.carkeeper.app;

import by.bsuir.carkeeper.app.access.UserAccount;
import by.bsuir.carkeeper.app.common.NotFoundException;
import by.bsuir.carkeeper.app.common.ValidationException;
import by.bsuir.carkeeper.app.garage.Car;
import by.bsuir.carkeeper.app.garage.CarForm;
import by.bsuir.carkeeper.app.garage.EngineType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** UC-03, UC-04, UC-05: REQ-FUNC-002, 003, 004, 006, REQ-SEC-003. */
class GarageTest {

    private final Fixture f = new Fixture();
    private final UserAccount owner = f.owner("owner@mail.by");

    @Test
    void newPetrolCarGetsTenPlanItemsAndFirstReading() {
        Car car = f.petrolCar(owner, 56_000);
        assertEquals(15_000, car.annualMileage());
        assertEquals(10, f.store.findPlanItems(car.id()).size());
        assertEquals(1, f.store.findReadings(car.id()).size());
        assertEquals(1, f.cars.garage(owner.id()).size());
    }

    @Test
    void carWithoutRegulationGetsEmptyPlan() {
        Car car = f.cars.add(owner.id(), new CarForm("Nissan", "Leaf", 2020, EngineType.ELECTRIC, "", " ", 10_000, 12_000));
        assertTrue(f.store.findPlanItems(car.id()).isEmpty());
        assertNull(car.vin());
        assertNull(car.plate());
    }

    @Test
    void invalidCarFieldsRejected() {
        assertField("vin", new CarForm("VW", "Polo", 2018, EngineType.PETROL, "SHORTVIN", null, 1, null));
        assertField("make", new CarForm(" ", "Polo", 2018, EngineType.PETROL, null, null, 1, null));
        assertField("model", new CarForm("VW", null, 2018, EngineType.PETROL, null, null, 1, null));
        assertField("engine", new CarForm("VW", "Polo", 2018, null, null, null, 1, null));
        assertField("year", new CarForm("VW", "Polo", 1900, EngineType.PETROL, null, null, 1, null));
        assertField("currentMileage", new CarForm("VW", "Polo", 2018, EngineType.PETROL, null, null, -1, null));
        assertField("annualMileage", new CarForm("VW", "Polo", 2018, EngineType.PETROL, null, null, 1, 0));
    }

    @Test
    void foreignCarIsNotFound() {
        Car car = f.petrolCar(owner, 56_000);
        UserAccount other = f.owner("other@mail.by");
        assertThrows(NotFoundException.class, () -> f.cars.requireOwned(other.id(), car.id()));
        assertThrows(NotFoundException.class, () -> f.mileage.add(other.id(), car.id(), Fixture.TODAY, 56_100));
        assertThrows(NotFoundException.class, () -> f.statuses.statuses(other.id(), car.id(), Fixture.TODAY));
    }

    @Test
    void archivedCarKeepsHistory() {
        Car car = f.petrolCar(owner, 56_000);
        assertTrue(f.cars.archive(owner.id(), car.id()).archived());
        assertEquals(1, f.store.findReadings(car.id()).size());
    }

    @Test
    void decreasingMileageRejected() {
        f.setToday(Fixture.TODAY.minusDays(10));
        Car car = f.petrolCar(owner, 56_000);
        f.setToday(Fixture.TODAY);
        ValidationException e = assertThrows(ValidationException.class,
                () -> f.mileage.add(owner.id(), car.id(), Fixture.TODAY, 55_000));
        assertEquals("Пробег не может уменьшаться", e.getMessage());
    }

    @Test
    void jumpOverFiveThousandPerDayRejected() {
        f.setToday(Fixture.TODAY.minusDays(2));
        Car car = f.petrolCar(owner, 50_000);
        f.setToday(Fixture.TODAY);
        assertThrows(ValidationException.class, () -> f.mileage.add(owner.id(), car.id(), Fixture.TODAY, 60_001));
        assertEquals(60_000, f.mileage.add(owner.id(), car.id(), Fixture.TODAY, 60_000).mileage());
    }

    @Test
    void readingInFutureOrAboveLaterReadingRejected() {
        f.setToday(Fixture.TODAY.minusDays(30));
        Car car = f.petrolCar(owner, 50_000);
        f.setToday(Fixture.TODAY);
        f.mileage.add(owner.id(), car.id(), Fixture.TODAY, 51_000);
        assertThrows(ValidationException.class, () -> f.mileage.add(owner.id(), car.id(), Fixture.TODAY.plusDays(1), 52_000));
        assertThrows(ValidationException.class, () -> f.mileage.add(owner.id(), car.id(), Fixture.TODAY.minusDays(5), 51_500));
        assertEquals(50_500, f.mileage.add(owner.id(), car.id(), Fixture.TODAY.minusDays(5), 50_500).mileage());
    }

    private void assertField(String field, CarForm form) {
        ValidationException e = assertThrows(ValidationException.class, () -> f.cars.add(owner.id(), form));
        assertEquals(field, e.field());
    }
}

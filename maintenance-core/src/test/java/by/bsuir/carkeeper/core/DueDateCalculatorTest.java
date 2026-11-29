package by.bsuir.carkeeper.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** REQ-FUNC-007, 008: контрольные примеры таблицы Б.2 SRS. */
class DueDateCalculatorTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 1);

    @ParameterizedTest(name = "пример {0}: срок {1}, статус {2}")
    @CsvSource({
            "1, 2027-02-09, OK",
            "2, 2026-11-21, SOON",
            "3, 2026-11-15, SOON",
            "4, 2026-10-20, OVERDUE",
            "5, 2026-10-07, OVERDUE",
            "6, 2028-06-23, OK"})
    void tableB2(int no, LocalDate due, MaintenanceStatus status) {
        Forecast f = ProofOfConcept.run(ProofOfConcept.TABLE_B2.get(no - 1));
        assertEquals(due, f.dueDate());
        assertEquals(status, f.status());
    }

    @Test
    void example1KeepsBothDates() {
        Forecast f = ProofOfConcept.run(ProofOfConcept.TABLE_B2.get(0));
        assertEquals(60_000, f.nextMileage());
        assertEquals(LocalDate.of(2027, 3, 10), f.nextDate());
        assertEquals(LocalDate.of(2027, 2, 9), f.mileageDate());
        assertEquals(4_000, f.kmLeft());
        assertEquals(100, f.daysLeft());
    }

    @Test
    void example6HasNoTimeInterval() {
        Forecast f = ProofOfConcept.run(ProofOfConcept.TABLE_B2.get(5));
        assertNull(f.nextDate());
        assertEquals(80_000, f.nextMileage());
    }

    @Test
    void timeOnlyIntervalUsesNextDate() {
        Forecast f = DueDateCalculator.forecast(Interval.of(null, 12), Reading.of(LocalDate.of(2026, 1, 15), 40_000),
                Reading.of(TODAY, 56_000), 40, TODAY, Thresholds.DEFAULT);
        assertEquals(LocalDate.of(2027, 1, 15), f.dueDate());
        assertNull(f.nextMileage());
        assertNull(f.kmLeft());
        assertEquals(MaintenanceStatus.OK, f.status());
    }

    @Test
    void zeroDailyMileageFallsBackToDate() {
        Forecast f = DueDateCalculator.forecast(Interval.of(10_000, 6), Reading.of(LocalDate.of(2026, 9, 1), 50_000),
                Reading.of(TODAY, 50_000), 0, TODAY, Thresholds.DEFAULT);
        assertNull(f.mileageDate());
        assertEquals(LocalDate.of(2027, 3, 1), f.dueDate());
    }

    @Test
    void kmOnlyWithoutDailyMileageCannotBeForecast() {
        assertThrows(IllegalArgumentException.class, () -> DueDateCalculator.forecast(Interval.of(10_000, null),
                Reading.of(TODAY, 50_000), Reading.of(TODAY, 50_000), 0, TODAY, Thresholds.DEFAULT));
    }

    @Test
    void customThresholdsChangeStatus() {
        // пример 1 с порогом 5000 км: осталось 4000 км -> «Скоро»
        Forecast f = DueDateCalculator.forecast(Interval.of(10_000, 12), Reading.of(LocalDate.of(2026, 3, 10), 50_000),
                Reading.of(TODAY, 56_000), 40, TODAY, new Thresholds(5000, 30));
        assertEquals(MaintenanceStatus.SOON, f.status());
    }

    @Test
    void earliestHandlesNulls() {
        LocalDate d = LocalDate.of(2026, 1, 1);
        assertEquals(d, DueDateCalculator.earliest(null, d));
        assertEquals(d, DueDateCalculator.earliest(d, null));
        assertEquals(d, DueDateCalculator.earliest(d.plusDays(1), d));
        assertEquals(d, DueDateCalculator.earliest(d, d.plusDays(1)));
    }
}

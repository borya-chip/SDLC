package by.bsuir.carkeeper.core;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** REQ-FUNC-004: средний суточный пробег. */
class DailyMileageTest {

    @Test
    void srsExample() {
        double v = DailyMileage.of(List.of(
                Reading.of(LocalDate.of(2026, 8, 1), 52_400),
                Reading.of(LocalDate.of(2026, 11, 1), 56_000)), 15_000);
        assertEquals(39, Math.round(v));
        assertEquals(3600.0 / 92, v, 1e-9);
    }

    @Test
    void readingsOutsideWindowAreIgnored() {
        double v = DailyMileage.of(List.of(
                Reading.of(LocalDate.of(2026, 1, 1), 10_000),
                Reading.of(LocalDate.of(2026, 10, 2), 55_000),
                Reading.of(LocalDate.of(2026, 11, 1), 56_200)), 15_000);
        assertEquals(40, v, 1e-9);
    }

    @Test
    void singleReadingUsesAnnualMileage() {
        assertEquals(15_000 / 365.0, DailyMileage.of(List.of(Reading.of(LocalDate.of(2026, 11, 1), 1)), 15_000), 1e-9);
    }

    @Test
    void shortSpanUsesAnnualMileage() {
        double v = DailyMileage.of(List.of(
                Reading.of(LocalDate.of(2026, 10, 27), 55_000),
                Reading.of(LocalDate.of(2026, 11, 1), 56_000)), 36_500);
        assertEquals(100, v, 1e-9);
    }

    @Test
    void noGrowthUsesAnnualMileage() {
        double v = DailyMileage.of(List.of(
                Reading.of(LocalDate.of(2026, 9, 1), 56_000),
                Reading.of(LocalDate.of(2026, 11, 1), 56_000)), 36_500);
        assertEquals(100, v, 1e-9);
    }

    @Test
    void annualMileageMustBePositive() {
        assertThrows(IllegalArgumentException.class, () -> DailyMileage.of(List.of(), 0));
    }
}

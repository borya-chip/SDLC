package by.bsuir.carkeeper.core;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** REQ-FUNC-008: границы статусов (переходы диаграммы SM-01). */
class StatusResolverTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 1);
    private static final Thresholds T = Thresholds.DEFAULT;

    @Test
    void overdueWhenMileageReached() {
        assertEquals(MaintenanceStatus.OVERDUE, StatusResolver.resolve(0, null, 10, TODAY, T));
    }

    @Test
    void overdueOnNextDateItself() {
        assertEquals(MaintenanceStatus.OVERDUE, StatusResolver.resolve(5_000, TODAY, 0, TODAY, T));
    }

    @Test
    void soonExactlyAtKmThreshold() {
        assertEquals(MaintenanceStatus.SOON, StatusResolver.resolve(1_000, null, 100, TODAY, T));
    }

    @Test
    void okJustAboveKmThreshold() {
        assertEquals(MaintenanceStatus.OK, StatusResolver.resolve(1_001, null, 100, TODAY, T));
    }

    @Test
    void soonExactlyAtDaysThreshold() {
        assertEquals(MaintenanceStatus.SOON, StatusResolver.resolve(null, TODAY.plusDays(30), 30, TODAY, T));
    }

    @Test
    void okJustAboveDaysThreshold() {
        assertEquals(MaintenanceStatus.OK, StatusResolver.resolve(null, TODAY.plusDays(31), 31, TODAY, T));
    }

    @Test
    void labelsAreRussian() {
        assertEquals("В норме", MaintenanceStatus.OK.label());
        assertEquals("Скоро", MaintenanceStatus.SOON.label());
        assertEquals("Просрочено", MaintenanceStatus.OVERDUE.label());
    }
}

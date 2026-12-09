package by.bsuir.carkeeper.app.plan;

import by.bsuir.carkeeper.core.Interval;
import by.bsuir.carkeeper.core.MaintenanceStatus;
import by.bsuir.carkeeper.core.Reading;

/**
 * Позиция плана ТО автомобиля – копия работы регламента (REQ-FUNC-006).
 * Статус не хранится: он вычисляется maintenance-core при каждом чтении (ADR-0005).
 *
 * @param lastService последнее выполнение или {@code null}, если позиция не выполнялась
 * @param cycleNo     номер цикла обслуживания: растёт при каждом закрытии позиции (ADR-0003)
 * @param lastStatus  статус при прошлой ежедневной проверке – по нему обнаруживается переход (ADR-0005)
 */
public record PlanItem(long id, long carId, String work, Category category, Interval interval,
                       Reading lastService, boolean disabled, int cycleNo, MaintenanceStatus lastStatus) {

    /** Новая позиция: первый цикл, статус «В норме». */
    public static PlanItem create(long carId, String work, Category category, Interval interval) {
        return new PlanItem(0, carId, work, category, interval, null, false, 1, MaintenanceStatus.OK);
    }

    public PlanItem withId(long newId) {
        return new PlanItem(newId, carId, work, category, interval, lastService, disabled, cycleNo, lastStatus);
    }

    public PlanItem withInterval(Interval newInterval) {
        return new PlanItem(id, carId, work, category, newInterval, lastService, disabled, cycleNo, lastStatus);
    }

    /** Закрытие позиции: начинается новый цикл, о следующем сроке снова можно напомнить (SM-01). */
    public PlanItem withLastService(Reading done) {
        return new PlanItem(id, carId, work, category, interval, done, disabled, cycleNo + 1, MaintenanceStatus.OK);
    }

    public PlanItem withDisabled(boolean off) {
        return new PlanItem(id, carId, work, category, interval, lastService, off, cycleNo, lastStatus);
    }

    public PlanItem withLastStatus(MaintenanceStatus status) {
        return new PlanItem(id, carId, work, category, interval, lastService, disabled, cycleNo, status);
    }
}

package by.bsuir.carkeeper.app.plan;

import by.bsuir.carkeeper.core.Interval;
import by.bsuir.carkeeper.core.Reading;

/**
 * Позиция плана ТО автомобиля – копия работы регламента (REQ-FUNC-006).
 * Статус не хранится: он вычисляется maintenance-core при каждом чтении (ADR-0005).
 *
 * @param lastService последнее выполнение или {@code null}, если позиция не выполнялась
 */
public record PlanItem(long id, long carId, String work, Category category, Interval interval,
                       Reading lastService, boolean disabled) {

    public PlanItem withId(long newId) {
        return new PlanItem(newId, carId, work, category, interval, lastService, disabled);
    }

    public PlanItem withInterval(Interval newInterval) {
        return new PlanItem(id, carId, work, category, newInterval, lastService, disabled);
    }

    public PlanItem withLastService(Reading done) {
        return new PlanItem(id, carId, work, category, interval, done, disabled);
    }

    public PlanItem withDisabled(boolean off) {
        return new PlanItem(id, carId, work, category, interval, lastService, off);
    }
}

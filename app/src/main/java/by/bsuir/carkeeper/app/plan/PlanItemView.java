package by.bsuir.carkeeper.app.plan;

import by.bsuir.carkeeper.core.Forecast;

/** Строка плана и панели: позиция и её рассчитанный срок и статус. */
public record PlanItemView(PlanItem item, Forecast forecast) {
}

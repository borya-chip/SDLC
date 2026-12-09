package by.bsuir.carkeeper.app.plan;

import by.bsuir.carkeeper.core.Interval;

/** Работа регламента ТО с интервалами по умолчанию. */
public record RegulationItem(String work, Category category, Interval interval) {
}

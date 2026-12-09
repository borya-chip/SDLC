package by.bsuir.carkeeper.app.plan;

import by.bsuir.carkeeper.core.Interval;

import java.util.List;

/** Регламент по умолчанию для бензинового двигателя – таблица Б.1 SRS. */
public final class DefaultRegulation {

    private DefaultRegulation() {
    }

    public static List<RegulationItem> petrol() {
        return List.of(
                new RegulationItem("Замена моторного масла", Category.FLUIDS, Interval.of(10_000, 12)),
                new RegulationItem("Замена масляного фильтра", Category.FILTERS, Interval.of(10_000, 12)),
                new RegulationItem("Замена воздушного фильтра", Category.FILTERS, Interval.of(30_000, 24)),
                new RegulationItem("Замена салонного фильтра", Category.FILTERS, Interval.of(15_000, 12)),
                new RegulationItem("Замена свечей зажигания", Category.ENGINE, Interval.of(30_000, 36)),
                new RegulationItem("Замена тормозной жидкости", Category.BRAKES, Interval.of(40_000, 24)),
                new RegulationItem("Проверка/замена тормозных колодок", Category.BRAKES, Interval.of(30_000, null)),
                new RegulationItem("Замена охлаждающей жидкости", Category.FLUIDS, Interval.of(60_000, 48)),
                new RegulationItem("Замена масла в КПП", Category.FLUIDS, Interval.of(60_000, 48)),
                new RegulationItem("Замена ремня ГРМ", Category.ENGINE, Interval.of(90_000, 60)));
    }
}

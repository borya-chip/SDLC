package by.bsuir.carkeeper.core;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;

/**
 * Средний суточный пробег v (REQ-FUNC-004): v = (M₂ − M₁) / (D₂ − D₁),
 * где M₂, D₂ – последнее показание, M₁, D₁ – самое раннее показание в окне до него.
 * Окно «90 дней» отсчитывается как три календарных месяца до D₂, чтобы контрольный
 * пример SRS (01.08 – 01.11, 92 дня) попадал в окно (уточнение – docs/glossary.md).
 * Если показаний меньше двух или они охватывают меньше 7 дней – годовой пробег / 365.
 */
public final class DailyMileage {

    static final int MIN_SPAN_DAYS = 7;
    static final int WINDOW_MONTHS = 3;

    private DailyMileage() {
    }

    public static double of(List<Reading> readings, int annualMileage) {
        if (annualMileage <= 0) {
            throw new IllegalArgumentException("Годовой пробег должен быть больше 0 км");
        }
        double fallback = annualMileage / 365.0;
        if (readings.size() < 2) {
            return fallback;
        }
        Reading last = readings.stream().max(Comparator.comparing(Reading::date)).orElseThrow();
        LocalDate windowStart = last.date().minusMonths(WINDOW_MONTHS);
        Reading first = readings.stream()
                .filter(r -> !r.date().isBefore(windowStart))
                .min(Comparator.comparing(Reading::date))
                .orElseThrow();
        long days = ChronoUnit.DAYS.between(first.date(), last.date());
        if (days < MIN_SPAN_DAYS || last.mileage() <= first.mileage()) {
            return fallback;
        }
        return (double) (last.mileage() - first.mileage()) / days;
    }
}

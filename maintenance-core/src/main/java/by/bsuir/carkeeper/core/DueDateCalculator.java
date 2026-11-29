package by.bsuir.carkeeper.core;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

/**
 * Расчёт срока и статуса позиции плана – представление 007-algorithm SDD.
 * Чистая функция: все входные данные, включая текущую дату, передаются явно.
 */
public final class DueDateCalculator {

    private DueDateCalculator() {
    }

    /**
     * @param interval    интервалы L и T позиции
     * @param lastService последнее выполнение (для невыполнявшейся позиции – добавление автомобиля)
     * @param current     последнее показание пробега (M_cur, D_cur)
     * @param dailyKm     средний суточный пробег v
     * @param today       текущая дата
     * @param thresholds  пороги статуса «Скоро»
     */
    public static Forecast forecast(Interval interval, Reading lastService, Reading current,
                                    double dailyKm, LocalDate today, Thresholds thresholds) {
        Objects.requireNonNull(interval, "interval");
        Objects.requireNonNull(lastService, "lastService");
        Objects.requireNonNull(current, "current");
        Objects.requireNonNull(today, "today");
        Objects.requireNonNull(thresholds, "thresholds");

        Integer nextMileage = null;
        LocalDate mileageDate = null;
        Integer kmLeft = null;
        if (interval.hasKm()) {
            nextMileage = lastService.mileage() + interval.km();
            kmLeft = nextMileage - current.mileage();
            if (dailyKm > 0) {
                long days = (long) Math.ceil(kmLeft / dailyKm);
                mileageDate = current.date().plusDays(days);
            }
        }
        LocalDate nextDate = interval.hasMonths() ? lastService.date().plusMonths(interval.months()) : null;

        LocalDate dueDate = earliest(nextDate, mileageDate);
        if (dueDate == null) {
            throw new IllegalArgumentException("Срок не определён: нет интервала по времени и пробег не растёт");
        }
        long daysLeft = ChronoUnit.DAYS.between(today, dueDate);
        MaintenanceStatus status = StatusResolver.resolve(kmLeft, nextDate, daysLeft, today, thresholds);
        return new Forecast(nextMileage, nextDate, mileageDate, dueDate, kmLeft, daysLeft, status);
    }

    static LocalDate earliest(LocalDate a, LocalDate b) {
        if (a == null) {
            return b;
        }
        if (b == null) {
            return a;
        }
        return a.isBefore(b) ? a : b;
    }
}

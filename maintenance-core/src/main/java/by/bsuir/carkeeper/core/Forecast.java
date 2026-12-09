package by.bsuir.carkeeper.core;

import java.time.LocalDate;

/**
 * Результат расчёта позиции плана (REQ-FUNC-007, 008).
 *
 * @param nextMileage M_next или {@code null}, если нет интервала по пробегу
 * @param nextDate    D_next или {@code null}, если нет интервала по времени
 * @param mileageDate D_M – ожидаемая дата достижения M_next, или {@code null}
 * @param dueDate     срок позиции – более ранняя из D_next и D_M
 * @param kmLeft      M_next − M_cur или {@code null}
 * @param daysLeft    дней от текущей даты до срока (может быть отрицательным)
 */
public record Forecast(Integer nextMileage, LocalDate nextDate, LocalDate mileageDate,
                       LocalDate dueDate, Integer kmLeft, long daysLeft, MaintenanceStatus status) {
}

package by.bsuir.carkeeper.core;

import java.time.LocalDate;

/**
 * Правило статуса REQ-FUNC-008 (диаграмма состояний SM-01):
 * «Просрочено», если M_cur ≥ M_next или сегодня ≥ D_next;
 * иначе «Скоро», если осталось не больше порога км или дней; иначе «В норме».
 */
public final class StatusResolver {

    private StatusResolver() {
    }

    public static MaintenanceStatus resolve(Integer kmLeft, LocalDate nextDate, long daysLeft,
                                            LocalDate today, Thresholds thresholds) {
        boolean overdueByKm = kmLeft != null && kmLeft <= 0;
        boolean overdueByDate = nextDate != null && !today.isBefore(nextDate);
        if (overdueByKm || overdueByDate) {
            return MaintenanceStatus.OVERDUE;
        }
        boolean soonByKm = kmLeft != null && kmLeft <= thresholds.km();
        boolean soonByDays = daysLeft <= thresholds.days();
        return soonByKm || soonByDays ? MaintenanceStatus.SOON : MaintenanceStatus.OK;
    }
}

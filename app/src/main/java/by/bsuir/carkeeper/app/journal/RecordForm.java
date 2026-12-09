package by.bsuir.carkeeper.app.journal;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/**
 * Форма «Новая запись журнала».
 *
 * @param closedItems позиции плана, отмеченные выполненными (UC-10, REQ-FUNC-010)
 */
public record RecordForm(long carId, LocalDate date, int mileage, String place, List<String> works,
                         List<RecordPart> parts, BigDecimal laborCost, String comment, Set<Long> closedItems) {
}

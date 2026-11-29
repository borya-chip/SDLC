package by.bsuir.carkeeper.app.journal;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Запись журнала обслуживания; {@code total} = стоимость работ + Σ(количество × цена). */
public record ServiceRecord(long id, long carId, LocalDate date, int mileage, String place, List<String> works,
                            List<RecordPart> parts, BigDecimal laborCost, String comment, BigDecimal total) {

    public ServiceRecord withId(long newId) {
        return new ServiceRecord(newId, carId, date, mileage, place, works, parts, laborCost, comment, total);
    }
}

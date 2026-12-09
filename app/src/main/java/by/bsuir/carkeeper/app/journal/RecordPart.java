package by.bsuir.carkeeper.app.journal;

import java.math.BigDecimal;

/** Расходник записи: наименование, производитель, артикул, количество, цена (REQ-FUNC-009). */
public record RecordPart(String name, String maker, String article, BigDecimal quantity, BigDecimal price) {

    public BigDecimal cost() {
        return quantity.multiply(price);
    }
}

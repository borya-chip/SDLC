package by.bsuir.carkeeper.core;

import java.time.LocalDate;
import java.util.Objects;

/** Показание пробега на дату. Используется и как «последнее выполнение» позиции (D_last, M_last). */
public record Reading(LocalDate date, int mileage) {

    public Reading {
        Objects.requireNonNull(date, "date");
        if (mileage < 0) {
            throw new IllegalArgumentException("Пробег не может быть отрицательным");
        }
    }

    public static Reading of(LocalDate date, int mileage) {
        return new Reading(date, mileage);
    }
}

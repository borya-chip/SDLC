package by.bsuir.carkeeper.core;

/**
 * Интервал работы: по пробегу L (км) и/или по времени T (месяцы).
 * Хотя бы один интервал обязателен (REQ-FUNC-005).
 */
public record Interval(Integer km, Integer months) {

    public Interval {
        if (km == null && months == null) {
            throw new IllegalArgumentException("Нужен хотя бы один интервал: по пробегу или по времени");
        }
        if (km != null && km <= 0) {
            throw new IllegalArgumentException("Интервал по пробегу должен быть больше 0 км");
        }
        if (months != null && months <= 0) {
            throw new IllegalArgumentException("Интервал по времени должен быть больше 0 месяцев");
        }
    }

    public static Interval of(Integer km, Integer months) {
        return new Interval(km, months);
    }

    public boolean hasKm() {
        return km != null;
    }

    public boolean hasMonths() {
        return months != null;
    }
}

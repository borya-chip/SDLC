package by.bsuir.carkeeper.core;

/** Пороги перехода в «Скоро» (REQ-FUNC-008): по умолчанию 1000 км и 30 дней. */
public record Thresholds(int km, int days) {

    public static final Thresholds DEFAULT = new Thresholds(1000, 30);

    public Thresholds {
        if (km < 100 || km > 5000) {
            throw new IllegalArgumentException("Порог по пробегу – от 100 до 5000 км");
        }
        if (days < 7 || days > 90) {
            throw new IllegalArgumentException("Порог по времени – от 7 до 90 дней");
        }
    }
}

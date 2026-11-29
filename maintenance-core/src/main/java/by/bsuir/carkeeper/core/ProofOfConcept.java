package by.bsuir.carkeeper.core;

import java.io.PrintStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Консольная проверка расчёта до появления интерфейса (раздел 3.5.9 SRS, подтверждение ADR-0001):
 * печатает контрольные примеры таблицы Б.2 SRS.
 * Запуск: {@code java -cp maintenance-core/target/classes by.bsuir.carkeeper.core.ProofOfConcept}
 */
public final class ProofOfConcept {

    static final LocalDate TODAY = LocalDate.of(2026, 11, 1);
    static final double DAILY_KM = 40;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    /** Строка таблицы Б.2: позиция, интервал, последнее выполнение, текущий пробег. */
    record Example(int no, String work, Interval interval, Reading lastService, int currentMileage) {
    }

    static final List<Example> TABLE_B2 = List.of(
            new Example(1, "Моторное масло", Interval.of(10_000, 12), Reading.of(LocalDate.of(2026, 3, 10), 50_000), 56_000),
            new Example(2, "Моторное масло", Interval.of(10_000, 12), Reading.of(LocalDate.of(2026, 3, 10), 50_000), 59_200),
            new Example(3, "Тормозная жидкость", Interval.of(40_000, 24), Reading.of(LocalDate.of(2024, 11, 15), 30_000), 56_000),
            new Example(4, "Салонный фильтр", Interval.of(15_000, 12), Reading.of(LocalDate.of(2025, 10, 20), 45_000), 56_000),
            new Example(5, "Ремень ГРМ", Interval.of(90_000, 60), Reading.of(LocalDate.of(2023, 6, 1), 20_000), 111_000),
            new Example(6, "Колодки", Interval.of(30_000, null), Reading.of(LocalDate.of(2026, 5, 1), 50_000), 56_000));

    private ProofOfConcept() {
    }

    static Forecast run(Example e) {
        return DueDateCalculator.forecast(e.interval(), e.lastService(), Reading.of(TODAY, e.currentMileage()),
                DAILY_KM, TODAY, Thresholds.DEFAULT);
    }

    static void print(PrintStream out) {
        out.println("Контрольные примеры таблицы Б.2 SRS (сегодня 01.11.2026, v = 40 км/сут, пороги 1000 км и 30 дней)");
        for (Example e : TABLE_B2) {
            Forecast f = run(e);
            out.printf("%d. %-20s срок %s  статус %s%n", e.no(), e.work(), DATE.format(f.dueDate()), f.status().label());
        }
    }

    public static void main(String[] args) {
        print(System.out);
    }
}

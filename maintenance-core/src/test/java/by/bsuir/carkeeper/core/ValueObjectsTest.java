package by.bsuir.carkeeper.core;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Проверки входных данных (REQ-FUNC-005, 008) и консольной программы раздела 3.5.9 SRS. */
class ValueObjectsTest {

    @Test
    void intervalNeedsAtLeastOneValue() {
        assertThrows(IllegalArgumentException.class, () -> Interval.of(null, null));
        assertThrows(IllegalArgumentException.class, () -> Interval.of(0, null));
        assertThrows(IllegalArgumentException.class, () -> Interval.of(null, -1));
        assertDoesNotThrow(() -> Interval.of(null, 12));
    }

    @Test
    void thresholdsAreBounded() {
        assertThrows(IllegalArgumentException.class, () -> new Thresholds(99, 30));
        assertThrows(IllegalArgumentException.class, () -> new Thresholds(5001, 30));
        assertThrows(IllegalArgumentException.class, () -> new Thresholds(1000, 6));
        assertThrows(IllegalArgumentException.class, () -> new Thresholds(1000, 91));
        assertDoesNotThrow(() -> new Thresholds(100, 90));
    }

    @Test
    void readingRejectsNegativeMileage() {
        assertThrows(IllegalArgumentException.class, () -> Reading.of(LocalDate.of(2026, 1, 1), -1));
    }

    @Test
    void proofOfConceptPrintsSixExamples() {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        ProofOfConcept.print(new PrintStream(buf, true, StandardCharsets.UTF_8));
        String out = buf.toString(StandardCharsets.UTF_8);
        assertEquals(7, out.lines().count());
        assertTrue(out.contains("09.02.2027"));
        assertTrue(out.contains("Просрочено"));
    }

    @Test
    void mainRuns() {
        PrintStream old = System.out;
        try {
            System.setOut(new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8));
            assertDoesNotThrow(() -> ProofOfConcept.main(new String[0]));
        } finally {
            System.setOut(old);
        }
    }
}

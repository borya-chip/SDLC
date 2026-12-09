package by.bsuir.carkeeper.app;

import by.bsuir.carkeeper.app.access.UserAccount;
import by.bsuir.carkeeper.app.common.NotFoundException;
import by.bsuir.carkeeper.app.common.ValidationException;
import by.bsuir.carkeeper.app.garage.Car;
import by.bsuir.carkeeper.app.journal.RecordForm;
import by.bsuir.carkeeper.app.journal.RecordPart;
import by.bsuir.carkeeper.app.journal.ServiceRecordService.SaveResult;
import by.bsuir.carkeeper.app.plan.PlanItem;
import by.bsuir.carkeeper.app.plan.PlanItemView;
import by.bsuir.carkeeper.core.MaintenanceStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** UC-09 с расширением UC-10: REQ-FUNC-009, 010; одна транзакция (ADR-0002), диаграммы AD-01 и SD-01. */
class JournalTest {

    private final Fixture f = new Fixture();
    private final UserAccount owner = f.owner("owner@mail.by");
    private Car car;
    private PlanItem oil;
    private PlanItem oilFilter;

    @BeforeEach
    void carAddedAYearAgo() {
        f.setToday(LocalDate.of(2025, 10, 1));
        car = f.petrolCar(owner, 45_000);
        f.setToday(Fixture.TODAY);
        List<PlanItem> items = f.store.findPlanItems(car.id());
        oil = items.get(0);
        oilFilter = items.get(1);
    }

    private RecordForm oilChange(Set<Long> closed) {
        return new RecordForm(car.id(), Fixture.TODAY, 56_000, "СТО «Мотор»",
                List.of("Замена масла и фильтра"),
                List.of(new RecordPart("Масло 5W-30", "Castrol", "15D5F1", new BigDecimal("4"), new BigDecimal("25.50")),
                        new RecordPart("Масляный фильтр", "MANN", "W 712/95", BigDecimal.ONE, new BigDecimal("15"))),
                new BigDecimal("40.00"), null, closed);
    }

    private MaintenanceStatus status(List<PlanItemView> plan, PlanItem item) {
        return plan.stream().filter(v -> v.item().id() == item.id()).findFirst().orElseThrow().forecast().status();
    }

    @Test
    void closingTwoItemsMakesThemOk() {
        assertEquals(MaintenanceStatus.OVERDUE, status(f.statuses.statuses(owner.id(), car.id(), Fixture.TODAY), oil));
        SaveResult r = f.journal.save(owner.id(), oilChange(Set.of(oil.id(), oilFilter.id())));
        assertEquals(MaintenanceStatus.OK, status(r.plan(), oil));
        assertEquals(MaintenanceStatus.OK, status(r.plan(), oilFilter));
        assertEquals(LocalDate.of(2027, 11, 1), f.store.findPlanItem(oil.id()).orElseThrow().lastService().date().plusMonths(12));
    }

    @Test
    void totalIsLaborPlusParts() {
        SaveResult r = f.journal.save(owner.id(), oilChange(Set.of()));
        assertEquals(new BigDecimal("157.00"), r.record().total());
        assertEquals("СТО «Мотор»", r.record().place());
    }

    @Test
    void recordMileageBecomesReading() {
        f.journal.save(owner.id(), oilChange(null));
        assertEquals(56_000, f.store.findReadings(car.id()).get(1).mileage());
        assertEquals(1, f.journal.journal(owner.id(), car.id()).size());
    }

    @Test
    void emptyPlaceMeansSelfService() {
        RecordForm form = oilChange(Set.of());
        RecordForm self = new RecordForm(form.carId(), form.date(), form.mileage(), " ", form.works(), List.of(),
                BigDecimal.ZERO, "сам", Set.of());
        assertEquals("своими силами", f.journal.save(owner.id(), self).record().place());
    }

    @Test
    void futureDateRejected() {
        RecordForm form = oilChange(Set.of());
        RecordForm future = new RecordForm(form.carId(), Fixture.TODAY.plusDays(1), form.mileage(), form.place(),
                form.works(), form.parts(), form.laborCost(), null, Set.of());
        ValidationException e = assertThrows(ValidationException.class, () -> f.journal.save(owner.id(), future));
        assertEquals("Дата записи не может быть в будущем", e.getMessage());
        assertTrue(f.store.findRecords(car.id()).isEmpty());
    }

    @Test
    void invalidFieldsRejected() {
        RecordForm b = oilChange(Set.of());
        assertThrows(ValidationException.class, () -> f.journal.save(owner.id(), new RecordForm(b.carId(), null,
                1, null, b.works(), List.of(), BigDecimal.ZERO, null, null)));
        assertThrows(ValidationException.class, () -> f.journal.save(owner.id(), new RecordForm(b.carId(), b.date(),
                -1, null, b.works(), List.of(), BigDecimal.ZERO, null, null)));
        assertThrows(ValidationException.class, () -> f.journal.save(owner.id(), new RecordForm(b.carId(), b.date(),
                56_000, null, List.of(), List.of(), BigDecimal.ZERO, null, null)));
        assertThrows(ValidationException.class, () -> f.journal.save(owner.id(), new RecordForm(b.carId(), b.date(),
                56_000, null, b.works(), List.of(), new BigDecimal("-1"), null, null)));
        assertThrows(ValidationException.class, () -> f.journal.save(owner.id(), new RecordForm(b.carId(), b.date(),
                56_000, null, b.works(), List.of(new RecordPart(" ", null, null, BigDecimal.ONE, BigDecimal.ONE)),
                BigDecimal.ZERO, null, null)));
        assertThrows(ValidationException.class, () -> f.journal.save(owner.id(), new RecordForm(b.carId(), b.date(),
                56_000, null, b.works(), List.of(new RecordPart("Фильтр", null, null, BigDecimal.ZERO, BigDecimal.ONE)),
                BigDecimal.ZERO, null, null)));
    }

    @Test
    void failureRollsBackRecordReadingAndClosedItems() {
        Car other = f.petrolCar(owner, 10_000);
        long foreignItem = f.store.findPlanItems(other.id()).get(0).id();
        assertThrows(NotFoundException.class,
                () -> f.journal.save(owner.id(), oilChange(Set.of(oil.id(), foreignItem))));
        assertTrue(f.store.findRecords(car.id()).isEmpty());
        assertEquals(1, f.store.findReadings(car.id()).size());
        assertEquals(null, f.store.findPlanItem(oil.id()).orElseThrow().lastService());
    }

    @Test
    void decreasingMileageInRecordRollsBack() {
        RecordForm b = oilChange(Set.of(oil.id()));
        RecordForm lower = new RecordForm(b.carId(), b.date(), 44_000, b.place(), b.works(), b.parts(),
                b.laborCost(), null, b.closedItems());
        assertThrows(ValidationException.class, () -> f.journal.save(owner.id(), lower));
        assertTrue(f.store.findRecords(car.id()).isEmpty());
        assertEquals(null, f.store.findPlanItem(oil.id()).orElseThrow().lastService());
    }

    @Test
    void foreignCarRecordIsNotFound() {
        UserAccount other = f.owner("other@mail.by");
        assertThrows(NotFoundException.class, () -> f.journal.save(other.id(), oilChange(Set.of())));
        assertThrows(NotFoundException.class, () -> f.journal.journal(other.id(), car.id()));
    }
}

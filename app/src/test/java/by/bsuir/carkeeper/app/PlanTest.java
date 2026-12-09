package by.bsuir.carkeeper.app;

import by.bsuir.carkeeper.app.access.Role;
import by.bsuir.carkeeper.app.access.UserAccount;
import by.bsuir.carkeeper.app.common.NotFoundException;
import by.bsuir.carkeeper.app.common.ValidationException;
import by.bsuir.carkeeper.app.garage.Car;
import by.bsuir.carkeeper.app.garage.EngineType;
import by.bsuir.carkeeper.app.plan.Category;
import by.bsuir.carkeeper.app.plan.PlanItem;
import by.bsuir.carkeeper.app.plan.PlanItemView;
import by.bsuir.carkeeper.app.plan.RegulationItem;
import by.bsuir.carkeeper.core.Interval;
import by.bsuir.carkeeper.core.MaintenanceStatus;
import by.bsuir.carkeeper.core.Thresholds;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** UC-06, UC-07, UC-08, UC-20: REQ-FUNC-005…008. */
class PlanTest {

    private final Fixture f = new Fixture();
    private final UserAccount owner = f.owner("owner@mail.by");

    @Test
    void changedIntervalAffectsOnlyThisCar() {
        Car a = f.petrolCar(owner, 50_000);
        Car b = f.petrolCar(owner, 50_000);
        PlanItem oil = f.store.findPlanItems(a.id()).get(0);
        f.plans.changeInterval(owner.id(), oil.id(), 8_000, 6);
        assertEquals(Interval.of(8_000, 6), f.store.findPlanItem(oil.id()).orElseThrow().interval());
        assertEquals(Interval.of(10_000, 12), f.store.findPlanItems(b.id()).get(0).interval());
    }

    @Test
    void regulationChangeDoesNotTouchExistingPlans() {
        Car car = f.petrolCar(owner, 50_000);
        UserAccount admin = f.store.saveUser(owner.withId(0).withThresholds(Thresholds.DEFAULT));
        UserAccount realAdmin = f.store.saveUser(new UserAccount(admin.id(), "admin@mail.by", admin.passwordHash(),
                Role.ADMIN, Thresholds.DEFAULT, false));
        f.regulations.save(realAdmin, EngineType.PETROL,
                List.of(new RegulationItem("Замена моторного масла", Category.FLUIDS, Interval.of(7_500, 12))));
        assertEquals(1, f.regulations.regulation(EngineType.PETROL).size());
        assertEquals(10, f.store.findPlanItems(car.id()).size());
        assertEquals(Interval.of(10_000, 12), f.store.findPlanItems(car.id()).get(0).interval());
    }

    @Test
    void userCannotEditRegulations() {
        assertThrows(NotFoundException.class, () -> f.regulations.save(owner, EngineType.PETROL, List.of()));
    }

    @Test
    void itemWithoutIntervalsRejected() {
        Car car = f.petrolCar(owner, 50_000);
        long id = f.store.findPlanItems(car.id()).get(0).id();
        assertThrows(ValidationException.class, () -> f.plans.changeInterval(owner.id(), id, null, null));
        assertThrows(ValidationException.class, () -> f.plans.addCustom(owner.id(), car.id(), " ", Category.OTHER, 1000, null));
    }

    @Test
    void disabledItemHiddenAndCustomItemShown() {
        Car car = f.petrolCar(owner, 50_000);
        PlanItem first = f.store.findPlanItems(car.id()).get(0);
        f.plans.setDisabled(owner.id(), first.id(), true);
        f.plans.addCustom(owner.id(), car.id(), "Замена щёток стеклоочистителя", Category.OTHER, null, 12);
        List<PlanItemView> plan = f.statuses.statuses(owner.id(), car.id(), Fixture.TODAY);
        assertEquals(10, plan.size());
        assertFalse(plan.stream().anyMatch(v -> v.item().id() == first.id()));
        assertTrue(plan.stream().anyMatch(v -> v.item().work().startsWith("Замена щёток")));
    }

    @Test
    void foreignPlanItemIsNotFound() {
        Car car = f.petrolCar(owner, 50_000);
        UserAccount other = f.owner("other@mail.by");
        long id = f.store.findPlanItems(car.id()).get(0).id();
        assertThrows(NotFoundException.class, () -> f.plans.setDisabled(other.id(), id, true));
        assertThrows(NotFoundException.class, () -> f.plans.requireOwned(owner.id(), 999_999));
        assertThrows(NotFoundException.class, () -> f.plans.addCustom(other.id(), car.id(), "x", Category.OTHER, 1000, null));
    }

    @Test
    void panelOrderIsOverdueThenSoonThenOk() {
        // автомобиль добавлен год назад с пробегом 45 000 км, сейчас 01.11.2026 и 56 000 км
        f.setToday(LocalDate.of(2025, 11, 1));
        Car car = f.petrolCar(owner, 45_000);
        f.setToday(Fixture.TODAY);
        f.mileage.add(owner.id(), car.id(), Fixture.TODAY, 56_000);
        List<PlanItemView> plan = f.statuses.statuses(owner.id(), car.id(), Fixture.TODAY);
        List<MaintenanceStatus> order = plan.stream().map(v -> v.forecast().status()).toList();
        assertEquals(MaintenanceStatus.OVERDUE, order.get(0));
        assertEquals(MaintenanceStatus.OK, order.get(order.size() - 1));
        for (int i = 1; i < plan.size(); i++) {
            PlanItemView prev = plan.get(i - 1);
            PlanItemView cur = plan.get(i);
            assertTrue(prev.forecast().status().compareTo(cur.forecast().status()) < 0
                    || !prev.forecast().dueDate().isAfter(cur.forecast().dueDate()));
        }
    }

    @Test
    void lastServiceOfUsedCarMovesDueDate() {
        Car car = f.petrolCar(owner, 56_000);
        PlanItem timingBelt = f.store.findPlanItems(car.id()).get(9);
        f.plans.setLastService(owner.id(), timingBelt.id(), LocalDate.of(2023, 6, 1), 20_000);
        PlanItemView v = f.statuses.statuses(owner.id(), car.id(), Fixture.TODAY).stream()
                .filter(x -> x.item().id() == timingBelt.id()).findFirst().orElseThrow();
        assertEquals(110_000, v.forecast().nextMileage());
        assertThrows(ValidationException.class,
                () -> f.plans.setLastService(owner.id(), timingBelt.id(), Fixture.TODAY.plusDays(1), 56_000));
    }
}

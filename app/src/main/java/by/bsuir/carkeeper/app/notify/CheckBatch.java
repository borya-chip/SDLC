package by.bsuir.carkeeper.app.notify;

import by.bsuir.carkeeper.app.garage.Car;
import by.bsuir.carkeeper.app.plan.PlanItem;
import by.bsuir.carkeeper.app.plan.PlanItemRepository;
import by.bsuir.carkeeper.app.plan.PlanItemView;
import by.bsuir.carkeeper.app.plan.PlanStatusService;
import by.bsuir.carkeeper.core.MaintenanceStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Пакет автомобилей ежедневной проверки (линия жизни {@code b:CheckBatch} на SD-02):
 * создаётся на каждой итерации цикла и уничтожается после неё.
 */
class CheckBatch {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final List<Car> cars;
    private final PlanStatusService statuses;
    private final PlanItemRepository items;
    private final NotificationRepository notifications;

    CheckBatch(List<Car> cars, PlanStatusService statuses, PlanItemRepository items,
               NotificationRepository notifications) {
        this.cars = cars;
        this.statuses = statuses;
        this.items = items;
        this.notifications = notifications;
    }

    /** UC-13, шаги 2–4: пересчёт статусов (UC-06), события о новых переходах, сохранение last_status. */
    List<Notification> run(LocalDate today, Instant now) {
        List<Notification> events = new ArrayList<>();
        for (Car car : cars) {
            for (PlanItemView view : statuses.statuses(car.ownerId(), car.id(), today)) {
                PlanItem item = view.item();
                MaintenanceStatus status = view.forecast().status();
                if (status == item.lastStatus()) {
                    continue;
                }
                if (status != MaintenanceStatus.OK) {
                    String message = message(car, item, status, view.forecast().dueDate());
                    notifications.insertNotification(new Notification(0, car.ownerId(), item.id(), item.cycleNo(),
                            status, message, now, false)).ifPresent(events::add);
                }
                items.savePlanItem(item.withLastStatus(status));
            }
        }
        return events;
    }

    static String message(Car car, PlanItem item, MaintenanceStatus status, LocalDate dueDate) {
        return String.format("%s %s: «%s» – %s, срок %s", car.make(), car.model(), item.work(),
                status.label(), DATE.format(dueDate));
    }
}

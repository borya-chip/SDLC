package by.bsuir.carkeeper.app.notify;

import by.bsuir.carkeeper.core.MaintenanceStatus;

import java.time.Instant;

/**
 * Уведомление на панели – событие перехода позиции в «Скоро» или «Просрочено» (REQ-FUNC-012).
 * Ключ события (позиция, цикл, статус) уникален: повтор проверки его не создаёт (ADR-0003, REQ-REL-001).
 */
public record Notification(long id, long userId, long planItemId, int cycleNo, MaintenanceStatus status,
                           String message, Instant createdAt, boolean read) {

    public Notification withId(long newId) {
        return new Notification(newId, userId, planItemId, cycleNo, status, message, createdAt, read);
    }

    public Notification markRead() {
        return new Notification(id, userId, planItemId, cycleNo, status, message, createdAt, true);
    }

    /** Ключ идемпотентности – ограничение notification_once_uk в V1__init.sql. */
    public boolean sameEvent(Notification other) {
        return planItemId == other.planItemId && cycleNo == other.cycleNo && status == other.status;
    }
}

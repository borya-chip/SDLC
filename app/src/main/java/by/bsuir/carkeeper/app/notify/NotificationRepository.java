package by.bsuir.carkeeper.app.notify;

import java.util.List;
import java.util.Optional;

public interface NotificationRepository {

    /**
     * Сохраняет событие, если события с тем же ключом (позиция, цикл, статус) ещё нет:
     * в PostgreSQL – {@code INSERT … ON CONFLICT DO NOTHING}. Пусто – событие уже было.
     */
    Optional<Notification> insertNotification(Notification notification);

    Notification saveNotification(Notification notification);

    Optional<Notification> findNotification(long id);

    /** Уведомления пользователя, новые сверху. */
    List<Notification> findNotifications(long userId);
}

package by.bsuir.carkeeper.app.notify;

import by.bsuir.carkeeper.app.access.UserAccount;
import by.bsuir.carkeeper.app.access.UserRepository;
import by.bsuir.carkeeper.app.common.NotFoundException;

import java.util.List;

/** UC-15 «Работать с уведомлениями» (REQ-FUNC-012) и отключение писем (REQ-FUNC-011). */
public class NotificationService {

    private final NotificationRepository notifications;
    private final UserRepository users;

    public NotificationService(NotificationRepository notifications, UserRepository users) {
        this.notifications = notifications;
        this.users = users;
    }

    /** Список на панели, новые сверху; пустой список – «Новых уведомлений нет». */
    public List<Notification> list(long ownerId) {
        return notifications.findNotifications(ownerId);
    }

    /** Счётчик на панели равен числу непрочитанных уведомлений. */
    public long unreadCount(long ownerId) {
        return notifications.findNotifications(ownerId).stream().filter(n -> !n.read()).count();
    }

    /** Отметка «прочитано» не влияет на доставку письма; чужое уведомление – 404 (REQ-SEC-003). */
    public Notification markRead(long ownerId, long notificationId) {
        Notification n = notifications.findNotification(notificationId)
                .filter(x -> x.userId() == ownerId)
                .orElseThrow(() -> new NotFoundException("уведомление " + notificationId));
        return n.read() ? n : notifications.saveNotification(n.markRead());
    }

    public UserAccount setMailEnabled(long ownerId, boolean enabled) {
        UserAccount user = users.findUser(ownerId).orElseThrow(() -> new NotFoundException("пользователь " + ownerId));
        return users.saveUser(user.withMailEnabled(enabled));
    }
}

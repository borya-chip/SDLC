package by.bsuir.carkeeper.app.access;

import by.bsuir.carkeeper.core.Thresholds;

/** Учётная запись: e-mail уникален, пароль хранится только хешем bcrypt (REQ-SEC-001). */
public record UserAccount(long id, String email, String passwordHash, Role role,
                          Thresholds thresholds, boolean mailEnabled) {

    public UserAccount withId(long newId) {
        return new UserAccount(newId, email, passwordHash, role, thresholds, mailEnabled);
    }

    public UserAccount withThresholds(Thresholds newThresholds) {
        return new UserAccount(id, email, passwordHash, role, newThresholds, mailEnabled);
    }

    /** Отключение писем-напоминаний (REQ-FUNC-011): уведомления на панели остаются. */
    public UserAccount withMailEnabled(boolean enabled) {
        return new UserAccount(id, email, passwordHash, role, thresholds, enabled);
    }
}

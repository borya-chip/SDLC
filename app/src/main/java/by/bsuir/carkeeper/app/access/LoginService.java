package by.bsuir.carkeeper.app.access;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** UC-02 «Войти в систему»: блокировка на 15 мин после 5 неудачных попыток (REQ-SEC-004). */
public class LoginService {

    static final int MAX_ATTEMPTS = 5;
    static final Duration LOCK = Duration.ofMinutes(15);

    public enum Outcome { SUCCESS, WRONG_CREDENTIALS, LOCKED }

    public record LoginResult(Outcome outcome, Optional<UserAccount> user) {
    }

    private record Attempts(int failed, Instant lockedUntil) {
    }

    private final UserRepository users;
    private final PasswordHasher hasher;
    private final Clock clock;
    private final Map<String, Attempts> attempts = new HashMap<>();

    public LoginService(UserRepository users, PasswordHasher hasher, Clock clock) {
        this.users = users;
        this.hasher = hasher;
        this.clock = clock;
    }

    public synchronized LoginResult login(String email, String password) {
        String key = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        Instant now = clock.instant();
        Attempts a = attempts.getOrDefault(key, new Attempts(0, null));
        if (a.lockedUntil() != null && now.isBefore(a.lockedUntil())) {
            return new LoginResult(Outcome.LOCKED, Optional.empty());
        }
        Optional<UserAccount> user = users.findUserByEmail(key)
                .filter(u -> password != null && hasher.matches(password, u.passwordHash()));
        if (user.isPresent()) {
            attempts.remove(key);
            return new LoginResult(Outcome.SUCCESS, user);
        }
        int failed = a.lockedUntil() != null ? 1 : a.failed() + 1;
        if (failed >= MAX_ATTEMPTS) {
            attempts.put(key, new Attempts(0, now.plus(LOCK)));
            return new LoginResult(Outcome.LOCKED, Optional.empty());
        }
        attempts.put(key, new Attempts(failed, null));
        return new LoginResult(Outcome.WRONG_CREDENTIALS, Optional.empty());
    }
}

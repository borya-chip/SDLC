package by.bsuir.carkeeper.app;

import by.bsuir.carkeeper.app.access.LoginService;
import by.bsuir.carkeeper.app.access.LoginService.Outcome;
import by.bsuir.carkeeper.app.access.Role;
import by.bsuir.carkeeper.app.access.UserAccount;
import by.bsuir.carkeeper.app.common.ValidationException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** UC-01, UC-02: REQ-FUNC-001, REQ-SEC-001, REQ-SEC-004, REQ-COMP-001. */
class AccessTest {

    private final Fixture f = new Fixture();
    private final LoginService login = new LoginService(f.store, f.hasher, f.clock);

    @Test
    void registersUserWithBcryptHash() {
        UserAccount u = f.registration.register(" Owner@Mail.BY ", "secret123", true);
        assertEquals("owner@mail.by", u.email());
        assertEquals(Role.USER, u.role());
        assertNotEquals("secret123", u.passwordHash());
        assertTrue(u.passwordHash().startsWith("$2a$10$"));
    }

    @Test
    void duplicateEmailRejected() {
        f.owner("a@mail.by");
        ValidationException e = assertThrows(ValidationException.class,
                () -> f.registration.register("A@mail.by", "other1234", true));
        assertEquals("Пользователь с таким e-mail уже существует", e.getMessage());
        assertEquals("email", e.field());
    }

    @Test
    void weakPasswordInvalidEmailAndMissingConsentRejected() {
        assertThrows(ValidationException.class, () -> f.registration.register("a@mail.by", "short1", true));
        assertThrows(ValidationException.class, () -> f.registration.register("a@mail.by", "onlyletters", true));
        assertThrows(ValidationException.class, () -> f.registration.register("a@mail.by", "12345678", true));
        assertThrows(ValidationException.class, () -> f.registration.register("not-an-email", "secret123", true));
        assertThrows(ValidationException.class, () -> f.registration.register(null, "secret123", true));
        assertThrows(ValidationException.class, () -> f.registration.register("a@mail.by", "secret123", false));
    }

    @Test
    void loginSucceedsWithRightPassword() {
        f.owner("a@mail.by");
        assertEquals(Outcome.SUCCESS, login.login("a@mail.by", "secret123").outcome());
        assertEquals(Outcome.WRONG_CREDENTIALS, login.login("a@mail.by", "wrong1234").outcome());
        assertEquals(Outcome.WRONG_CREDENTIALS, login.login("nobody@mail.by", "secret123").outcome());
    }

    @Test
    void fifthFailureLocksForFifteenMinutes() {
        f.owner("a@mail.by");
        for (int i = 0; i < 4; i++) {
            assertEquals(Outcome.WRONG_CREDENTIALS, login.login("a@mail.by", "wrong").outcome());
        }
        assertEquals(Outcome.LOCKED, login.login("a@mail.by", "wrong").outcome());
        assertEquals(Outcome.LOCKED, login.login("a@mail.by", "secret123").outcome());
        f.clock.advanceMinutes(14);
        assertEquals(Outcome.LOCKED, login.login("a@mail.by", "secret123").outcome());
        f.clock.advanceMinutes(1);
        assertEquals(Outcome.SUCCESS, login.login("a@mail.by", "secret123").outcome());
    }

    @Test
    void failureAfterLockExpiryStartsNewCount() {
        f.owner("a@mail.by");
        for (int i = 0; i < 5; i++) {
            login.login("a@mail.by", "wrong");
        }
        f.clock.advanceMinutes(15);
        assertEquals(Outcome.WRONG_CREDENTIALS, login.login("a@mail.by", "wrong").outcome());
        assertEquals(Outcome.WRONG_CREDENTIALS, login.login(null, null).outcome());
    }
}

package by.bsuir.carkeeper.app.access;

import by.bsuir.carkeeper.app.common.ValidationException;
import by.bsuir.carkeeper.core.Thresholds;

import java.util.Locale;
import java.util.regex.Pattern;

/** UC-01 «Зарегистрироваться» (REQ-FUNC-001, REQ-COMP-001). */
public class RegistrationService {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final UserRepository users;
    private final PasswordHasher hasher;

    public RegistrationService(UserRepository users, PasswordHasher hasher) {
        this.users = users;
        this.hasher = hasher;
    }

    public UserAccount register(String email, String password, boolean consent) {
        String normalized = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        if (!EMAIL.matcher(normalized).matches()) {
            throw new ValidationException("email", "Введите корректный e-mail");
        }
        if (!isStrong(password)) {
            throw new ValidationException("password", "Пароль – не менее 8 символов, буквы и цифры");
        }
        if (!consent) {
            throw new ValidationException("consent", "Нужно согласие на обработку персональных данных");
        }
        if (users.findUserByEmail(normalized).isPresent()) {
            throw new ValidationException("email", "Пользователь с таким e-mail уже существует");
        }
        return users.saveUser(new UserAccount(0, normalized, hasher.hash(password), Role.USER, Thresholds.DEFAULT, true));
    }

    static boolean isStrong(String password) {
        return password != null && password.length() >= 8
                && password.chars().anyMatch(Character::isLetter)
                && password.chars().anyMatch(Character::isDigit);
    }
}

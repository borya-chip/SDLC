package by.bsuir.carkeeper.app.access;

import org.mindrot.jbcrypt.BCrypt;

/** Хеширование паролей bcrypt со стоимостью 10 (REQ-SEC-001). */
public class PasswordHasher {

    static final int STRENGTH = 10;

    public String hash(String password) {
        return BCrypt.hashpw(password, BCrypt.gensalt(STRENGTH));
    }

    public boolean matches(String password, String hash) {
        return BCrypt.checkpw(password, hash);
    }
}

package by.bsuir.carkeeper.app.access;

import java.util.Optional;

public interface UserRepository {

    UserAccount saveUser(UserAccount user);

    Optional<UserAccount> findUser(long id);

    Optional<UserAccount> findUserByEmail(String email);
}

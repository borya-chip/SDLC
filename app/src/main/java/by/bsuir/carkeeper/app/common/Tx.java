package by.bsuir.carkeeper.app.common;

import java.util.function.Supplier;

/**
 * Граница транзакции (ADR-0002): всё внутри {@code work} сохраняется целиком или откатывается.
 * В приложении реализуется транзакцией PostgreSQL, в тестах – {@code MemoryStore}.
 */
public interface Tx {

    <T> T inTransaction(Supplier<T> work);
}

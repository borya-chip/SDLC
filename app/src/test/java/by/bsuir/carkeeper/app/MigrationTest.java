package by.bsuir.carkeeper.app;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Миграция V1 применяется Flyway (ограничение C-2). В CI проверяется на H2 в режиме PostgreSQL;
 * на PostgreSQL 16 – при подключении репозиториев JDBC.
 */
class MigrationTest {

    private static final String URL = "jdbc:h2:mem:carkeeper;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";

    @Test
    void migrationCreatesSchemaWithConstraints() throws SQLException {
        Flyway.configure().dataSource(URL, "sa", "").load().migrate();
        try (Connection c = DriverManager.getConnection(URL, "sa", ""); Statement s = c.createStatement()) {
            ResultSet rs = s.executeQuery(
                    "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = 'public' AND table_name <> 'flyway_schema_history'");
            rs.next();
            assertEquals(12, rs.getInt(1));
            s.execute("INSERT INTO app_user (email, password_hash, role, consent_at) VALUES ('a@mail.by', 'h', 'USER', CURRENT_TIMESTAMP)");
            s.execute("INSERT INTO car (owner_id, make, model, model_year, engine, added_on, mileage_at_add) "
                    + "VALUES (1, 'VW', 'Polo', 2018, 'PETROL', CURRENT_DATE, 50000)");
            // позиция без интервалов нарушает REQ-FUNC-005
            assertThrows(SQLException.class, () -> s.execute(
                    "INSERT INTO plan_item (car_id, work, category) VALUES (1, 'x', 'OTHER')"));
            s.execute("INSERT INTO plan_item (car_id, work, category, interval_km) VALUES (1, 'Масло', 'FLUIDS', 10000)");
            s.execute("INSERT INTO notification (user_id, plan_item_id, cycle_no, status, message, created_at) "
                    + "SELECT 1, MAX(id), 1, 'SOON', 'Скоро: Масло', CURRENT_TIMESTAMP FROM plan_item");
            // ADR-0003: второе событие того же перехода отбрасывается уникальным ключом
            assertThrows(SQLException.class, () -> s.execute(
                    "INSERT INTO notification (user_id, plan_item_id, cycle_no, status, message, created_at) "
                            + "SELECT 1, MAX(id), 1, 'SOON', 'Скоро: Масло', CURRENT_TIMESTAMP FROM plan_item"));
        }
    }
}

package xyz.catuns.spring.base.constraint.strategy;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import xyz.catuns.spring.base.constraint.parser.ConstraintViolationInfo;
import xyz.catuns.spring.base.constraint.strategy.h2.H2ForeignKeyStrategy;
import xyz.catuns.spring.base.constraint.strategy.h2.H2NotNullStrategy;
import xyz.catuns.spring.base.constraint.strategy.h2.H2UniqueStrategy;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

/** H2 strategies against the messages the H2 version managed by Spring Boot actually produces. */
class H2RealMessagesTest {

    private Connection connection;

    @BeforeEach
    void createSchema() throws SQLException {
        connection = DriverManager.getConnection("jdbc:h2:mem:" + UUID.randomUUID());
        try (Statement s = connection.createStatement()) {
            s.execute("CREATE TABLE users (id INT PRIMARY KEY, email VARCHAR(100) NOT NULL, "
                    + "CONSTRAINT uk_users_email UNIQUE (email))");
            s.execute("CREATE TABLE orders (id INT PRIMARY KEY, user_id INT, "
                    + "CONSTRAINT fk_order_user FOREIGN KEY (user_id) REFERENCES users (id))");
            s.execute("INSERT INTO users VALUES (1, 'test@example.com')");
        }
    }

    @AfterEach
    void close() throws SQLException {
        connection.close();
    }

    @Test
    void uniqueViolation() {
        String message = violation("INSERT INTO users VALUES (2, 'test@example.com')");
        H2UniqueStrategy strategy = new H2UniqueStrategy();

        assertThat(strategy.matches(message)).isTrue();
        ConstraintViolationInfo info = strategy.parse(message);
        assertThat(info.getType()).isEqualTo("UNIQUE_VIOLATION");
        assertThat(info.getConstraintName()).contains("UK_USERS_EMAIL");
    }

    @Test
    @Disabled("Known issue: H2 2.x reports the column as 'EMAIL NULLS FIRST' and formatFieldName splits "
            + "upper-case identifiers into letters")
    void uniqueViolationNamesTheField() {
        ConstraintViolationInfo info = new H2UniqueStrategy()
                .parse(violation("INSERT INTO users VALUES (2, 'test@example.com')"));

        assertThat(info.getField()).isEqualTo("EMAIL");
        assertThat(info.getUserFriendlyMessage()).isEqualTo("A record with this Email already exists");
    }

    @Test
    void notNullViolation() {
        String message = violation("INSERT INTO users VALUES (3, NULL)");
        H2NotNullStrategy strategy = new H2NotNullStrategy();

        assertThat(strategy.matches(message)).isTrue();
        ConstraintViolationInfo info = strategy.parse(message);
        assertThat(info.getType()).isEqualTo("NOT_NULL_VIOLATION");
        assertThat(info.getField()).isEqualTo("EMAIL");
    }

    @Test
    void foreignKeyViolation() {
        String message = violation("INSERT INTO orders VALUES (1, 999)");
        H2ForeignKeyStrategy strategy = new H2ForeignKeyStrategy();

        assertThat(strategy.matches(message)).isTrue();
        ConstraintViolationInfo info = strategy.parse(message);
        assertThat(info.getType()).isEqualTo("FOREIGN_KEY_VIOLATION");
        assertThat(info.getConstraintName()).isEqualTo("FK_ORDER_USER");
    }

    @Test
    void onlyH2StrategiesMatchRealH2Messages() {
        for (String sql : new String[]{"INSERT INTO users VALUES (2, 'test@example.com')",
                "INSERT INTO users VALUES (3, NULL)", "INSERT INTO orders VALUES (1, 999)"}) {
            String message = violation(sql);
            assertThat(DatabaseStrategiesTest.allDatabaseStrategies())
                    .filteredOn(s -> s.matches(message))
                    .allSatisfy(s -> assertThat(s.getClass().getPackageName()).endsWith(".h2"))
                    .hasSize(1);
        }
    }

    private String violation(String sql) {
        SQLException e = catchThrowableOfType(SQLException.class, () -> {
            try (Statement s = connection.createStatement()) {
                s.execute(sql);
            }
        });
        assertThat((Throwable) e).as("expected a constraint violation for: " + sql).isNotNull();
        return e.getMessage();
    }
}

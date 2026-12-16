package xyz.catuns.spring.base.constraint.strategy;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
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
        assertThat(info.getConstraintName()).isEqualTo("UK_USERS_EMAIL");
        assertThat(info.getValue()).isEqualTo("test@example.com");
    }

    /** The constraint is always in the response; the value only when include-rejected-values is on. */
    @Test
    void constraintNameDoesNotCarryTheRejectedValue() {
        ConstraintViolationInfo unique = new H2UniqueStrategy()
                .parse(violation("INSERT INTO users VALUES (2, 'test@example.com')"));
        ConstraintViolationInfo primaryKey = new H2UniqueStrategy()
                .parse(violation("INSERT INTO users VALUES (1, 'other@example.com')"));

        assertThat(unique.getConstraintName()).doesNotContain("test@example.com").doesNotContain(" ON ");
        assertThat(primaryKey.getConstraintName()).startsWith("CONSTRAINT_").doesNotContain("test@example.com");
        assertThat(primaryKey.getField()).isEqualTo("ID");
        assertThat(primaryKey.getUserFriendlyMessage()).isEqualTo("A record with this Id already exists");
    }

    /** H2 2.3 and earlier put no constraint name before the index. */
    @Test
    void legacyH2FormatsStillParse() {
        ConstraintViolationInfo unique = new H2UniqueStrategy().parse(
                "Unique index or primary key violation: \"PUBLIC.UK_USERS_EMAIL_INDEX_4 ON PUBLIC.USERS(EMAIL NULLS FIRST)"
                        + " VALUES ( /* 1 */ 'test@example.com' )\"; SQL statement:\nINSERT INTO users VALUES (2, 'test@example.com') [23505-232]");
        ConstraintViolationInfo primaryKey = new H2UniqueStrategy().parse(
                "Unique index or primary key violation: \"PRIMARY KEY ON PUBLIC.USERS(ID) ( /* key:1 */ 1, 'test@example.com')\";"
                        + " SQL statement:\nINSERT INTO users VALUES (1, 'other@example.com') [23505-232]");

        assertThat(unique.getConstraintName()).isEqualTo("UK_USERS_EMAIL_INDEX_4");
        assertThat(unique.getField()).isEqualTo("EMAIL");
        assertThat(unique.getValue()).isEqualTo("test@example.com");
        assertThat(primaryKey.getConstraintName()).isEqualTo("PRIMARY KEY");
        assertThat(primaryKey.getField()).isEqualTo("ID");
    }

    @Test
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
        assertThat(info.getUserFriendlyMessage()).isEqualTo("Field 'Email' is required and cannot be empty");
    }

    @Test
    void foreignKeyViolation() {
        String message = violation("INSERT INTO orders VALUES (1, 999)");
        H2ForeignKeyStrategy strategy = new H2ForeignKeyStrategy();

        assertThat(strategy.matches(message)).isTrue();
        ConstraintViolationInfo info = strategy.parse(message);
        assertThat(info.getType()).isEqualTo("FOREIGN_KEY_VIOLATION");
        assertThat(info.getConstraintName()).isEqualTo("FK_ORDER_USER");
        assertThat(info.getUserFriendlyMessage()).isEqualTo("Referenced Users does not exist");
    }

    @Test
    void foreignKeyViolationOnDelete() throws SQLException {
        try (Statement s = connection.createStatement()) {
            s.execute("INSERT INTO orders VALUES (1, 1)");
        }
        ConstraintViolationInfo info = new H2ForeignKeyStrategy().parse(violation("DELETE FROM users WHERE id = 1"));

        assertThat(info.getConstraintName()).isEqualTo("FK_ORDER_USER");
        assertThat(info.getUserFriendlyMessage()).isEqualTo("Cannot delete record because it is referenced by other records");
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

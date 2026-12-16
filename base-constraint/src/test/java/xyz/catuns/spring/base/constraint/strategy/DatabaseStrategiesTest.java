package xyz.catuns.spring.base.constraint.strategy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import xyz.catuns.spring.base.constraint.parser.ConstraintViolationInfo;
import xyz.catuns.spring.base.constraint.parser.ConstraintViolationStrategy;
import xyz.catuns.spring.base.constraint.strategy.base.BaseConstraintStrategy;
import xyz.catuns.spring.base.constraint.strategy.h2.H2ForeignKeyStrategy;
import xyz.catuns.spring.base.constraint.strategy.h2.H2NotNullStrategy;
import xyz.catuns.spring.base.constraint.strategy.h2.H2UniqueStrategy;
import xyz.catuns.spring.base.constraint.strategy.mysql.MariaDBUniqueStrategy;
import xyz.catuns.spring.base.constraint.strategy.mysql.MySQLDuplicateEntryStrategy;
import xyz.catuns.spring.base.constraint.strategy.mysql.MySQLForeignKeyStrategy;
import xyz.catuns.spring.base.constraint.strategy.mysql.MySQLNotNullStrategy;
import xyz.catuns.spring.base.constraint.strategy.oracle.OracleCheckStrategy;
import xyz.catuns.spring.base.constraint.strategy.oracle.OracleForeignKeyStrategy;
import xyz.catuns.spring.base.constraint.strategy.oracle.OracleNotNullStrategy;
import xyz.catuns.spring.base.constraint.strategy.oracle.OracleUniqueStrategy;
import xyz.catuns.spring.base.constraint.strategy.postgresql.PostgreSQLCheckStrategy;
import xyz.catuns.spring.base.constraint.strategy.postgresql.PostgreSQLForeignKeyStrategy;
import xyz.catuns.spring.base.constraint.strategy.postgresql.PostgreSQLNotNullStrategy;
import xyz.catuns.spring.base.constraint.strategy.postgresql.PostgreSQLUniqueStrategy;
import xyz.catuns.spring.base.constraint.strategy.sqlserver.SQLServerForeignKeyStrategy;
import xyz.catuns.spring.base.constraint.strategy.sqlserver.SQLServerNotNullStrategy;
import xyz.catuns.spring.base.constraint.strategy.sqlserver.SQLServerUniqueStrategy;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Each database strategy against the driver messages it documents. Messages follow the
 * real driver formats (PostgreSQL 13+, MySQL 8, Oracle, SQL Server). H2 is covered with
 * real messages in {@link H2RealMessagesTest}.
 */
class DatabaseStrategiesTest {

    record Case(String name, ConstraintViolationStrategy strategy, String message, String type,
                String constraint, String field, String value, String userMessage) {
        @Override
        public String toString() {
            return name;
        }
    }

    static final String PG_UNIQUE = "ERROR: duplicate key value violates unique constraint \"users_email_key\"\n"
            + "  Detail: Key (email)=(test@example.com) already exists.";
    static final String PG_NOT_NULL = "ERROR: null value in column \"email\" of relation \"users\" violates not-null constraint\n"
            + "  Detail: Failing row contains (1, null).";
    static final String PG_CHECK = "ERROR: new row for relation \"users\" violates check constraint \"check_age\"\n"
            + "  Detail: Failing row contains (1, -5).";
    static final String PG_FK = "ERROR: insert or update on table \"orders\" violates foreign key constraint \"fk_order_user\"\n"
            + "  Detail: Key (user_id)=(999) is not present in table \"users\".";
    static final String PG_FK_DELETE = "ERROR: update or delete on table \"users\" violates foreign key constraint "
            + "\"fk_order_user\" on table \"orders\"\n  Detail: Key (id)=(1) is still referenced from table \"orders\".";
    static final String MYSQL_DUPLICATE = "Duplicate entry 'test@example.com' for key 'users.email'";
    static final String MYSQL_FK_CHILD = "Cannot add or update a child row: a foreign key constraint fails "
            + "(`shop`.`orders`, CONSTRAINT `fk_order_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`))";
    static final String MYSQL_FK_PARENT = "Cannot delete or update a parent row: a foreign key constraint fails "
            + "(`shop`.`orders`, CONSTRAINT `fk_order_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`))";
    static final String MYSQL_NOT_NULL = "Column 'email' cannot be null";
    static final String MARIADB_CONSTRAINT = "Duplicate entry 'test@example.com' for constraint 'users_email'";
    static final String ORACLE_UNIQUE = "ORA-00001: unique constraint (APP.UK_USERS_EMAIL) violated";
    static final String ORACLE_FK_PARENT = "ORA-02291: integrity constraint (APP.FK_ORDER_USER) violated - parent key not found";
    static final String ORACLE_FK_CHILD = "ORA-02292: integrity constraint (APP.FK_ORDER_USER) violated - child record found";
    static final String ORACLE_NOT_NULL = "ORA-01400: cannot insert NULL into (\"APP\".\"USERS\".\"EMAIL\")";
    static final String ORACLE_CHECK = "ORA-02290: check constraint (APP.CHK_AGE) violated";
    static final String SQLSERVER_UNIQUE = "Violation of UNIQUE KEY constraint 'UQ_Users_Email'. Cannot insert duplicate key "
            + "in object 'dbo.Users'. The duplicate key value is (test@example.com).";
    static final String SQLSERVER_FK = "The INSERT statement conflicted with the FOREIGN KEY constraint \"FK_Order_User\". "
            + "The conflict occurred in database \"MyDB\", table \"dbo.Users\", column 'Id'.";
    static final String SQLSERVER_NOT_NULL = "Cannot insert the value NULL into column 'Email', table 'MyDB.dbo.Users'; "
            + "column does not allow nulls. INSERT fails.";

    static Stream<Case> cases() {
        return Stream.of(
                new Case("postgresql unique", new PostgreSQLUniqueStrategy(), PG_UNIQUE, "UNIQUE_VIOLATION",
                        "users_email_key", "email", "test@example.com", "A record with this Email already exists"),
                new Case("postgresql not-null", new PostgreSQLNotNullStrategy(), PG_NOT_NULL, "NOT_NULL_VIOLATION",
                        null, "email", null, "Field 'Email' is required and cannot be empty"),
                new Case("postgresql check", new PostgreSQLCheckStrategy(), PG_CHECK, "CHECK_VIOLATION",
                        "check_age", null, null, "Data validation failed: Check Age"),
                new Case("mysql duplicate", new MySQLDuplicateEntryStrategy(), MYSQL_DUPLICATE, "UNIQUE_VIOLATION",
                        "users.email", "email", "test@example.com", "A record with this Email already exists"),
                new Case("mysql fk child", new MySQLForeignKeyStrategy(), MYSQL_FK_CHILD, "FOREIGN_KEY_VIOLATION",
                        "fk_order_user", null, null, "Referenced record does not exist"),
                new Case("mysql fk parent", new MySQLForeignKeyStrategy(), MYSQL_FK_PARENT, "FOREIGN_KEY_VIOLATION",
                        "fk_order_user", null, null, "Cannot delete record because it is referenced by other records"),
                new Case("mysql not-null", new MySQLNotNullStrategy(), MYSQL_NOT_NULL, "NOT_NULL_VIOLATION",
                        null, "email", null, "Field 'Email' is required and cannot be empty"),
                new Case("mariadb for key", new MariaDBUniqueStrategy(), MYSQL_DUPLICATE, "UNIQUE_VIOLATION",
                        "users.email", "email", "test@example.com", "A record with this Email already exists"),
                new Case("mariadb for constraint", new MariaDBUniqueStrategy(), MARIADB_CONSTRAINT, "UNIQUE_VIOLATION",
                        "users_email", "users_email", "test@example.com", "A record with this Users Email already exists"),
                new Case("oracle fk parent", new OracleForeignKeyStrategy(), ORACLE_FK_PARENT, "FOREIGN_KEY_VIOLATION",
                        "FK_ORDER_USER", null, null, "Referenced record does not exist"),
                new Case("oracle fk child", new OracleForeignKeyStrategy(), ORACLE_FK_CHILD, "FOREIGN_KEY_VIOLATION",
                        "FK_ORDER_USER", null, null, "Cannot delete record because it is referenced by other records"),
                new Case("sqlserver unique", new SQLServerUniqueStrategy(), SQLSERVER_UNIQUE, "UNIQUE_VIOLATION",
                        "UQ_Users_Email", "Email", "test@example.com", "A record with this Email already exists"),
                new Case("sqlserver not-null", new SQLServerNotNullStrategy(), SQLSERVER_NOT_NULL, "NOT_NULL_VIOLATION",
                        null, "Email", null, "Field 'Email' is required and cannot be empty")
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("cases")
    void parsesDocumentedMessage(Case c) {
        assertThat(c.strategy().matches(c.message())).as("matches").isTrue();

        ConstraintViolationInfo info = c.strategy().parse(c.message());

        assertThat(info.getType()).as("type").isEqualTo(c.type());
        assertThat(info.getConstraintName()).as("constraint").isEqualTo(c.constraint());
        assertThat(info.getField()).as("field").isEqualTo(c.field());
        assertThat(info.getValue()).as("value").isEqualTo(c.value());
        assertThat(info.getUserFriendlyMessage()).as("user message").isEqualTo(c.userMessage());
    }

    /** Several databases' strategies can be registered at once (e.g. H2 for tests next to PostgreSQL). */
    @ParameterizedTest(name = "{0}")
    @MethodSource("cases")
    void onlyTheOwningDatabaseFamilyMatches(Case c) {
        String family = c.strategy().getClass().getPackageName();

        List<String> matching = allDatabaseStrategies().stream()
                .filter(s -> s.matches(c.message()))
                .map(s -> s.getClass().getPackageName())
                .distinct()
                .toList();

        assertThat(matching).containsExactly(family);
    }

    @Test
    void postgresqlForeignKeyNamesTheReferencedTable() {
        ConstraintViolationInfo info = new PostgreSQLForeignKeyStrategy().parse(PG_FK);

        assertThat(info.getConstraintName()).isEqualTo("fk_order_user");
        assertThat(info.getField()).isEqualTo("user_id");
        assertThat(info.getValue()).isEqualTo("999");
        assertThat(info.getUserFriendlyMessage()).isEqualTo("Referenced Users does not exist");
    }

    @Test
    void upperCaseIdentifiersAreFormattedAsWords() {
        assertThat(new OracleUniqueStrategy().parse(ORACLE_UNIQUE).getUserFriendlyMessage())
                .isEqualTo("A record with this Email already exists");
        assertThat(new OracleNotNullStrategy().parse(ORACLE_NOT_NULL).getUserFriendlyMessage())
                .isEqualTo("Field 'Email' is required and cannot be empty");
        assertThat(new OracleCheckStrategy().parse(ORACLE_CHECK).getUserFriendlyMessage())
                .isEqualTo("Data validation failed: Chk Age");
    }

    @Test
    void postgresqlForeignKeyOnDeleteSaysTheRecordIsReferenced() {
        PostgreSQLForeignKeyStrategy strategy = new PostgreSQLForeignKeyStrategy();
        assertThat(strategy.matches(PG_FK_DELETE)).isTrue();

        ConstraintViolationInfo info = strategy.parse(PG_FK_DELETE);

        assertThat(info.getConstraintName()).isEqualTo("fk_order_user");
        assertThat(info.getUserFriendlyMessage()).isEqualTo("Cannot delete record because it is referenced by other records");
    }

    @Test
    void sqlServerReferencedTableDropsTheSchema() {
        assertThat(new SQLServerForeignKeyStrategy().parse(SQLSERVER_FK).getUserFriendlyMessage())
                .isEqualTo("Referenced Users does not exist");
    }

    @ParameterizedTest
    @CsvSource({
            "email,           Email",
            "user_email,      User Email",
            "userEmail,       User Email",
            "USER_EMAIL,      User Email",
            "EMAIL,           Email",
            "UQ_Users_Email,  Uq Users Email",
            "PUBLIC.USERS,    Users",
            "dbo.Users,       Users",
            "address2Line,    Address2 Line",
    })
    void formatsIdentifiersAsWords(String identifier, String expected) {
        assertThat(new FieldNameFormatter().format(identifier)).isEqualTo(expected);
    }

    /** Exposes the protected formatter. */
    static class FieldNameFormatter extends BaseConstraintStrategy {
        String format(String field) {
            return formatFieldName(field);
        }

        @Override
        public boolean matches(String message) {
            return false;
        }

        @Override
        public ConstraintViolationInfo parse(String message) {
            return null;
        }
    }

    @Test
    void oracleExtractsConstraintAndField() {
        ConstraintViolationInfo unique = new OracleUniqueStrategy().parse(ORACLE_UNIQUE);
        assertThat(unique.getConstraintName()).isEqualTo("UK_USERS_EMAIL");
        assertThat(unique.getField()).isEqualTo("EMAIL");

        assertThat(new OracleNotNullStrategy().parse(ORACLE_NOT_NULL).getField()).isEqualTo("EMAIL");
        assertThat(new OracleCheckStrategy().parse(ORACLE_CHECK).getConstraintName()).isEqualTo("CHK_AGE");
    }

    @Test
    void sqlServerForeignKeyNamesTheReferencedTable() {
        ConstraintViolationInfo info = new SQLServerForeignKeyStrategy().parse(SQLSERVER_FK);

        assertThat(info.getType()).isEqualTo("FOREIGN_KEY_VIOLATION");
        assertThat(info.getConstraintName()).isEqualTo("FK_Order_User");
    }

    static List<ConstraintViolationStrategy> allDatabaseStrategies() {
        return List.of(
                new PostgreSQLUniqueStrategy(), new PostgreSQLForeignKeyStrategy(), new PostgreSQLNotNullStrategy(),
                new PostgreSQLCheckStrategy(), new MySQLDuplicateEntryStrategy(), new MySQLForeignKeyStrategy(),
                new MySQLNotNullStrategy(), new MariaDBUniqueStrategy(), new OracleUniqueStrategy(),
                new OracleForeignKeyStrategy(), new OracleNotNullStrategy(), new OracleCheckStrategy(),
                new SQLServerUniqueStrategy(), new SQLServerForeignKeyStrategy(), new SQLServerNotNullStrategy(),
                new H2UniqueStrategy(), new H2ForeignKeyStrategy(), new H2NotNullStrategy());
    }
}

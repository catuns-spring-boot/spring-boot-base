package xyz.catuns.spring.base.constraint.strategy.postgresql;

import xyz.catuns.spring.base.constraint.parser.ConstraintViolationInfo;
import xyz.catuns.spring.base.constraint.strategy.base.BaseConstraintStrategy;

/**
 * PostgreSQL, parent missing:
 * insert or update on table "orders" violates foreign key constraint "fk_order_user"
 * Detail: Key (user_id)=(999) is not present in table "users".
 * <p>
 * PostgreSQL, still referenced:
 * update or delete on table "users" violates foreign key constraint "fk_order_user" on table "orders"
 * Detail: Key (id)=(1) is still referenced from table "orders".
 */
public class PostgreSQLForeignKeyStrategy extends BaseConstraintStrategy {

    @Override
    public boolean matches(String message) {
        return message.contains("violates foreign key constraint");
    }

    @Override
    public ConstraintViolationInfo parse(String message) {
        String constraintName = extractBetween(message, "constraint \"", "\"");
        String field = extractBetween(message, "Key (", ")");
        String value = extractBetween(message, ")=(", ")");
        // The first 'table "' names the table being written, so read the Detail line
        String referencedTable = extractBetween(message, "is not present in table \"", "\"");

        String userMessage;
        if (message.contains("is still referenced from table")) {
            userMessage = "Cannot delete record because it is referenced by other records";
        } else if (referencedTable != null) {
            userMessage = String.format("Referenced %s does not exist", formatFieldName(referencedTable));
        } else {
            userMessage = "Referenced record does not exist";
        }

        return new ConstraintViolationInfo(
                "FOREIGN_KEY_VIOLATION",
                constraintName,
                field,
                value,
                userMessage
        );
    }
}

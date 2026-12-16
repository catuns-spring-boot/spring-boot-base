package xyz.catuns.spring.base.constraint.strategy.h2;

import xyz.catuns.spring.base.constraint.parser.ConstraintViolationInfo;
import xyz.catuns.spring.base.constraint.strategy.base.BaseConstraintStrategy;

/**
 * H2: Referential integrity constraint violation:
 * "FK_ORDER_USER: PUBLIC.ORDERS FOREIGN KEY(USER_ID) REFERENCES PUBLIC.USERS(ID) (999)"; SQL statement: ... [23506-232]
 * <p>
 * H2 uses the same text whether the parent is missing (error 23506) or the row is still
 * referenced by a child on delete (error 23503); only the error code tells them apart.
 */
public class H2ForeignKeyStrategy extends BaseConstraintStrategy {

    @Override
    public boolean matches(String message) {
        return message.contains("Referential integrity constraint violation");
    }

    @Override
    public ConstraintViolationInfo parse(String message) {
        String constraintName = extractBetween(message, "\"", ":");
        String referencedTable = extractWithRegex(message, "REFERENCES\\s+([\\w.]+)\\(");

        String userMessage;
        if (message.contains("[23503-")) {
            userMessage = "Cannot delete record because it is referenced by other records";
        } else if (referencedTable != null) {
            userMessage = String.format("Referenced %s does not exist", formatFieldName(referencedTable));
        } else {
            userMessage = "Referenced record does not exist";
        }

        return new ConstraintViolationInfo(
                "FOREIGN_KEY_VIOLATION",
                constraintName,
                null,
                null,
                userMessage
        );
    }
}

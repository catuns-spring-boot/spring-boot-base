package xyz.catuns.spring.base.constraint.strategy.h2;

import xyz.catuns.spring.base.constraint.parser.ConstraintViolationInfo;
import xyz.catuns.spring.base.constraint.strategy.base.BaseConstraintStrategy;

/**
 * H2 2.x: Unique index or primary key violation:
 * "PUBLIC.UK_USERS_EMAIL_INDEX_4 ON PUBLIC.USERS(EMAIL NULLS FIRST) VALUES ( /* 1 *&#47; 'test@example.com' )"
 * <p>
 * Primary key: "PRIMARY KEY ON PUBLIC.USERS(ID) ( /* key:1 *&#47; 1, 'test@example.com')"
 */
public class H2UniqueStrategy extends BaseConstraintStrategy {

    @Override
    public boolean matches(String message) {
        return message.contains("Unique index or primary key violation");
    }

    @Override
    public ConstraintViolationInfo parse(String message) {
        // The quoted part carries the rejected value, so only the index name is reported as the constraint
        String detail = extractBetween(message, "\"", "\"");

        String index = detail != null && detail.contains(" ON ")
                ? detail.substring(0, detail.indexOf(" ON "))
                : null;
        String constraint = index != null ? index.substring(index.lastIndexOf('.') + 1) : null;

        // First indexed column, without H2 2.x ordering keywords (NULLS FIRST, ASC, DESC)
        String columns = detail != null ? extractBetween(detail, "(", ")") : null;
        String field = columns != null && !columns.isBlank()
                ? columns.split(",")[0].trim().split("\\s+")[0]
                : null;

        String value = detail != null
                ? extractWithRegex(detail, "VALUES \\( /\\* \\d+ \\*/ '?(.*?)'? \\)$")
                : null;

        String userMessage = field != null
                ? String.format("A record with this %s already exists", formatFieldName(field))
                : "This record already exists";

        return new ConstraintViolationInfo(
                "UNIQUE_VIOLATION",
                constraint,
                field,
                value,
                userMessage
        );
    }
}

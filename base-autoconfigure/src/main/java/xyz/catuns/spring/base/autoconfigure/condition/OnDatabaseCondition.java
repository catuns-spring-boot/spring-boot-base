package xyz.catuns.spring.base.autoconfigure.condition;

import org.springframework.boot.autoconfigure.condition.ConditionOutcome;
import org.springframework.boot.autoconfigure.condition.SpringBootCondition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.core.type.AnnotatedTypeMetadata;
import org.springframework.util.ClassUtils;

import java.util.List;
import java.util.Locale;

/**
 * Matches when the application uses a given database: its {@code spring.datasource.url} names the
 * database (also through wrappers such as {@code jdbc:tc:postgresql:} or {@code jdbc:p6spy:mysql:}),
 * or its JDBC driver is on the classpath.
 * <p>
 * Detection never touches the {@code DataSource}: conditions are evaluated while bean definitions
 * are still being registered, so fetching it would create it early and open a connection at startup.
 * Matching more than one database is harmless, as each strategy only matches its own messages.
 */
public abstract class OnDatabaseCondition extends SpringBootCondition {

    static final String DATASOURCE_URL = "spring.datasource.url";

    /** Database names as they appear in a JDBC URL ({@code jdbc:<identifier>:...}). */
    protected abstract List<String> getDatabaseIdentifiers();

    protected abstract List<String> getDriverClassNames();

    @Override
    public ConditionOutcome getMatchOutcome(ConditionContext context, AnnotatedTypeMetadata metadata) {
        String url = context.getEnvironment().getProperty(DATASOURCE_URL);
        if (url != null) {
            String lowerUrl = url.toLowerCase(Locale.ROOT);
            for (String identifier : getDatabaseIdentifiers()) {
                if (lowerUrl.contains(":" + identifier.toLowerCase(Locale.ROOT) + ":")) {
                    // The URL itself is not logged: it may carry credentials
                    return ConditionOutcome.match(DATASOURCE_URL + " names '" + identifier + "'");
                }
            }
        }

        for (String driverClassName : getDriverClassNames()) {
            if (ClassUtils.isPresent(driverClassName, context.getClassLoader())) {
                return ConditionOutcome.match(
                        "Database driver class '" + driverClassName + "' found on classpath"
                );
            }
        }

        return ConditionOutcome.noMatch(
                "No matching database detected for identifiers: " + getDatabaseIdentifiers()
        );
    }
}

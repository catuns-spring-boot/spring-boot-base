package xyz.catuns.spring.base.constraint.parser;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import xyz.catuns.spring.base.constraint.strategy.generic.GenericStrategy;
import xyz.catuns.spring.base.constraint.strategy.postgresql.PostgreSQLUniqueStrategy;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ConstraintViolationParserTest {

    private static final String PG_UNIQUE =
            "ERROR: duplicate key value violates unique constraint \"users_email_key\"\n"
                    + "  Detail: Key (email)=(test@example.com) already exists.";

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void blankMessageReturnsDefault(String message) {
        ConstraintViolationInfo info = new ConstraintViolationParser(List.of(new GenericStrategy())).parse(message);

        assertThat(info.getType()).isEqualTo("DATA_INTEGRITY_VIOLATION");
        assertThat(info.getUserFriendlyMessage()).isEqualTo("Data integrity constraint violated. Please check your input data.");
    }

    @Test
    void firstMatchingStrategyWins() {
        ConstraintViolationParser parser = new ConstraintViolationParser(
                List.of(new PostgreSQLUniqueStrategy(), new GenericStrategy()));

        ConstraintViolationInfo info = parser.parse(PG_UNIQUE);

        assertThat(info.getField()).isEqualTo("email");
        assertThat(info.getConstraintName()).isEqualTo("users_email_key");
    }

    @Test
    void genericStrategyIsUsedWhenNothingSpecificMatches() {
        ConstraintViolationParser parser = new ConstraintViolationParser(
                List.of(new PostgreSQLUniqueStrategy(), new GenericStrategy()));

        ConstraintViolationInfo info = parser.parse("Some driver said: duplicate row");

        assertThat(info.getType()).isEqualTo("UNIQUE_VIOLATION");
        assertThat(info.getField()).isNull();
        assertThat(info.getUserFriendlyMessage()).isEqualTo("This record already exists in the database");
    }

    @Test
    void noMatchingStrategyReturnsDefault() {
        ConstraintViolationInfo info = new ConstraintViolationParser(List.of(new PostgreSQLUniqueStrategy()))
                .parse("unrelated");

        assertThat(info.getType()).isEqualTo("DATA_INTEGRITY_VIOLATION");
    }
}

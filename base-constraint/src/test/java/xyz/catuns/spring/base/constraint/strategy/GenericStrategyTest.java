package xyz.catuns.spring.base.constraint.strategy;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import xyz.catuns.spring.base.constraint.parser.ConstraintViolationInfo;
import xyz.catuns.spring.base.constraint.strategy.generic.GenericStrategy;

import static org.assertj.core.api.Assertions.assertThat;

class GenericStrategyTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            violates UNIQUE index           | UNIQUE_VIOLATION         | This record already exists in the database
            Duplicate row                   | UNIQUE_VIOLATION         | This record already exists in the database
            foreign key mismatch            | FOREIGN_KEY_VIOLATION    | Referenced record does not exist or is being used by other records
            column must not be NULL         | NOT_NULL_VIOLATION       | A required field is missing
            violates check constraint x     | CHECK_VIOLATION          | Data validation failed
            something else entirely         | DATA_INTEGRITY_VIOLATION | Data integrity constraint violated. Please check your input data.
            """)
    void classifiesByKeyword(String message, String type, String userMessage) {
        GenericStrategy strategy = new GenericStrategy();

        assertThat(strategy.matches(message)).isTrue();
        ConstraintViolationInfo info = strategy.parse(message);
        assertThat(info.getType()).isEqualTo(type);
        assertThat(info.getUserFriendlyMessage()).isEqualTo(userMessage);
        assertThat(info.getConstraintName()).isNull();
        assertThat(info.getField()).isNull();
        assertThat(info.getValue()).isNull();
    }
}

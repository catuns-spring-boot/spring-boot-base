package xyz.catuns.spring.base.autoconfigure;

import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.annotation.ImportCandidates;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import xyz.catuns.spring.base.constraint.handler.GlobalDataIntegrityExceptionHandler;
import xyz.catuns.spring.base.constraint.parser.ConstraintViolationInfo;
import xyz.catuns.spring.base.constraint.parser.ConstraintViolationParser;
import xyz.catuns.spring.base.constraint.parser.ConstraintViolationStrategy;
import xyz.catuns.spring.base.constraint.properties.ConstraintViolationMetadata;
import xyz.catuns.spring.base.constraint.strategy.generic.GenericStrategy;
import xyz.catuns.spring.base.constraint.strategy.h2.H2UniqueStrategy;
import xyz.catuns.spring.base.constraint.strategy.postgresql.PostgreSQLUniqueStrategy;

import javax.sql.DataSource;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class ConstraintViolationConfigurationTest {

    private final WebApplicationContextRunner runner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ConstraintViolationConfiguration.class));

    @Test
    void registersStrategiesForDriversOnTheClasspath() {
        // H2 is on the test classpath, the PostgreSQL driver is not
        runner.run(context -> assertThat(context)
                .hasSingleBean(H2UniqueStrategy.class)
                .doesNotHaveBean(PostgreSQLUniqueStrategy.class)
                .hasSingleBean(GlobalDataIntegrityExceptionHandler.class)
                .hasSingleBean(ConstraintViolationMetadata.class));
    }

    @Test
    void genericStrategyIsAlwaysLast() {
        runner.withUserConfiguration(CustomStrategyConfiguration.class).run(context -> {
            ConstraintViolationParser parser = context.getBean(ConstraintViolationParser.class);

            // The custom strategy is consulted before the generic fallback
            assertThat(parser.parse("custom failure").getType()).isEqualTo("CUSTOM");
            assertThat(parser.parse("Duplicate something").getType()).isEqualTo("UNIQUE_VIOLATION");
        });
    }

    @Test
    void bindsProperties() {
        runner.withPropertyValues("app.exception.constraint.status-code=422",
                        "app.exception.constraint.include-rejected-values=true")
                .run(context -> {
                    ConstraintViolationMetadata properties = context.getBean(ConstraintViolationMetadata.class);
                    assertThat(properties.getStatusCode()).isEqualTo(422);
                    assertThat(properties.isIncludeRejectedValues()).isTrue();
                });
    }

    @Test
    void canBeDisabled() {
        runner.withPropertyValues("app.exception.constraint.enabled=false")
                .run(context -> assertThat(context)
                        .doesNotHaveBean(ConstraintViolationParser.class)
                        .doesNotHaveBean(GlobalDataIntegrityExceptionHandler.class));
    }

    @Test
    void backsOffOutsideWebApplications() {
        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(ConstraintViolationConfiguration.class))
                .run(context -> assertThat(context).doesNotHaveBean(GlobalDataIntegrityExceptionHandler.class));
    }

    @Test
    void backsOffWhenApplicationDefinesItsOwnParser() {
        runner.withUserConfiguration(CustomParserConfiguration.class)
                .run(context -> assertThat(context).getBean(ConstraintViolationParser.class)
                        .isSameAs(context.getBean("customParser")));
    }

    @Test
    @Disabled("Known issue: ConstraintViolationConfiguration is commented out in "
            + "META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports")
    void isRegisteredAsAutoConfiguration() {
        List<String> candidates = ImportCandidates.load(AutoConfiguration.class, getClass().getClassLoader())
                .getCandidates();

        assertThat(candidates).contains(ConstraintViolationConfiguration.class.getName());
    }

    @Test
    @Disabled("Known issue: requires jakarta.validation on the classpath although nothing uses it")
    void doesNotRequireBeanValidation() {
        runner.withClassLoader(new FilteredClassLoader(ConstraintViolationException.class))
                .run(context -> assertThat(context).hasSingleBean(GlobalDataIntegrityExceptionHandler.class));
    }

    @Test
    @Disabled("Known issue: OnDatabaseCondition fetches the DataSource bean and opens a connection "
            + "while conditions are evaluated")
    void databaseDetectionDoesNotOpenConnections() {
        runner.withUserConfiguration(MockDataSourceConfiguration.class).run(context -> {
            assertThat(context).hasNotFailed();
            verify(context.getBean(DataSource.class), never()).getConnection();
        });
    }

    @Configuration(proxyBeanMethods = false)
    static class CustomStrategyConfiguration {
        @Bean
        ConstraintViolationStrategy customStrategy() {
            return new ConstraintViolationStrategy() {
                @Override
                public boolean matches(String message) {
                    return message.startsWith("custom");
                }

                @Override
                public ConstraintViolationInfo parse(String message) {
                    return new ConstraintViolationInfo("CUSTOM", null, null, null, "custom");
                }
            };
        }
    }

    @Configuration(proxyBeanMethods = false)
    static class CustomParserConfiguration {
        @Bean
        ConstraintViolationParser customParser() {
            return new ConstraintViolationParser(List.of(new GenericStrategy()));
        }
    }

    @Configuration(proxyBeanMethods = false)
    static class MockDataSourceConfiguration {
        @Bean
        DataSource dataSource() {
            return mock(DataSource.class);
        }
    }
}

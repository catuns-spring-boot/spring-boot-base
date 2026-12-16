package xyz.catuns.spring.base.autoconfigure;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import xyz.catuns.spring.base.autoconfigure.properties.ExceptionHandlerProperties;
import xyz.catuns.spring.base.exception.handler.GlobalExceptionHandler;

import static org.assertj.core.api.Assertions.assertThat;

class ExceptionHandlerAutoConfigurationTest {

    static final ExceptionHandlerProperties DEFAULTS =
            new ExceptionHandlerProperties(true, false, false, false, true, true);

    private final WebApplicationContextRunner runner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ExceptionHandlerAutoConfiguration.class));

    @Test
    void registersHandlerInServletWebApplication() {
        runner.run(context -> assertThat(context)
                .hasSingleBean(GlobalExceptionHandler.class)
                .hasSingleBean(ExceptionHandlerProperties.class));
    }

    @Test
    void defaults() {
        runner.run(context -> assertThat(context.getBean(ExceptionHandlerProperties.class)).isEqualTo(DEFAULTS));
    }

    @Test
    void backsOffOutsideWebApplications() {
        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(ExceptionHandlerAutoConfiguration.class))
                .run(context -> assertThat(context).doesNotHaveBean(GlobalExceptionHandler.class));
    }

    @Test
    void canBeDisabled() {
        runner.withPropertyValues("base.exception.enabled=false")
                .run(context -> assertThat(context).doesNotHaveBean(GlobalExceptionHandler.class));
    }

    @Test
    void backsOffWhenApplicationDefinesItsOwnHandler() {
        runner.withUserConfiguration(CustomHandlerConfiguration.class)
                .run(context -> assertThat(context).getBean(GlobalExceptionHandler.class)
                        .isSameAs(context.getBean("customHandler")));
    }

    @Test
    void bindsBaseExceptionPrefix() {
        runner.withPropertyValues("base.exception.include-stack-trace=true", "base.exception.include-cause=true",
                        "base.exception.include-message=true", "base.exception.include-binding-errors=false",
                        "base.exception.log-exceptions=false")
                .run(context -> assertThat(context.getBean(ExceptionHandlerProperties.class))
                        .isEqualTo(new ExceptionHandlerProperties(true, true, true, true, false, false)));
    }

    @Test
    void ignoresTheOldAppPrefix() {
        runner.withPropertyValues("app.exception.enabled=false", "app.exception.include-message=true")
                .run(context -> assertThat(context.getBean(ExceptionHandlerProperties.class)).isEqualTo(DEFAULTS));
    }

    @Configuration(proxyBeanMethods = false)
    static class CustomHandlerConfiguration {
        @Bean
        GlobalExceptionHandler customHandler() {
            return new GlobalExceptionHandler(DEFAULTS);
        }
    }
}

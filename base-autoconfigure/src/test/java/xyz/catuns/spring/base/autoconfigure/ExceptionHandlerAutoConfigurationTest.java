package xyz.catuns.spring.base.autoconfigure;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import xyz.catuns.spring.base.exception.handler.GlobalExceptionHandler;
import xyz.catuns.spring.base.properties.ExceptionHandlerMetadata;

import static org.assertj.core.api.Assertions.assertThat;

class ExceptionHandlerAutoConfigurationTest {

    private final WebApplicationContextRunner runner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(BaseAutoConfiguration.class, ExceptionHandlerAutoConfiguration.class));

    @Test
    void registersHandlerInServletWebApplication() {
        runner.run(context -> assertThat(context)
                .hasSingleBean(GlobalExceptionHandler.class)
                .hasSingleBean(ExceptionHandlerMetadata.class));
    }

    @Test
    void backsOffOutsideWebApplications() {
        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(ExceptionHandlerAutoConfiguration.class))
                .run(context -> assertThat(context).doesNotHaveBean(GlobalExceptionHandler.class));
    }

    @Test
    void canBeDisabled() {
        runner.withPropertyValues("app.exception.enabled=false")
                .run(context -> assertThat(context).doesNotHaveBean(GlobalExceptionHandler.class));
    }

    @Test
    void backsOffWhenApplicationDefinesItsOwnHandler() {
        runner.withUserConfiguration(CustomHandlerConfiguration.class)
                .run(context -> assertThat(context).getBean(GlobalExceptionHandler.class)
                        .isSameAs(context.getBean("customHandler")));
    }

    @Test
    void bindsAppExceptionPrefix() {
        runner.withPropertyValues("app.exception.include-stack-trace=true", "app.exception.include-cause=true")
                .run(context -> {
                    ExceptionHandlerMetadata properties = context.getBean(ExceptionHandlerMetadata.class);
                    assertThat(properties.isIncludeStackTrace()).isTrue();
                    assertThat(properties.isIncludeCause()).isTrue();
                });
    }

    @Test
    void bindsIncludeMessage() {
        runner.withPropertyValues("app.exception.include-message=true")
                .run(context -> assertThat(context.getBean(ExceptionHandlerMetadata.class).isIncludeMessage()).isTrue());
    }

    @Configuration(proxyBeanMethods = false)
    static class CustomHandlerConfiguration {
        @Bean
        GlobalExceptionHandler customHandler() {
            return new GlobalExceptionHandler(new ExceptionHandlerMetadata());
        }
    }
}

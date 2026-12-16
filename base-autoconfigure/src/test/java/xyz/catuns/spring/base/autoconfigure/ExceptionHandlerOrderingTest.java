package xyz.catuns.spring.base.autoconfigure;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.http.converter.autoconfigure.HttpMessageConvertersAutoConfiguration;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.webmvc.autoconfigure.WebMvcAutoConfiguration;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import xyz.catuns.spring.base.constraint.handler.GlobalDataIntegrityExceptionHandler;
import xyz.catuns.spring.base.constraint.parser.ConstraintViolationParser;
import xyz.catuns.spring.base.constraint.properties.ConstraintViolationMetadata;
import xyz.catuns.spring.base.constraint.strategy.generic.GenericStrategy;
import xyz.catuns.spring.base.constraint.strategy.h2.H2UniqueStrategy;
import xyz.catuns.spring.base.exception.handler.GlobalExceptionHandler;
import xyz.catuns.spring.base.properties.ExceptionHandlerMetadata;

import java.sql.SQLException;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Both handlers registered together, as an application gets them. */
class ExceptionHandlerOrderingTest {

    private final WebApplicationContextRunner runner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    JacksonAutoConfiguration.class, HttpMessageConvertersAutoConfiguration.class,
                    WebMvcAutoConfiguration.class, BaseAutoConfiguration.class,
                    ExceptionHandlerAutoConfiguration.class, ConstraintViolationConfiguration.class))
            .withUserConfiguration(FailingController.class);

    @RestController
    static class FailingController {
        @GetMapping("/duplicate")
        void duplicate() {
            throw new DataIntegrityViolationException("could not execute statement",
                    new SQLException("Unique index or primary key violation: \"PUBLIC.UK ON PUBLIC.USERS(EMAIL)\""));
        }

        @GetMapping("/boom")
        void boom() {
            throw new IllegalStateException("boom");
        }
    }

    /** Registration order must not matter: the catch-all is registered first here. */
    @Test
    void dataIntegrityHandlerWinsRegardlessOfRegistrationOrder() {
        new WebApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(JacksonAutoConfiguration.class,
                        HttpMessageConvertersAutoConfiguration.class, WebMvcAutoConfiguration.class))
                .withUserConfiguration(FailingController.class)
                .withBean("catchAll", GlobalExceptionHandler.class,
                        () -> new GlobalExceptionHandler(new ExceptionHandlerMetadata()))
                .withBean("dataIntegrity", GlobalDataIntegrityExceptionHandler.class,
                        () -> new GlobalDataIntegrityExceptionHandler(
                                new ConstraintViolationParser(List.of(new H2UniqueStrategy(), new GenericStrategy())),
                                new ConstraintViolationMetadata()))
                .run(context -> MockMvcBuilders.webAppContextSetup(context).build()
                        .perform(get("/duplicate"))
                        .andExpect(status().isConflict()));
    }

    @Test
    void unexpectedExceptionsStillReachTheGenericHandler() {
        runner.run(context -> {
            MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
            mockMvc.perform(get("/boom"))
                    .andExpect(status().isInternalServerError())
                    .andExpect(jsonPath("$.title").value("IllegalStateException"));
        });
    }

    @Test
    void constraintViolationsReachTheDataIntegrityHandler() {
        runner.run(context -> {
            MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
            mockMvc.perform(get("/duplicate"))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.violationType").value("UNIQUE_VIOLATION"));
        });
    }
}

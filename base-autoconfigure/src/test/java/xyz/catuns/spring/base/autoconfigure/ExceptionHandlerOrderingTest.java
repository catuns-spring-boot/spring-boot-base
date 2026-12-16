package xyz.catuns.spring.base.autoconfigure;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.http.HttpMessageConvertersAutoConfiguration;
import org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration;
import org.springframework.boot.autoconfigure.web.servlet.WebMvcAutoConfiguration;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.sql.SQLException;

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

    @Test
    void unexpectedExceptionsStillReachTheGenericHandler() {
        runner.run(context -> {
            MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
            mockMvc.perform(get("/boom"))
                    .andExpect(status().isInternalServerError())
                    .andExpect(jsonPath("$.title").value("IllegalStateException"));
        });
    }

    /**
     * Neither advice declares an @Order, so this only holds because auto-configurations are
     * registered alphabetically (ConstraintViolation... before ExceptionHandler...). It guards
     * against a rename or reordering silently sending constraint violations to the catch-all.
     */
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

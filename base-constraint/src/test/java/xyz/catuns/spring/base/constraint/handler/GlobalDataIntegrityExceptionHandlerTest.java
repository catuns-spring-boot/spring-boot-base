package xyz.catuns.spring.base.constraint.handler;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import xyz.catuns.spring.base.constraint.parser.ConstraintViolationParser;
import xyz.catuns.spring.base.constraint.properties.ConstraintViolationMetadata;
import xyz.catuns.spring.base.constraint.strategy.generic.GenericStrategy;
import xyz.catuns.spring.base.constraint.strategy.postgresql.PostgreSQLUniqueStrategy;

import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalDataIntegrityExceptionHandlerTest {

    static final String PG_UNIQUE = "ERROR: duplicate key value violates unique constraint \"users_email_key\"\n"
            + "  Detail: Key (email)=(test@example.com) already exists.";

    @RestController
    static class FailingController {
        @GetMapping("/unique")
        void unique() {
            throw new DataIntegrityViolationException("could not execute statement", new SQLException(PG_UNIQUE));
        }

        @GetMapping("/sql")
        void sql() throws SQLIntegrityConstraintViolationException {
            throw new SQLIntegrityConstraintViolationException("Duplicate entry 'x' for key 'users.email'");
        }

        @GetMapping("/unknown")
        void unknown() {
            throw new DataIntegrityViolationException("something odd happened");
        }
    }

    private MockMvc mockMvc(ConstraintViolationMetadata properties) {
        ConstraintViolationParser parser = new ConstraintViolationParser(
                List.of(new PostgreSQLUniqueStrategy(), new GenericStrategy()));
        return MockMvcBuilders.standaloneSetup(new FailingController())
                .setControllerAdvice(new GlobalDataIntegrityExceptionHandler(parser, properties))
                .build();
    }

    @Test
    void uniqueViolationReturnsConflictProblemDetail() throws Exception {
        mockMvc(new ConstraintViolationMetadata()).perform(get("/unique"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Data Integrity Violation"))
                .andExpect(jsonPath("$.detail").value("A record with this Email already exists"))
                .andExpect(jsonPath("$.instance").value("/unique"))
                .andExpect(jsonPath("$.violationType").value("UNIQUE_VIOLATION"))
                .andExpect(jsonPath("$.constraint").value("users_email_key"))
                .andExpect(jsonPath("$.field").value("email"))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.rejectedValue").doesNotExist())
                .andExpect(jsonPath("$.technicalMessage").doesNotExist());
    }

    @Test
    void rejectedValueOnlyWhenEnabled() throws Exception {
        ConstraintViolationMetadata properties = new ConstraintViolationMetadata();
        properties.setIncludeRejectedValues(true);

        mockMvc(properties).perform(get("/unique"))
                .andExpect(jsonPath("$.rejectedValue").value("test@example.com"));
    }

    @Test
    void configuredStatusCodeIsUsed() throws Exception {
        ConstraintViolationMetadata properties = new ConstraintViolationMetadata();
        properties.setStatusCode(422);

        mockMvc(properties).perform(get("/unique"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422));
    }

    @Test
    void rawSqlIntegrityExceptionIsHandled() throws Exception {
        mockMvc(new ConstraintViolationMetadata()).perform(get("/sql"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.violationType").value("UNIQUE_VIOLATION"));
    }

    @Test
    void unrecognisedViolationFallsBackToGenericMessage() throws Exception {
        mockMvc(new ConstraintViolationMetadata()).perform(get("/unknown"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.violationType").value("DATA_INTEGRITY_VIOLATION"))
                .andExpect(jsonPath("$.detail").value("Data integrity constraint violated. Please check your input data."))
                .andExpect(jsonPath("$.constraint").doesNotExist());
    }
}

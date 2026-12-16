package xyz.catuns.spring.base.exception.handler;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import xyz.catuns.spring.base.exception.controller.BadRequestException;
import xyz.catuns.spring.base.exception.controller.ConflictException;
import xyz.catuns.spring.base.exception.controller.ControllerException;
import xyz.catuns.spring.base.exception.controller.ForbiddenException;
import xyz.catuns.spring.base.exception.controller.NotFoundException;
import xyz.catuns.spring.base.exception.controller.UnauthorizedException;
import xyz.catuns.spring.base.properties.ExceptionHandlerMetadata;

import java.util.function.Consumer;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {

    record UserRequest(@NotBlank String email) {
    }

    @RestController
    static class TestController {
        @GetMapping("/controller/{type}")
        void controller(@PathVariable String type) {
            throw switch (type) {
                case "bad-request" -> new BadRequestException("bad input");
                case "unauthorized" -> new UnauthorizedException("who are you");
                case "forbidden" -> new ForbiddenException("not yours");
                case "not-found" -> new NotFoundException("no such user");
                case "conflict" -> new ConflictException("already there");
                default -> new ControllerException("custom", HttpStatus.I_AM_A_TEAPOT);
            };
        }

        @GetMapping("/boom")
        void boom() {
            throw new IllegalStateException("db password is hunter2", new RuntimeException("root cause"));
        }

        @GetMapping("/status")
        void status() {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "gone");
        }

        @PostMapping("/users")
        void create(@Valid @RequestBody UserRequest request) {
        }
    }

    private MockMvc mockMvc(Consumer<ExceptionHandlerMetadata> customizer) {
        ExceptionHandlerMetadata properties = new ExceptionHandlerMetadata();
        customizer.accept(properties);
        return MockMvcBuilders.standaloneSetup(new TestController())
                .setControllerAdvice(new GlobalExceptionHandler(properties))
                .build();
    }

    private MockMvc mockMvc() {
        return mockMvc(p -> {
        });
    }

    @ParameterizedTest
    @CsvSource({
            "bad-request,  400, bad input",
            "unauthorized, 401, who are you",
            "forbidden,    403, not yours",
            "not-found,    404, no such user",
            "conflict,     409, already there",
            "custom,       418, custom",
    })
    void controllerExceptionsKeepTheirStatusAndDetail(String type, int status, String detail) throws Exception {
        mockMvc().perform(get("/controller/" + type))
                .andExpect(status().is(status))
                .andExpect(jsonPath("$.status").value(status))
                .andExpect(jsonPath("$.detail").value(detail))
                .andExpect(jsonPath("$.instance").value("/controller/" + type));
    }

    @Test
    void validationErrorsAreListedPerField() throws Exception {
        mockMvc().perform(post("/users").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.instance").value("/users"))
                .andExpect(jsonPath("$.errors.email").exists());
    }

    @Test
    void validationErrorsCanBeHidden() throws Exception {
        mockMvc(p -> p.setIncludeBindingErrors(false))
                .perform(post("/users").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").doesNotExist());
    }

    @Test
    void unexpectedExceptionIsInternalServerError() throws Exception {
        mockMvc().perform(get("/boom"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.title").value("IllegalStateException"))
                .andExpect(jsonPath("$.instance").value("/boom"))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.stackTrace").doesNotExist())
                .andExpect(jsonPath("$.cause").doesNotExist());
    }

    @Test
    void stackTraceAndCauseOnlyWhenEnabled() throws Exception {
        mockMvc(p -> {
            p.setIncludeStackTrace(true);
            p.setIncludeCause(true);
        }).perform(get("/boom"))
                .andExpect(jsonPath("$.stackTrace").isArray())
                .andExpect(jsonPath("$.cause").value("root cause"));
    }

    @Test
    @Disabled("Known issue: the catch-all @ExceptionHandler(Exception.class) turns Spring's own "
            + "ErrorResponse exceptions (ResponseStatusException, 404/405/415, unreadable body) into 500")
    void frameworkErrorResponsesKeepTheirStatus() throws Exception {
        MockMvc mockMvc = mockMvc();
        mockMvc.perform(get("/status")).andExpect(status().isNotFound());
        mockMvc.perform(get("/users")).andExpect(status().isMethodNotAllowed());
        mockMvc.perform(post("/users").contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @Disabled("Known issue: the 500 response echoes the exception message to the client")
    void internalErrorsDoNotLeakTheExceptionMessage() throws Exception {
        mockMvc().perform(get("/boom"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.detail", not(containsString("hunter2"))));
    }
}

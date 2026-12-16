package xyz.catuns.spring.base.autoconfigure;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

class OpenApiAutoConfigurationTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(OpenApiAutoConfiguration.class));

    @Test
    void describesTheApiFromProperties() {
        runner.withPropertyValues("base.openapi.title=Orders", "base.openapi.version=1.2.3",
                        "base.openapi.description=Order API", "base.openapi.contact.name=Team",
                        "base.openapi.contact.email=team@example.com", "base.openapi.contact.url=https://example.com")
                .run(context -> {
                    Info info = context.getBean(OpenAPI.class).getInfo();
                    assertThat(info.getTitle()).isEqualTo("Orders");
                    assertThat(info.getVersion()).isEqualTo("1.2.3");
                    assertThat(info.getDescription()).isEqualTo("Order API");
                    assertThat(info.getContact().getName()).isEqualTo("Team");
                    assertThat(info.getContact().getEmail()).isEqualTo("team@example.com");
                    assertThat(info.getContact().getUrl()).isEqualTo("https://example.com");
                });
    }

    @Test
    void titleDefaultsToTheApplicationName() {
        runner.withPropertyValues("spring.application.name=orders-service")
                .run(context -> {
                    Info info = context.getBean(OpenAPI.class).getInfo();
                    assertThat(info.getTitle()).isEqualTo("orders-service");
                    assertThat(info.getContact()).isNull();
                });
    }

    @Test
    void backsOffWhenApplicationDefinesItsOwn() {
        OpenAPI own = new OpenAPI();
        runner.withBean(OpenAPI.class, () -> own)
                .run(context -> assertThat(context).getBean(OpenAPI.class).isSameAs(own));
    }

    @Test
    void backsOffWithoutSpringdoc() {
        runner.withClassLoader(new FilteredClassLoader(OpenAPI.class))
                .run(context -> assertThat(context).doesNotHaveBean(OpenAPI.class));
    }
}

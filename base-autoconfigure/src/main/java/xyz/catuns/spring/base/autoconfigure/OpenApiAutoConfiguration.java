package xyz.catuns.spring.base.autoconfigure;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;
import xyz.catuns.spring.base.autoconfigure.properties.OpenApiProperties;

/**
 * Describes the API for springdoc from {@code base.openapi.*}. Backs off when the application
 * defines its own {@link OpenAPI} bean.
 */
@AutoConfiguration
@ConditionalOnClass(OpenAPI.class)
@EnableConfigurationProperties(OpenApiProperties.class)
public class OpenApiAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public OpenAPI baseOpenApi(OpenApiProperties properties, Environment environment) {
        String title = properties.title() != null
                ? properties.title()
                : environment.getProperty("spring.application.name");

        Info info = new Info()
                .title(title)
                .version(properties.version())
                .description(properties.description());

        OpenApiProperties.Contact contact = properties.contact();
        if (contact != null) {
            info.contact(new Contact().name(contact.name()).email(contact.email()).url(contact.url()));
        }
        return new OpenAPI().info(info);
    }
}

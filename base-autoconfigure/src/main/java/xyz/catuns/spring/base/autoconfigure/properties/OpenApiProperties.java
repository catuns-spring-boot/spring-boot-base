package xyz.catuns.spring.base.autoconfigure.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * API description used for the auto-configured springdoc {@code OpenAPI} bean.
 *
 * @param title       API title. Defaults to {@code spring.application.name}.
 * @param version     API version, for example {@code @project.version@}.
 * @param description API description.
 * @param contact     Contact for the API.
 */
@ConfigurationProperties(prefix = OpenApiProperties.PREFIX)
public record OpenApiProperties(
        String title,
        String version,
        String description,
        Contact contact
) {

    public static final String PREFIX = "base.openapi";

    /**
     * Contact for the API.
     *
     * @param name  Contact name.
     * @param email Contact email address.
     * @param url   Contact URL.
     */
    public record Contact(String name, String email, String url) {
    }
}

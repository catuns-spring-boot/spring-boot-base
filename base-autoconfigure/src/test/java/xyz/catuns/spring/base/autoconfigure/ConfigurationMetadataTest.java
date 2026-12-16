package xyz.catuns.spring.base.autoconfigure;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.InputStream;
import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** Checks the configuration metadata IDEs and spring-boot-properties-migrator read. */
class ConfigurationMetadataTest {

    private static JsonNode metadata() throws Exception {
        try (InputStream in = ConfigurationMetadataTest.class
                .getResourceAsStream("/META-INF/spring-configuration-metadata.json")) {
            return JsonMapper.builder().build().readTree(in);
        }
    }

    @Test
    void everyBasePropertyIsDocumented() throws Exception {
        for (JsonNode property : metadata().get("properties")) {
            if (property.get("name").asString().startsWith("base.")) {
                assertThat(property.path("description").asString())
                        .as(property.get("name").asString()).isNotBlank();
            }
        }
    }

    @Test
    void oldAppExceptionPropertiesPointToTheirReplacement() throws Exception {
        Set<String> names = new HashSet<>();
        metadata().get("properties").forEach(property -> names.add(property.get("name").asString()));

        int moved = 0;
        for (JsonNode property : metadata().get("properties")) {
            String name = property.get("name").asString();
            if (!name.startsWith("app.")) {
                continue;
            }
            JsonNode deprecation = property.get("deprecation");
            assertThat(deprecation).as(name + " deprecation").isNotNull();
            assertThat(deprecation.get("level").asString()).as(name).isEqualTo("error");
            if (deprecation.has("replacement")) {
                assertThat(names).as(name + " replacement").contains(deprecation.get("replacement").asString());
                moved++;
            }
        }
        assertThat(moved).isEqualTo(9);
    }
}

# Migrating from 1.x to 2.0

2.0 targets **Spring Boot 4** (built against 4.2.0, Spring Framework 7, Jakarta EE 11, Jackson 3).
Applications still on Spring Boot 3 should stay on 1.0.x.

## Steps

1. Upgrade the application to Spring Boot 4 first (see the
   [Spring Boot 4.0 migration guide](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.0-Migration-Guide)).
2. Bump the library:
   - Using the parent: set `xyz.catuns.spring:base-starter-parent` to `2.0.0`.
     It inherits `spring-boot-starter-parent` 4.2.0 and manages springdoc 3.x.
   - Using the starter: set `xyz.catuns.spring:base-starter` (or `base-dependencies` BOM) to `2.0.0`.
3. Rename the library's properties from `app.*` to `base.*`. `app.*` is now left entirely to the
   application. The old names are ignored, not rejected, so check your configuration:

   | 1.x | 2.0 |
   |---|---|
   | `app.exception.*` | `base.exception.*` (same keys) |
   | `app.exception.constraint.*` | `base.exception.constraint.*` (same keys) |
   | `app.exception.constraint.expose-technical-details` | removed; the root cause is logged at WARN |
   | `app.exception.constraint.field-name-strategy` | removed; it was never applied (field names are Title Case) |
   | `app.open-api.title`, `.version`, `.description` | `base.openapi.title`, `.version`, `.description` |
   | `app.open-api.email`, `.url` | `base.openapi.contact.email`, `.contact.url` |
   | `app.kafka.topics`, `.configs`, `.partitions`, `.replicas` | `base.kafka.*` (same keys) |
   | `app.feign.clients.<name>` | `spring.cloud.openfeign.client.config.<name>.url` |

   `base.exception.constraint.status-code` must now be a 4xx or 5xx code, and `base.kafka.partitions`
   and `replicas` at least 1; other values stop the application at startup.

4. Drop your own OpenAPI and Kafka topic code, and the base property classes:
   - `xyz.catuns.spring.base.properties.*` (`OpenApiProperties`, `KafkaTopicProperties`,
     `OpenFeignProperties`, `CacheProperties`, `ExceptionHandlerMetadata`) and
     `ConstraintViolationMetadata` are gone. Remove the fields that used them from your own
     `@ConfigurationProperties` class.
   - With springdoc present, the library builds the `OpenAPI` bean from `base.openapi.*`; delete
     an `OpenAPI` bean that only set the title, version and description (keep yours to customise
     more: the library then backs off).
   - With spring-kafka present, the library creates the topics in `base.kafka.topics`. Inject
     `xyz.catuns.spring.base.autoconfigure.properties.KafkaTopicProperties` and call
     `topic("orders")` to get a topic name.
   - For caching use Spring Boot's own `spring.cache.*`.
   - Code that created `GlobalExceptionHandler` or `GlobalDataIntegrityExceptionHandler` itself
     now passes an `ExceptionHandlerSettings` or `ConstraintViolationSettings`.

5. Declare the dependencies the parent used to add. In 1.x `base-starter-parent` silently added
   `base-starter`, springdoc, MapStruct and Lombok to every application; in 2.0 it only manages
   their versions, so list the ones you use (no versions needed):

   ```xml
   <!-- REST API: base-starter + spring-boot-starter-webmvc + springdoc -->
   <dependency>
       <groupId>xyz.catuns.spring</groupId>
       <artifactId>base-starter-web</artifactId>
   </dependency>
   <!-- or, for an application without a web API -->
   <dependency>
       <groupId>xyz.catuns.spring</groupId>
       <artifactId>base-starter</artifactId>
   </dependency>

   <dependency>
       <groupId>org.projectlombok</groupId>
       <artifactId>lombok</artifactId>
       <scope>provided</scope>
   </dependency>
   <dependency>
       <groupId>org.mapstruct</groupId>
       <artifactId>mapstruct</artifactId>
   </dependency>
   ```

   The parent still runs the Lombok, MapStruct and configuration processors. To add your own
   annotation processor, append to its list rather than replacing it:

   ```xml
   <annotationProcessorPaths combine.children="append">
       <path>...</path>
   </annotationProcessorPaths>
   ```

6. If you use the parent's springdoc version, check springdoc 3.x's notes; 2.x does not run on Boot 4.

## Behaviour changes

- The library no longer ships an `application.yaml`. In 1.x it was applied only to applications
  without their own `application.yaml` (for example those using `application.properties`), and it
  exposed **every** actuator endpoint over HTTP (`management.endpoints.web.exposure.include: "*"`),
  including `env`, `configprops`, `heapdump` and `loggers`. 2.0 sets nothing, so Boot's default
  applies: only `health` is exposed. Set what you need in your own configuration, for example:

  ```yaml
  management:
    endpoints:
      web:
        exposure:
          include: health,info,prometheus
    endpoint:
      health:
        probes:
          enabled: true     # liveness/readiness groups; Boot turns them on by itself on Kubernetes
    info:
      env:
        enabled: true
  ```

  The springdoc paths it set (`/swagger-ui.html`, `/v3/api-docs`) are springdoc's defaults, so
  nothing changes there.

- On H2 2.5 (the version Boot 4.2 manages), the `constraint` property of a unique violation is the
  constraint name (`UK_USERS_EMAIL`, `CONSTRAINT_4`) instead of the index name
  (`UK_USERS_EMAIL_INDEX_4`, `PRIMARY KEY`). Other databases are unchanged.
- The library no longer uses Lombok. `base-starter-parent` still provides Lombok to applications.
- The configuration properties are immutable records under `base.*`; IDEs now show a description
  and default for each of them.

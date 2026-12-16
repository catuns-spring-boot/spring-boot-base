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
3. Remove properties that no longer exist:

   | Property | Replacement |
   |---|---|
   | `app.exception.constraint.expose-technical-details` | none; the root cause is logged at WARN by `GlobalDataIntegrityExceptionHandler` |
   | `app.exception.constraint.field-name-strategy` | none; it was never applied. Field names are always Title Case (`user_email` -> `User Email`) |

4. Declare the dependencies the parent used to add. In 1.x `base-starter-parent` silently added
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

5. If you use the parent's springdoc version, check springdoc 3.x's notes; 2.x does not run on Boot 4.

## Behaviour changes

- On H2 2.5 (the version Boot 4.2 manages), the `constraint` property of a unique violation is the
  constraint name (`UK_USERS_EMAIL`, `CONSTRAINT_4`) instead of the index name
  (`UK_USERS_EMAIL_INDEX_4`, `PRIMARY KEY`). Other databases are unchanged.
- The library no longer uses Lombok. Getters, setters and constructors are unchanged, but the
  properties classes (`ExceptionHandlerMetadata`, `ConstraintViolationMetadata`, `OpenApiProperties`,
  `CacheProperties`, `KafkaTopicProperties`) no longer generate `equals`, `hashCode` or `toString`.
  `base-starter-parent` still provides Lombok to applications.

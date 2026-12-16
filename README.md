# spring-boot-base

Spring Boot starters for consistent REST error handling:

- **RFC 7807 problem details** for every error: your own `ControllerException`s, validation
  failures, Spring MVC's 404/405/415, and a generic 500 that never leaks exception messages.
- **Readable database constraint violations**: a duplicate key becomes
  `409 "A record with this Email already exists"` instead of a 500 with raw SQL. PostgreSQL, MySQL,
  MariaDB, Oracle, SQL Server and H2 are detected from `spring.datasource.url` or the JDBC driver.
- **OpenAPI and Kafka topics from properties**, when springdoc or spring-kafka are on the classpath.

Requires **Java 21** and **Spring Boot 4.2+**. For Spring Boot 3, use 1.0.x. Upgrading from 1.x:
see [MIGRATION.md](MIGRATION.md).

## Getting started

Published to Maven Central under `xyz.catuns.spring`.

**Option 1: the parent.** It inherits `spring-boot-starter-parent` and manages the versions of the
starters, springdoc, MapStruct and Lombok. It sets up their annotation processors too, but adds no
dependencies, so declare the ones you use:

```xml
<parent>
    <groupId>xyz.catuns.spring</groupId>
    <artifactId>base-starter-parent</artifactId>
    <version>2.0.0</version>
    <relativePath/>
</parent>

<dependencies>
    <!-- REST API: base-starter + spring-boot-starter-webmvc + springdoc -->
    <dependency>
        <groupId>xyz.catuns.spring</groupId>
        <artifactId>base-starter-web</artifactId>
    </dependency>
    <dependency>
        <groupId>org.projectlombok</groupId>
        <artifactId>lombok</artifactId>
        <scope>provided</scope>
    </dependency>
</dependencies>
```

To add another annotation processor, append to the parent's list:
`<annotationProcessorPaths combine.children="append">`.

**Option 2: your own parent.** Import the BOM and add a starter:

```xml
<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>xyz.catuns.spring</groupId>
            <artifactId>base-dependencies</artifactId>
            <version>2.0.0</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>
```

| Starter | Use it for |
|---|---|
| `base-starter-web` | REST APIs: adds Spring MVC and springdoc |
| `base-starter` | Applications without a web API (workers, batch, consumers); the error handlers switch on only in servlet web applications |

## Error responses

Throw the provided exceptions (`BadRequestException`, `NotFoundException`, `ConflictException`,
`UnauthorizedException`, `ForbiddenException`) or let the handlers map everything else:

```json
{
  "title": "Data Integrity Violation",
  "status": 409,
  "detail": "A record with this Email already exists",
  "instance": "/users",
  "timestamp": "2026-12-16T21:38:46.218Z",
  "violationType": "UNIQUE_VIOLATION",
  "constraint": "UK_USERS_EMAIL",
  "field": "EMAIL"
}
```

Spring Security's `AccessDeniedException` and `AuthenticationException` are left to Spring
Security. To replace a handler, define your own `GlobalExceptionHandler` or
`GlobalDataIntegrityExceptionHandler` bean.

## Configuration

All properties are under `base.*` and documented in your IDE.

```yaml
base:
  exception:
    enabled: true
    include-binding-errors: true     # field errors in 400 responses
    log-exceptions: true
    include-message: false           # development only: exception message as the 500 detail
    include-stack-trace: false       # development only
    include-cause: false             # development only
    constraint:
      enabled: true
      status-code: 409               # any 4xx/5xx, e.g. 400 or 422
      include-rejected-values: false # the value can be sensitive

  openapi:                           # with springdoc; your own OpenAPI bean replaces it
    title: Orders API                # defaults to spring.application.name
    version: "@project.version@"
    description: Order management
    contact:
      email: team@example.com

  kafka:                             # with spring-kafka
    defaults:                        # unset values fall back to the broker's defaults
      replicas: 3
      configs:
        min.insync.replicas: 2
    topics:                          # by key: KafkaTopicProperties.topic("orders")
      orders:
        name: shop.orders.v1
        partitions: 12
      payments:
        name: billing.payments.v1
        create: false                # another service's topic: look up only
```

The library ships no `application.yaml`: actuator exposure and similar settings stay in your
application's own configuration.

## Building

```bash
mvn clean install
```

Releases are automated with release-please and published to Maven Central; see
[CLAUDE.md](CLAUDE.md) for the release flow.

## License

Apache License 2.0

# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

**spring-boot-base** is a reusable Spring Boot 4.2 starter library for Java 21 that provides application-wide exception handling and database constraint violation parsing. It automatically detects the database type (PostgreSQL, MySQL, Oracle, MariaDB, SQL Server, H2) and provides user-friendly error messages for constraint violations via RFC 7807 Problem Details responses.

The project is a Maven multi-module build published to Maven Central for downstream Spring Boot applications.

## Common Commands

### Build and Package
```bash
mvn clean install                    # Build all modules and install to local Maven repo
mvn clean package                    # Build all modules and create JARs
mvn clean verify                     # Run full build with tests and verification
```

### Testing
```bash
mvn test                             # Run all tests across all modules
mvn test -pl module-name             # Run tests for a specific module (e.g., base-constraint)
mvn test -Dtest=ClassName            # Run a specific test class
mvn test -Dtest=ClassName#methodName # Run a specific test method
```

### Linting and Code Quality
```bash
mvn checkstyle:check                 # Run checkstyle verification
mvn spotbugs:check                   # Run static analysis (if configured)
```

### No application.yaml in the library

Don't ship `application.yaml`/`application.properties` in a library jar: Boot only reads the first
`classpath:application.yaml`, so it applies to some applications and not others. Defaults belong in
the generated application (start.spring.io) or, if they must come from the library, in a
lowest-precedence `EnvironmentPostProcessor`.

### No Lombok in the library

The library modules don't use Lombok: write constructors and getters/setters by hand.
`base-starter-parent` still sets Lombok up for downstream applications.

### Dependency Management
```bash
mvn dependency:tree                  # Show dependency tree for all modules
mvn dependency:tree -pl module-name  # Show dependency tree for specific module
mvn dependency:analyze               # Find unused and undeclared dependencies
```

### Building Specific Modules
```bash
mvn clean install -pl base-core      # Build only base-core and its dependencies
mvn clean install -pl base-starter   # Build base-starter (includes all dependencies)
```

### Deployment (to Maven Central)
Releases are automated with release-please; don't deploy releases by hand.
- Use conventional commits (`fix:`, `feat:`, `feat!:`/`BREAKING CHANGE:`); they decide the next version.
- Every push to `main` publishes a SNAPSHOT and updates the `chore(release): publish X` PR.
  Merging that PR tags `vX`, creates the GitHub release and publishes X; that merge itself
  publishes no snapshot.
- Force a version with a `Release-As: X.Y.Z` commit footer. Retry a failed publish with
  Actions -> Maven Central Publish -> Run workflow (version input).
- Snapshot version: the `revision` in `.mvn/maven.config` when it is ahead of the last release,
  otherwise the patch after the last release. To start a new line (e.g. the Spring Boot 4
  migration), set `-Drevision=2.0.0-SNAPSHOT` there once; snapshots stay on it until 2.0.0 ships.
```bash
mvn clean deploy -P release          # What CI runs: sign and publish to Maven Central
```

## Project Structure

### Module Hierarchy

```
spring-boot-base (root, pom packaging)
├── base-dependencies           [BOM for dependency management]
├── base-core                   [Core exceptions and the global exception handler]
├── base-constraint             [Database constraint violation parsing]
├── base-autoconfigure          [Spring Boot auto-configuration]
├── base-starter                [Convenience starter aggregating autoconfigure + core]
├── base-starter-web            [base-starter + spring-boot-starter-webmvc + springdoc, for REST APIs]
└── base-starter-parent         [Parent POM for downstream applications]
```

### Key Modules Explained

**base-dependencies**
- BOM (Bill of Materials) module
- Centralized dependency management for all other modules
- Managed versions: Spring Boot 4.2.0 (which manages Lombok, SLF4J, H2, Jackson 3), MapStruct 1.6.3

**base-core**
- Core exception hierarchy: `ControllerException` and subclasses (`BadRequestException`, `NotFoundException`, `UnauthorizedException`, `ForbiddenException`)
- Global exception handler with `@RestControllerAdvice` for handling generic exceptions and validation errors
- `ExceptionHandlerSettings`: what the handler reads; the auto-configured properties record implements it

**base-constraint**
- Strategy-based constraint violation parser supporting 6 databases
- Database-specific implementations for UNIQUE, FOREIGN_KEY, NOT_NULL, and CHECK constraints
- Global data integrity exception handler converting `DataIntegrityViolationException` to user-friendly messages
- Pluggable strategy pattern for easy extension to new databases

**base-autoconfigure**
- Spring Boot `@AutoConfiguration` that conditionally registers beans based on:
  - Detected database type (custom conditions: `ConditionalOnMySQL`, `ConditionalOnPostgreSQL`, etc.)
  - Whether servlet web context exists
  - Feature enablement via properties
- Registers 15+ database-specific constraint violation strategies, exception handlers, and parsers
- Configuration properties: `base.exception.*`, `base.exception.constraint.*`, `base.openapi.*`, `base.kafka.*`

**base-starter**
- Aggregator starter bringing together `base-autoconfigure` and `base-core`
- For any application, web or not

**base-starter-web**
- `base-starter` + `spring-boot-starter-webmvc` + springdoc, the one dependency a REST API needs

**base-starter-parent**
- Inherits `spring-boot-starter-parent`; manages versions (BOM import, springdoc, MapStruct) and
  sets up the annotation processors (Lombok, MapStruct, configuration processor)
- Declares **no** `<dependencies>`: applications list what they use, so nothing is hidden or
  forced on them. `verify-published-poms.sh` enforces this

## Architecture Highlights

### Strategy Pattern for Database Abstraction

The constraint violation handling uses the **Strategy Pattern** extensively:
- `ConstraintViolationStrategy` interface defines the contract
- Multiple database-specific implementations: `MySQLDuplicateEntryStrategy`, `PostgreSQLUniqueConstraintStrategy`, etc.
- `ConstraintViolationParser` orchestrates strategy chain with fallback to generic strategy
- Each database (MySQL, PostgreSQL, Oracle, SQL Server, MariaDB, H2) has 3-4 specialized parsers

**Location**: `base-constraint/src/main/java/xyz/catuns/spring/base/constraint/strategy/`

### Spring Boot Auto-Configuration

Auto-configuration uses:
- **Meta-annotations** for database detection without runtime reflection overhead
- **Conditional beans** to register only necessary database-specific strategies
- **Configuration properties** under `base.*`; `app.*` is left to the application
- **AutoConfiguration.imports** in META-INF for Spring Boot discovery

Configuration properties:
- Live only in `base-autoconfigure` (`xyz.catuns.spring.base.autoconfigure.properties`), one record per
  feature, bound through the constructor; `@DefaultValue` for defaults that are not false/0/null.
- Renamed or removed properties get an entry with `deprecation` (level `error`, `replacement` or
  `reason`) in `META-INF/additional-spring-configuration-metadata.json`: IDEs flag them and
  spring-boot-properties-migrator reports them. `ConfigurationMetadataTest` checks replacements exist.
- Documented with `@param` tags on the record: the configuration processor turns them into the
  descriptions IDEs show. Keep every property documented.
- Validated in the record's compact constructor (no `@Validated`, which would need a Bean
  Validation implementation at runtime): a bad value fails startup with a clear message.
- The handlers in `base-core`/`base-constraint` depend on small settings interfaces
  (`ExceptionHandlerSettings`, `ConstraintViolationSettings`) that the records implement, so those
  modules never depend on `base-autoconfigure`.
- Optional integrations (springdoc, spring-kafka) are `optional` dependencies of `base-autoconfigure`,
  guarded by `@ConditionalOnClass` and backed off with `@ConditionalOnMissingBean`.

### Exception Handling Flow

1. **Controller exceptions**: Thrown by application code extending `ControllerException`
2. **Generic exception handler** (`GlobalExceptionHandler`): Catches and returns RFC 7807 `ProblemDetail`
3. **Database constraint violations**: `DataIntegrityViolationException` caught by `GlobalDataIntegrityExceptionHandler`
4. **Strategy-based parsing**: Parser runs through applicable strategies to extract constraint details
5. **User-friendly response**: Technical error message converted to readable message (e.g., "A record with this email already exists")

## Configuration Properties

### Exception Handler (`base.exception.*`)
```yaml
base:
  exception:
    enabled: true                    # Enable/disable exception handler
    include-stack-trace: false       # Include stack trace in 500 responses (dev only)
    include-message: false           # Include the exception message in 500 responses (dev only)
    include-cause: false             # Include the cause's message in 500 responses (dev only)
    include-binding-errors: true     # Include validation field errors
    log-exceptions: true             # Log handled exceptions
```

### Constraint Violation Handler (`base.exception.constraint.*`)
```yaml
base:
  exception:
    constraint:
      enabled: true                  # Enable/disable constraint handler
      status-code: 409               # 4xx or 5xx: 409 Conflict, 400 Bad Request, 422 Unprocessable Content
      include-rejected-values: false # Don't expose sensitive data in responses
```

### OpenAPI (`base.openapi.*`, when springdoc is present)
```yaml
base:
  openapi:
    title: Orders API                # Defaults to spring.application.name
    version: "@project.version@"
    description: Order management
    contact: { name: Team, email: team@example.com, url: https://example.com }
```
Builds the `OpenAPI` bean springdoc uses; defining your own `OpenAPI` bean replaces it.

### Kafka topics (`base.kafka.*`, when spring-kafka is present)
```yaml
base:
  kafka:
    defaults:                        # for topics that don't set their own; unset -> broker default
      partitions: 3                  # >= 1
      replicas: 3                    # >= 1
      configs:
        min.insync.replicas: 2
      create: true
    topics:                          # by key; inject KafkaTopicProperties, call topic("orders")
      orders:
        name: shop.orders.v1         # defaults to the key
        partitions: 12
        configs:                     # merged over defaults.configs
          retention.ms: 604800000
      payments:
        name: billing.payments.v1
        create: false                # another service's topic: lookup only
```
Topics with `create` true are created on startup through Spring Kafka's `KafkaAdmin`; Boot's
`spring.kafka.admin.auto-create=false` turns creation off, `modify-topic-configs=true` updates
existing topics. Topics is a map (not a list) so profiles and env vars can override one topic.


## Key Classes and Packages

### Exception Hierarchy (base-core)
- `xyz.catuns.spring.base.exception.controller.ControllerException` (base with HTTP status)
  - `BadRequestException` (400)
  - `NotFoundException` (404)
  - `UnauthorizedException` (401)
  - `ForbiddenException` (403)

### Constraint Handling (base-constraint)
- `xyz.catuns.spring.base.constraint.parser.ConstraintViolationParser` - orchestrator
- `xyz.catuns.spring.base.constraint.parser.ConstraintViolationInfo` - DTO with violation details
- `xyz.catuns.spring.base.constraint.strategy.ConstraintViolationStrategy` - interface
- `xyz.catuns.spring.base.constraint.handler.GlobalDataIntegrityExceptionHandler` - REST advice

### Auto-Configuration (base-autoconfigure)
- `xyz.catuns.spring.base.autoconfigure.ExceptionHandlerAutoConfiguration` - exception handler setup
- `xyz.catuns.spring.base.autoconfigure.ConstraintViolationConfiguration` - constraint handling setup
- `xyz.catuns.spring.base.autoconfigure.OpenApiAutoConfiguration` - springdoc `OpenAPI` bean from `base.openapi.*`
- `xyz.catuns.spring.base.autoconfigure.KafkaTopicsAutoConfiguration` - topics from `base.kafka.*`
- `xyz.catuns.spring.base.autoconfigure.properties.*` - the property records
- `xyz.catuns.spring.base.autoconfigure.condition.OnDatabaseCondition` - base for database detection

## Development Notes

### Adding Support for a New Database

1. Create strategy classes in `base-constraint/src/main/java/xyz/catuns/spring/base/constraint/strategy/{database-name}/`
2. Implement `ConstraintViolationStrategy` for each constraint type (UNIQUE, FOREIGN_KEY, NOT_NULL, CHECK)
3. Add `@ConditionalOn{Database}` annotation class in `base-autoconfigure/src/main/java/xyz/catuns/spring/base/autoconfigure/condition/`
4. Register strategies in `ConstraintViolationConfiguration` with appropriate conditional bean definitions
5. Test parsing with real error messages from the target database

### Dependency Management

- All dependencies are centralized in `base-dependencies/pom.xml` as a BOM
- Use `<dependencyManagement>` to reference the BOM in other modules
- Never add version tags to dependencies in child modules (except test dependencies)

### Maven Flatten Plugin

The project uses `flatten-maven-plugin` to flatten POM files for distribution:
- Versions use the CI-friendly `${revision}`, set in `.mvn/maven.config`
- Flatten plugin replaces `${revision}` with actual version in distributed JARs
- Run `mvn clean` to remove `.flattened-pom.xml` files

### Building and Testing Workflow

1. **Local development**: `mvn clean install` to build all modules
2. **Single module testing**: `mvn test -pl base-constraint` for quick feedback
3. **Full verification before commit**: `mvn clean verify` to run all checks
4. **Deployment**: GitHub Actions likely handles deployment; check `.github/workflows/`

## Distribution and Versioning

- **Current Version**: see `.release-please-manifest.json` (released) and `.mvn/maven.config` (snapshot line)
- **Group ID**: xyz.catuns.spring
- **Artifact IDs**: base-dependencies, base-core, base-constraint, base-autoconfigure, base-starter, base-starter-web, base-starter-parent
- **Distribution**: Maven Central only (`central-publishing-maven-plugin`, `release` profile)
- **License**: Apache License 2.0
- **Requires Java 21** and Spring Boot 4.2+ (2.x line). Spring Boot 3 users stay on 1.0.x; the `1.x` branch is kept for fixes

## Notable Implementation Details

1. **Database Detection**: `OnDatabaseCondition` matches on `spring.datasource.url` or the JDBC driver on the classpath; it never touches the `DataSource` (no connection at startup)
2. **Regex Parsing**: Each database strategy uses regex to extract constraint name/field from error messages (database-specific)
3. **Field Name Strategies**: Converts database field names to readable formats (snake_case → Title Case)
4. **Fallback Behavior**: Generic strategy used when specific database strategy doesn't match
5. **Zero-Config**: Auto-configuration only requires the starter dependency; applications need no explicit bean definitions

## Spring Boot 4 notes

- Boot 4 splits auto-configuration into modules: e.g. `WebMvcAutoConfiguration` is in
  `org.springframework.boot.webmvc.autoconfigure` (spring-boot-webmvc), `JacksonAutoConfiguration`
  in `org.springframework.boot.jackson.autoconfigure`. Core annotations (`@AutoConfiguration`,
  `@ConditionalOn*`) stay in spring-boot-autoconfigure.
- The web starter is `spring-boot-starter-webmvc` (`spring-boot-starter-web` is a deprecated alias).
- H2 2.5 puts the constraint name in unique-violation messages; `H2UniqueStrategy` handles both
  the 2.5 and 2.3 formats.
- Upgrade notes for consumers are in `MIGRATION.md`.

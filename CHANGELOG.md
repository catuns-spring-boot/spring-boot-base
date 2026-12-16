# Changelog

## [2.0.0](https://github.com/catuns-spring-boot/spring-boot-base/compare/v1.0.5...v2.0.0) (2026-12-16)


### ⚠ BREAKING CHANGES

* base.kafka.topics.<key> is now an object (base.kafka.topics.<key>.name), and base.kafka.partitions/replicas/configs move to base.kafka.defaults.*, with no default of 1.
* applications that relied on the library exposing all actuator endpoints, or enabling health probes and info.env, must set those in their own configuration. See MIGRATION.md.
* properties move from app.* to base.*; the xyz.catuns.spring.base.properties classes and ConstraintViolationMetadata are removed. See MIGRATION.md.
* applications using base-starter-parent must declare base-starter or base-starter-web, and lombok/mapstruct if they use them.
* the former @Data properties classes no longer implement equals, hashCode or toString.
* app.exception.constraint.expose-technical-details and app.exception.constraint.field-name-strategy are removed.
* requires Spring Boot 4.x. Applications on Spring Boot 3 stay on 1.0.x.

### Features

* base.* configuration properties as records, OpenAPI and Kafka topic auto-configuration ([8b93502](https://github.com/catuns-spring-boot/spring-boot-base/commit/8b9350287a1e6b379d8bda11bce9436e4bd25ba7))
* flag the old app.exception.* properties ([a910505](https://github.com/catuns-spring-boot/spring-boot-base/commit/a91050557e7725826678b6595de2a8a75b02189f))
* parent manages versions only; add base-starter-web ([40e3f5f](https://github.com/catuns-spring-boot/spring-boot-base/commit/40e3f5f5589333aa47263b15cce38db78875c1f2))
* per-topic Kafka settings with defaults ([a94ecc7](https://github.com/catuns-spring-boot/spring-boot-base/commit/a94ecc7ea430e77542920a6ca09c991404ece040))
* remove expose-technical-details and field-name-strategy ([69b61d1](https://github.com/catuns-spring-boot/spring-boot-base/commit/69b61d1c3284cbec1cfdefc624b73169a333a0f1))
* upgrade to Spring Boot 4.2.0 ([40f2b4e](https://github.com/catuns-spring-boot/spring-boot-base/commit/40f2b4ebc9b830a014c0d54e2563bda463882881))


### Bug Fixes

* stop shipping application.yaml in base-autoconfigure ([ab24eb1](https://github.com/catuns-spring-boot/spring-boot-base/commit/ab24eb12ef9c9efa6611082a99a30b9df77d060c))


### Code Refactoring

* remove Lombok from the library modules ([d3e387c](https://github.com/catuns-spring-boot/spring-boot-base/commit/d3e387c0d6c764fcbd5a5272a0f4e2c35004b2e0))

## 1.0.5 (2026-12-16)


### Bug Fixes

* **autoconfigure:** enable constraint handling and fix exception properties ([d2bfa3a](https://github.com/catuns-spring-boot/spring-boot-base/commit/d2bfa3a3f80ba185a2621b99d55b9a91a85cb46c))
* **constraint:** correct user messages and stop leaking values from H2 ([fb65b1c](https://github.com/catuns-spring-boot/spring-boot-base/commit/fb65b1c983ee90dcc8b8a2d288f704e52376479c))
* **core:** keep framework status codes and stop leaking 500 messages ([8bb70c5](https://github.com/catuns-spring-boot/spring-boot-base/commit/8bb70c5415bd8577b845a62fb427b18c65b32cba))
* correct exception handling and constraint violation responses ([c5e385a](https://github.com/catuns-spring-boot/spring-boot-base/commit/c5e385a906bb67b4250a07f190c02865bee91665))


### Continuous Integration

* automate releases with release-please ([cd9664a](https://github.com/catuns-spring-boot/spring-boot-base/commit/cd9664a788d1b38e216563cf06d718c53fb36950))

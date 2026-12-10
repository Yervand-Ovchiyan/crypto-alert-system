---
name: spring-boot-4-notes
description: Spring Boot 4 changes that break code written in Spring Boot 3 style, such as moved packages, renamed starters, Jackson 3, and test setup. Use before writing pom dependencies, imports, JSON code, or test classes, and whenever a compile error mentions a missing package or class.
---

# Spring Boot 4 notes

This repo uses Spring Boot 4.1 with Spring Framework 7. Most examples online are Spring Boot 3. Code in Boot 3 style often fails to compile here. Check this list first.

## Known changes

* **Starters are split by technology.** The web starter is `spring-boot-starter-webmvc` (the old `spring-boot-starter-web` still exists but is deprecated). Test support is split too, for example `spring-boot-starter-webmvc-test` and `spring-boot-starter-data-jpa-test`.
* **Jackson 3.** Packages moved from `com.fasterxml.jackson.*` to `tools.jackson.*`. Prefer `tools.jackson.databind.json.JsonMapper`. Jackson 3 exceptions are unchecked (`JacksonException`). Jackson annotations such as `@JsonProperty` may still live under `com.fasterxml.jackson.annotation`. Check the real jar if unsure.
* **Mocks in Spring tests.** `@MockBean` and `@SpyBean` are gone. Use `@MockitoBean` and `@MockitoSpyBean` from `org.springframework.test.context.bean.override.mockito`.
* **HTTP clients in tests.** `@SpringBootTest` no longer sets up `MockMvc`, `TestRestTemplate`, or web clients by itself. Add the matching `@AutoConfigure...` annotation. `TestRestTemplate` moved to `org.springframework.boot.resttestclient`. Boot 4 also offers `RestTestClient`.
* **Slice test annotations moved.** For example `@WebMvcTest` is in `org.springframework.boot.webmvc.test.autoconfigure` and `@DataJpaTest` is in `org.springframework.boot.data.jpa.test.autoconfigure`.
* **Everything deprecated in Boot 3 is removed.** Some config properties were renamed.
* **JUnit** is version 6 (still the JUnit Jupiter API).

## When something does not compile

1. Search the real dependency jars or the Spring Boot 4.1 reference docs for the new location. Do not guess.
2. The official migration guide is at https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.0-Migration-Guide
3. Never fix an error by downgrading Spring Boot or by adding a Boot 3 library. If you are stuck after two tries, ask with the question protocol.

## Versions

At scaffold time, look up the latest 4.1.x patch release and use it. Report the exact version in the step report. After that, do not change versions without asking.

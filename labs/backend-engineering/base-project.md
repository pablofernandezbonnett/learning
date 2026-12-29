# Base Project Stack

The [base project](./base/README.md) is a single Spring Boot application in
`labs/backend-engineering/base/`.
Reuse the retail vocabulary from the [Spring Boot service slice](../spring-boot-sample/README.md).
The first slice reads the available stock for one SKU from PostgreSQL. One
schema migration and a small synthetic dataset give future tickets something
concrete to work on. Keep the HTTP endpoint, application logic and database
access easy to find in one `inventory` package.

## Baseline

| Component | Choice and purpose |
| --- | --- |
| Language and build | Java 25 LTS or Kotlin on JDK 25, Gradle Wrapper pinned to 9.9.3 with Kotlin DSL, and Spring Boot 4.2.0 with managed dependency versions. |
| HTTP | `spring-boot-starter-webmvc` for a synchronous JSON endpoint. |
| Database access | `spring-boot-starter-jdbc` and the PostgreSQL JDBC driver (`org.postgresql:postgresql`). Use explicit SQL so the first stock cases can show where the read, claim and transaction occur. |
| Schema | `spring-boot-starter-flyway` with `org.flywaydb:flyway-database-postgresql`. Use migrations for schema and constraints and a separate synthetic fixture for exercises. |
| Verification | `spring-boot-starter-test`, `spring-boot-testcontainers` and `org.testcontainers:testcontainers-postgresql` in test scope. Start PostgreSQL for the integration check so it covers the database engine used by the exercise. |
| Local runtime | Docker Compose runs PostgreSQL 17.12 and can also build and run the application through its Java 25 Dockerfile. Compose and Testcontainers use the same PostgreSQL image. |

The initial endpoint demonstrates a read from a migrated database for
a known SKU and consistent handling of an unknown SKU. The base project
documents the startup commands and `./gradlew build` as the verification entry
point.

## Persistence decision

| Option | Benefit | Cost |
| --- | --- | --- |
| **Start with Spring JDBC** | Keeps the SQL and affected-row count visible, which helps with stock and transaction exercises. | Mapping stays explicit and Hibernate-specific exercises need a separate starting revision or case. |
| **Start with Spring Data JPA** | Gives future mapping, fetching and N+1 exercises a shared base. | Adds ORM state and flush behaviour to the first database cases. Stock updates still need careful verification at the database boundary. |

The baseline uses Spring JDBC. Add JPA when an exercise needs Hibernate
behaviour. Bring in Bean Validation, Spring Security, Actuator, messaging,
or an AI adapter as the first relevant ticket
calls for it. This gives the lab a versioned, small starting point for
independent cases.

References include the [Spring Boot system requirements](https://docs.spring.io/spring-boot/system-requirements.html),
[starter list](https://docs.spring.io/spring-boot/reference/using/build-systems.html),
[database initialisation guide](https://docs.spring.io/spring-boot/how-to/data-initialization.html),
and [Testcontainers integration](https://docs.spring.io/spring-boot/reference/testing/testcontainers.html).

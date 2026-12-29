# Backend Engineering Lab Base

This service is the runnable starting point for the Backend Engineering Lab.
It models one retail operation, looking up available stock for a product SKU.
Use it to practise changing an existing backend through the lab's tickets.
The inventory endpoint has implementations in Java 25 and Kotlin. Both use
the same migrations, sample inventory, and HTTP checks.

## How it works

- **Request.** Spring Boot handles `GET /inventory/{sku}`. The inventory
  controller returns the SKU and available quantity, or `404` if the SKU
  does not exist.
- **Data.** The inventory repository uses Spring JDBC to read PostgreSQL.
  Flyway creates the schema from `src/main/resources/db/migration/`. The
  `local` profile adds synthetic inventory from `db/local/`.
- **Build and runtime.** Gradle packages the application as a runnable JAR.
  The [Dockerfile](./Dockerfile) builds it in a Java 25 JDK stage and runs it
  in a Java 25 runtime stage. [Compose](./compose.yaml) starts both the
  application and PostgreSQL. The [.dockerignore](./.dockerignore) controls
  which local files are sent to the image build.

## Run with Docker Compose

From this directory:

```sh
docker compose up --build -d
curl --retry 15 --retry-connrefused --retry-delay 1 -fsS \
  http://127.0.0.1:8080/inventory/SKU-001
```

The response is `{"sku":"SKU-001","available":5}`. `SKU-002` returns
`200` with zero units. An unknown SKU returns `404`. Compose publishes the
application on localhost port 8080 and PostgreSQL on localhost port 5433.
Set `APP_PORT` or `POSTGRES_PORT` before starting Compose if either is in use.
Use `docker compose down` to stop the services and keep the database volume.

## Run the application on your machine

Start PostgreSQL with Compose and run the application with Java 25:

```sh
docker compose up -d --wait database
SPRING_PROFILES_ACTIVE=local ./gradlew bootRun
```

The local profile in `application-local.yaml` uses the same synthetic
database credentials as Compose and reads `POSTGRES_PORT`. Compose supplies
a JDBC URL using the database service name when the JVM runs inside the
container.

To run the Kotlin implementation against the same database, use:

```sh
SPRING_PROFILES_ACTIVE=local ./gradlew -PlabLanguage=kotlin bootRun
```

## Verify

With Java 25 and a running Docker engine:

```sh
./gradlew build
./gradlew -PlabLanguage=kotlin build
```

The integration tests boot the HTTP service on a random port, run Flyway
against their own PostgreSQL container, and check available stock, zero
stock and missing SKUs. They use the same PostgreSQL image tag as Compose.
Gradle writes the Java JAR to `build/libs/` and the Kotlin JAR to
`build/kotlin/libs/`.

See the [stack rationale](../base-project.md) and [ticket index](../tickets/README.md).

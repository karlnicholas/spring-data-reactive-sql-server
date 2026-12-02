# spring-data-reactive-sql-server

A Spring Boot demonstration of a reactive REST API on Microsoft SQL Server with Spring Data R2DBC, and a working example of the [mssqllib](http://www.mssqllib.org) R2DBC driver.

[mssqllib](http://www.mssqllib.org) is a public-domain R2DBC driver for SQL Server. It speaks TDS over JDK NIO sockets and Reactor. This project depends on [`org.mssqllib.r2dbc.mssql:r2dbc-mssql:1.0.5`](http://www.mssqllib.org). Installation, the current release, authentication, and the Spring Boot guide are on that site.

## What the demo does

The HTTP stack is WebFlux. `spring-boot-starter-data-r2dbc` supplies the connection factory, the pool, and `DatabaseClient`. `DemoDataService` uses that client for SQL. The API is create, read, update, and delete on one table, `dbo.demodatareactive`, with an identity `id` and an `NVARCHAR(200)` column named `message`.

`src/main/resources/db/migration/V1__create_demodatareactive.sql` creates that table when the application starts and inserts two rows, so `GET /api/demodatareactive` returns data before you post your own. The API listens on port 8080.

## Prerequisites

- Java 21
- SQL Server listening on `localhost:1433`

The database and login are already on this machine. The application does not create them.

| | |
| --- | --- |
| Host | `localhost:1433` |
| Database | `demodatareactive` |
| Login | `demodatareactiveuser` |
| Password | `demodatareactivepassword` |

The login needs permission to create tables in `demodatareactive`. On this machine it is `dbo` in that database.

The password is in `application.properties` because this is a local demonstration. A deployed service should take it from the environment or a secret store.

## Run

```text
mvnw spring-boot:run
```

On Windows:

```text
mvnw.cmd spring-boot:run
```

## API

| Method | Path | Body | Result |
| --- | --- | --- | --- |
| `GET` | `/api/demodatareactive` | | Every row, ordered by `id` |
| `GET` | `/api/demodatareactive/{id}` | | One row, or `404` |
| `POST` | `/api/demodatareactive` | `{"message":"hello"}` | `201` and the stored row, including the new `id` |
| `PUT` | `/api/demodatareactive/{id}` | `{"message":"changed"}` | The updated row, or `404` |
| `DELETE` | `/api/demodatareactive/{id}` | | `204`, or `404` |
| `GET` | `/diagnostics/db` | | Active SQL Server principal, database, SPID, and version |
| `GET` | `/diagnostics/pool` | | Live R2DBC pool counts |
| `GET` | `/actuator/health` | | Spring Boot Actuator health (including R2DBC) |

`message` is required, must not be blank, and must be at most 200 characters. Anything else is `400`.

Try it. On Windows PowerShell, use `curl.exe` so PowerShell does not treat `curl` as `Invoke-WebRequest`:

```text
curl http://localhost:8080/api/demodatareactive

curl -X POST http://localhost:8080/api/demodatareactive -H "Content-Type: application/json" -d "{\"message\":\"hello from the mssqllib driver\"}"

curl -X PUT http://localhost:8080/api/demodatareactive/1 -H "Content-Type: application/json" -d "{\"message\":\"changed\"}"

curl -X DELETE http://localhost:8080/api/demodatareactive/3
```

## Tests

`mvnw test` starts the application against the same local SQL Server and walks create, read, update, and delete. The database from the previous section has to exist first.

## The driver in this project

The connection URL uses the mssqllib scheme `r2dbc:mssql://`. Host, port, and database are required. The driver id is `mssql`:

```text
spring.r2dbc.url=r2dbc:mssql://demodatareactiveuser:demodatareactivepassword@localhost:1433/demodatareactive?trustServerCertificate=true
```

`trustServerCertificate=true` skips the local certificate check.

Keep `io.r2dbc:r2dbc-mssql` off this classpath. Both jars register an `io.r2dbc.spi.ConnectionFactoryProvider`, and which one answers is then undefined.

`Statement.returnGeneratedValues` throws on this driver. Spring Data repository `save` of a new entity calls that method, so inserts in `DemoDataService` use `DatabaseClient` SQL with `OUTPUT INSERTED.id, INSERTED.message`. Queries, updates, and deletes are bound statements on the same client.

The connection factory name is `Microsoft SQL Server`. Spring Data maps that name to `SqlServerDialect`, so named parameters in `DatabaseClient` SQL are sent as `@` markers.

`message` is `NVARCHAR(200)`. With the driver's default `materializeLobs=false`, `row.get("message", String.class)` reads that bounded string.

`reactor-core` is excluded from the driver dependency so Spring Boot's Reactor version is the one on the classpath. The pom uses `spring-boot-starter-data-r2dbc` and `spring-boot-starter-webflux`, so Boot starts the reactive server and applies `spring.r2dbc.pool.*`.

To see driver and R2DBC logging:

```properties
logging.level.org.mssqllib.r2dbc.mssql=DEBUG
logging.level.org.springframework.r2dbc=DEBUG
```

More Spring Boot wiring, including Microsoft Entra login, is in the [mssqllib Spring Boot guide](http://www.mssqllib.org/spring.html). Installation, URL options, and moving from `io.r2dbc:r2dbc-mssql` are on the same site: [installation](http://www.mssqllib.org/install.html), [URL and options](http://www.mssqllib.org/reference.html), [migration](http://www.mssqllib.org/migration.html).

## Layout

```text
src/main/java/.../SpringDataReactiveSqlServerApplication.java
src/main/java/.../DemoDataController.java
src/main/java/.../DemoDataService.java
src/main/java/.../DemoData.java
src/main/java/.../DemoDataRequest.java
src/main/resources/application.properties
src/main/resources/db/migration/V1__create_demodatareactive.sql
```

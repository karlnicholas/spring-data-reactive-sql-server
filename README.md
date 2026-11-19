# spring-data-reactive-sql-server

A small Spring Boot WebFlux service that talks to Microsoft SQL Server through [mssqllib](https://mssqllib.org/), the R2DBC driver `org.mssqllib.r2dbc.mssql:r2dbc-mssql:1.0.1`.

The application reads and writes one table. Flyway creates that table at startup. Request handling uses R2DBC. Flyway uses JDBC, because Flyway does not speak R2DBC.

## What is already on SQL Server

The process does not create the database or the login. Those already exist on `localhost`:

| | |
| --- | --- |
| Host | `localhost:1433` |
| Database | `demodatareactive` |
| Login | `demodatareactiveuser` |
| Password | `demodatareactivepassword` |

The login needs permission to create tables in `demodatareactive`. On this machine it is `dbo` in that database.

The password is in `application.properties` because this is a local demonstration. A deployed service should take it from the environment or a secret store.

## Run

Java 21 is required.

```powershell
.\mvnw.cmd spring-boot:run
```

The API listens on port 8080.

```powershell
.\mvnw.cmd test
```

The tests start the application and use the same SQL Server database. They create one row, read it, change it, and delete it.

## API

| Method | Path | Body | Result |
| --- | --- | --- | --- |
| `GET` | `/api/demodatareactive` | | Every row, ordered by `id` |
| `GET` | `/api/demodatareactive/{id}` | | One row, or `404` |
| `POST` | `/api/demodatareactive` | `{"message":"hello"}` | `201` and the stored row, including the new `id` |
| `PUT` | `/api/demodatareactive/{id}` | `{"message":"changed"}` | The updated row, or `404` |
| `DELETE` | `/api/demodatareactive/{id}` | | `204`, or `404` |

`message` is required, must not be blank, and must be at most 200 characters. Anything else is `400`.

```powershell
curl.exe http://localhost:8080/api/demodatareactive

curl.exe -X POST http://localhost:8080/api/demodatareactive ^
  -H "Content-Type: application/json" ^
  -d "{\"message\":\"hello from the mssqllib driver\"}"

curl.exe -X PUT http://localhost:8080/api/demodatareactive/1 ^
  -H "Content-Type: application/json" ^
  -d "{\"message\":\"changed\"}"

curl.exe -X DELETE http://localhost:8080/api/demodatareactive/3
```

## Table

Flyway applies `src/main/resources/db/migration/V1__create_demodatareactive.sql` once and records it in `dbo.flyway_schema_history`.

```sql
CREATE TABLE dbo.demodatareactive (
    id INT IDENTITY(1, 1) NOT NULL CONSTRAINT pk_demodatareactive PRIMARY KEY,
    message NVARCHAR(200) NOT NULL
);
```

The first migration also inserts two rows so `GET /api/demodatareactive` returns something before you post your own.

## Why Flyway

Spring Boot can also run `schema.sql` through `spring.sql.init` on an R2DBC connection. That is enough for a throwaway script. It is a poor fit once the schema changes more than once:

- `spring.sql.init.mode` defaults to embedded databases. SQL Server is not embedded, so the scripts do nothing until the mode is changed.
- `always` runs the script on every start. The script then has to be written so a second run is safe, and there is no record of which version ran.
- Spring Boot's own guidance is to use one initializer. When Flyway or Liquibase is on the classpath, leave `schema.sql` and `data.sql` out. Support for mixing them is going away.

Flyway is the better default for this service, and for a reactive service in general:

- Each change is a versioned file, `V1__...sql`, `V2__...sql`, with a checksum.
- Startup migrates to the current version and stops if a script was edited after it had been applied.
- The history table shows what ran in each environment.
- Liquibase is the other tool Spring Boot runs the same way. Flyway is the one used here.

Flyway still opens a JDBC connection. There is no maintained R2DBC migration library that matches it. A short blocking migration during startup is the usual practice: the process should not accept traffic until the schema matches the code. Runtime queries stay on the reactive driver.

The two connections are separate properties:

- `spring.r2dbc.url` is `r2dbc:mssql://...` and is used by the API.
- `spring.flyway.url` is `jdbc:sqlserver://...` and is used only by Flyway.

`spring.datasource.*` is unset, so the application does not keep a JDBC pool of its own. `spring-boot-starter-flyway` is required on Spring Boot 4. `flyway-core` by itself does not turn the auto-configuration on. SQL Server also needs the `flyway-sqlserver` module and `mssql-jdbc`.

## Driver notes that this sample depends on

Do not add `io.r2dbc:r2dbc-mssql` to this project. Both jars register `io.r2dbc.spi.ConnectionFactoryProvider`, and which one answers a URL is then undefined.

The driver id is `mssql`. `sqlserver` is rejected. The port is required. For a SQL login, the user and password are in the URL:

```text
r2dbc:mssql://demodatareactiveuser:demodatareactivepassword@localhost:1433/demodatareactive?trustServerCertificate=true
```

`trustServerCertificate=true` skips certificate checks. That matches a local SQL Server. Leave it off when the JVM already trusts the server. There is no `ssl` option. Local servers usually encrypt the login and then drop TLS. Azure SQL keeps TLS for the session.

`Statement.returnGeneratedValues` throws `UnsupportedOperationException`. Spring Data repository `save` of a new entity calls that method, so this sample does not use a `ReactiveCrudRepository` for inserts. The insert is `DatabaseClient` SQL with `OUTPUT INSERTED.id, INSERTED.message`, which is the path the driver documents. Queries, updates, and deletes are bound statements on the same `DatabaseClient`. `spring-boot-starter-data-r2dbc` still supplies the connection factory, the pool, and `DatabaseClient`.

The factory name is `Microsoft SQL Server`. Spring Data already maps that name to `SqlServerDialect`, so named parameters in `DatabaseClient` SQL are sent as `@` markers. No custom dialect class is required.

`message` is `NVARCHAR(200)`, not `nvarchar(max)`. The default `materializeLobs=false` is correct. Add `materializeLobs=true` only if a query maps `varchar(max)`, `nvarchar(max)`, `varbinary(max)`, or `xml` to `String` or `byte[]`. With the default, those types are streamed and a `String` read throws.

`reactor-core` is excluded from the driver dependency so Spring Boot's Reactor version is the one on the classpath.

Driver reference: [installation](https://mssqllib.org/install.html), [Spring Boot](https://mssqllib.org/spring.html), [URL and options](https://mssqllib.org/reference.html), [migration from io.r2dbc:r2dbc-mssql](https://mssqllib.org/migration.html).

To see driver and R2DBC logging:

```properties
logging.level.org.mssqllib.r2dbc.mssql=DEBUG
logging.level.org.springframework.r2dbc=DEBUG
```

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

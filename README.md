# Auth Service

Standalone Java 21 / Spring Boot 4.2.1 authentication API built with Maven.
The SDD documents are in `docs/sdd/`.

## Requirements

- Java 21
- SQL Server database named `auth_service`
- Docker Desktop for the SQL Server Testcontainers integration tests

Maven is not required globally; `mvnw.cmd` downloads and uses Maven 3.9.9.

## Configure and run (PowerShell)

Set the SQL Server connection details and a Base64-encoded random signing key
of at least 32 bytes before starting the service:

```powershell
$env:DB_URL = 'jdbc:sqlserver://localhost:1433;databaseName=auth_service;encrypt=true;trustServerCertificate=true'
$env:DB_USERNAME = '<sql-server-user>'
$env:DB_PASSWORD = '<sql-server-password>'
$env:JWT_SECRET_BASE64 = '<base64-encoded-random-key-of-at-least-32-bytes>'
$env:JWT_ISSUER = 'auth-service'
$env:CORS_ALLOWED_ORIGINS = 'http://localhost:3000'
.\mvnw.cmd spring-boot:run
```

Flyway creates the schema on startup. Hibernate validates the schema and does
not update it. Never use a committed key or example credentials in production;
provide secrets through a managed secret store.

## Build and tests

```powershell
.\mvnw.cmd --batch-mode --no-transfer-progress test
.\mvnw.cmd --batch-mode --no-transfer-progress package
```

The SQL Server integration tests start a SQL Server Testcontainer and skip
automatically if Docker is unavailable.

## API

- `POST /api/v1/auth/register`
- `POST /api/v1/auth/login`
- `POST /api/v1/auth/refresh`
- `POST /api/v1/auth/logout` (bearer access token required)
- `GET /api/v1/auth/me` (bearer access token required)

See `docs/sdd/04-api-specification.md` for request, response, and error
contracts.

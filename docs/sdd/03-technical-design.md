# Phase 3: Technical Design

## Architecture

Use Java 21 and Spring Boot 4.2.1 with Maven. The initial Spring Boot 3.4.5
baseline and upgrade history are recorded in
`08-spring-boot-upgrade-spec.md`. Request flow is
`AuthController -> AuthService -> UserRepository / RefreshTokenRepository`.
Spring Security authenticates bearer JWTs through a stateless filter chain.
Controllers accept/return DTOs; JPA entities remain in persistence packages.
Common concerns live under `common` and `config`.

Proposed base package: `com.example.authservice`.

```text
com.example.authservice
├── auth.controller
├── auth.dto
├── auth.service
├── auth.security
├── user.entity
├── user.repository
├── role.entity
├── common.exception
├── common.response
└── config
```

## Data model

All tables use SQL Server `bigint IDENTITY` primary keys and UTC timestamps
stored as `datetime2`. Flyway creates the schema. `spring.jpa.hibernate.ddl-auto`
is `validate`.

| Table | Columns and constraints |
|---|---|
| `users` | `id bigint` PK; `full_name nvarchar(120)`; `email nvarchar(254)`; `username nvarchar(32)`; `password_hash nvarchar(100)`; `enabled bit`; `account_non_locked bit`; `created_at datetime2`; `updated_at datetime2`. Unique indexes on normalized `email` and `username`. |
| `roles` | `id bigint` PK; `name nvarchar(32)` unique. Seed `STUDENT` and `ADMIN`; only `STUDENT` is assignable through public registration. |
| `user_roles` | `user_id bigint` FK to `users`; `role_id bigint` FK to `roles`; composite PK `(user_id, role_id)` and index on `role_id`. |
| `refresh_tokens` | `id bigint` PK; `user_id bigint` FK to `users`; `token_hash varchar(64)` unique; `created_at`, `expires_at`, nullable `revoked_at` as `datetime2`; index on `(user_id, expires_at)`. Only SHA-256 token hashes are persisted. |

Email and username normalization occurs in the service before uniqueness
checks and persistence. Unique database constraints cover race conditions.

## API DTOs and contracts

API version prefix: `/api/v1`. All responses are JSON. Error responses use
`timestamp`, `status`, `code`, `message`, and optional `fieldErrors`. Passwords,
hashes, and refresh-token hashes are never serialized.

| Endpoint | Authentication | Request | Success |
|---|---|---|---|
| `POST /auth/register` | Public | `RegisterRequest(fullName,email,username,password)` | 201 `UserResponse(id,fullName,email,username,roles)` |
| `POST /auth/login` | Public | `LoginRequest(identifier,password)` | 200 `TokenResponse(accessToken,tokenType,expiresIn,refreshToken,user)` |
| `POST /auth/refresh` | Public | `RefreshRequest(refreshToken)` | 200 `TokenResponse(...)`, rotated refresh token |
| `POST /auth/logout` | Bearer JWT | `LogoutRequest(refreshToken)` | 204; revokes refresh token |
| `GET /auth/me` | Bearer JWT | None | 200 `UserResponse(...)` |

The precise validation, examples, statuses, and error responses are defined in
`04-api-specification.md`.

## Registration and authentication flow

1. Validate input, normalize email/username, enforce password policy, and
   check for conflicts.
2. BCrypt-encode the password and assign the persisted `STUDENT` role inside
   a transaction. The database unique constraints resolve races.
3. For login, authenticate `identifier` against the normalized email or
   username and password using Spring Security's `AuthenticationManager`.
   Disabled/locked users are denied. Return one generic invalid-credentials
   response for unknown identities and bad passwords.
4. Issue a short-lived HS256 JWT. Obtain key material only from a Base64
   environment setting representing at least 256 bits. Include `sub`, `iss`,
   `iat`, and `exp`; validate signature, issuer, and expiration for requests.
5. Generate 32 cryptographically random bytes for the opaque refresh token;
   return its Base64URL representation and persist only its SHA-256 hex hash.
6. On refresh, hash and look up the presented token, verify expiry/revocation,
   atomically revoke it and store a new token hash. Reuse/invalid tokens are
   rejected. Logout revokes the submitted refresh token for the authenticated
   user.

## Security configuration

Use Spring Security's `PasswordEncoder` with BCrypt. Permit anonymous access
only to register, login, and refresh. Require JWT authentication for logout
and `/me`; all other routes are denied by default. Configure stateless session
management and a JSON `AuthenticationEntryPoint`/`AccessDeniedHandler`.
Disable CSRF because this API uses explicit bearer credentials and does not
authenticate from cookies. Configure CORS from an environment property, with
no wildcard origin combined with credentials. Do not log request credentials.

The signing key, issuer, expiration settings, SQL Server URL/user/password,
and CORS origins are external configuration. Production configuration must
provide a strong signing key and database credentials. No secrets are checked
in.

## Validation and error handling

Use Jakarta Bean Validation for DTO required fields, email, name/username
length, and username format. Enforce the UTF-8 byte limit and password class
count in a dedicated password validator. Centralized exception advice maps
field validation to 400, duplicate values to 409, unauthenticated to 401,
forbidden to 403, and unexpected errors to a generic 500 response. Do not
return stack traces or persistence details to clients.

## Transactions and migrations

Registration is one write transaction. Refresh token rotation is one
transaction so the old token cannot be consumed twice. Logout revocation is
transactional and scoped to the authenticated user. Login is read-only except
for refresh-token insertion. Flyway SQL migrations create tables, indexes,
foreign keys, and seed roles. Hibernate validates, but does not manage, the
production schema.

## Dependencies and runtime

Use Spring Boot 4 Web MVC, Jackson, Security, Data JPA, Validation, Flyway,
SQL Server JDBC, JJWT API/implementation/Jackson, focused Web MVC/JPA/Security
test starters, and Testcontainers MSSQL/JUnit. Let the Boot BOM manage
platform dependencies and keep Flyway SQL Server support aligned with its
managed Flyway core version. Do not add a refresh-token endpoint dependency
beyond the explicit contract. SQL Server Testcontainers require Docker and
the SQL Server EULA environment setting.

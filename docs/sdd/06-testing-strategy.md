# Phase 7: Testing Strategy

## Test levels

- **Unit:** JUnit 5 and Mockito for service-level rules and interactions.
- **Web/security:** Spring Boot test support and Spring Security Test for
  validation, endpoint permissions, bearer-token behavior, and error bodies.
- **Persistence/integration:** Testcontainers SQL Server for Flyway,
  repository constraints, and end-to-end HTTP flows. Tests require Docker and
  the SQL Server EULA environment value; do not silently substitute a
  different database for SQL Server-specific behavior.

## Required focused cases

| Area | Cases and assertions |
|---|---|
| Registration | Valid request persists one user with BCrypt hash and STUDENT role; duplicate normalized email and username conflict; malformed email, missing values, invalid username, weak or oversized UTF-8 password return field validation; response omits password/hash and role input cannot assign ADMIN. |
| Login | Email and username success; wrong password and unknown identity have identical status/message; disabled and locked accounts fail with the same generic response. |
| JWT | Valid token authenticates; expired, malformed, tampered, and wrong-key tokens return 401; token claims include issuer, subject, issued-at, and 15-minute expiration. |
| Refresh/logout | Database stores only a hash; refresh rotates and invalidates old token; expired, revoked, reused, and unknown tokens fail; logout revokes only the authenticated user's token. |
| HTTP security | Register/login/refresh are public; `/me` and logout reject missing/invalid bearer credentials; valid bearer credentials access `/me`; other routes are denied by default. |
| Persistence/migrations | Flyway creates schema and roles; user-role and refresh-token foreign keys work; normalized unique indexes reject duplicate values. |

## Execution and reporting

Run focused tests first, then the full Maven verification suite. Record exact
commands, pass/fail results, and environment limitations in
`07-implementation-report.md`. If Maven or Docker is unavailable, state that
the relevant tests were not run; do not infer success from source inspection.

The current implementation has focused password-policy, JWT, and registration
service unit tests, plus SQL Server Testcontainers tests for registration,
login, password hashing, role assignment, protected access, refresh rotation,
logout, and consistent disabled/locked/unknown-user login errors. In the
current environment the unit tests execute; integration tests are skipped
automatically because Docker is unavailable.

For the Spring Boot upgrade, also verify Jackson 3 serialization for all API
responses, unchanged status codes/JSON field names, successful Flyway startup
and Hibernate schema validation, and no deprecated configuration properties.
The detailed phased upgrade acceptance criteria are in
`08-spring-boot-upgrade-spec.md`.

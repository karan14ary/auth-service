# Phase 2: User Authentication Requirements

## Scope and assumptions

This is a standalone REST service using Java 21, Maven, Spring Boot 4.2.1,
Spring Security, Spring Data JPA, Hibernate, Bean Validation, SQL Server,
Flyway, BCrypt, and JWT access tokens. The service provides registration,
login, token refresh, logout, and the authenticated user's profile. It does
not include email verification, password reset, social login, MFA, or an
administrative user-management API.

The original SDD baseline was Spring Boot 3.4.5. The compatibility upgrade to
4.2.1 is recorded in `08-spring-boot-upgrade-spec.md`.

Email and username matching are case-insensitive. Email is trimmed and
lowercased before storage; usernames are trimmed and stored lowercase.
Registration assigns `STUDENT` on the server. Client-provided role fields are
not accepted. Access tokens last 15 minutes; refresh tokens last 30 days and
are rotated on refresh. Logout revokes the presented refresh token. An
already-issued access token remains valid until its short expiration.

## Functional requirements and acceptance criteria

### Registration

| ID | Requirement | Measurable acceptance criterion |
|---|---|---|
| AUTH-REG-001 | Accept full name, email, username, and password. | A valid request containing all four fields creates one account and returns HTTP 201. |
| AUTH-REG-002 | Validate required fields and input formats. | Missing/blank names, invalid email, names outside 1–120 characters, and usernames outside 3–32 characters or not matching `[a-zA-Z0-9][a-zA-Z0-9._-]*` are rejected with HTTP 400 and field errors. |
| AUTH-REG-003 | Enforce unique email and username. | Duplicate normalized email or username returns HTTP 409; database constraints also prevent concurrent duplicate inserts. |
| AUTH-REG-004 | Enforce password strength. | Passwords must be 12–72 UTF-8 bytes and contain at least three of lowercase, uppercase, digit, and non-alphanumeric character classes; otherwise return HTTP 400. |
| AUTH-REG-005 | Hash passwords using BCrypt. | The persisted credential is a BCrypt hash, never the submitted password; authentication succeeds using the original password. |
| AUTH-REG-006 | Assign the default role securely. | Every registered user receives `STUDENT`; the request has no role property and cannot create an `ADMIN` assignment. |
| AUTH-REG-007 | Return a safe registration response. | HTTP 201 returns user ID, full name, normalized email, username, and role names; no password or password hash appears in any response. |

### Login and token lifecycle

| ID | Requirement | Measurable acceptance criterion |
|---|---|---|
| AUTH-LOGIN-001 | Authenticate by email or username and password. | A valid normalized email or username with its password returns HTTP 200 and an access token. |
| AUTH-LOGIN-002 | Respond safely to invalid credentials. | Unknown identity and incorrect password return the same HTTP status and generic message; neither response reveals account existence. |
| AUTH-LOGIN-003 | Issue signed, expiring JWT access tokens. | Successful login returns a signed HS256 JWT with subject, issuer, issued-at, and expiration claims; expiration is 15 minutes from issuance. |
| AUTH-LOGIN-004 | Issue and rotate refresh tokens. | Login returns an opaque refresh token; a valid refresh request revokes the old token and returns a distinct replacement with a new access token. |
| AUTH-LOGIN-005 | Enforce refresh expiration and revocation. | Expired, revoked, unknown, or reused refresh tokens are rejected with HTTP 401 and never yield a new access token. |
| AUTH-LOGIN-006 | Support logout. | Logout revokes the submitted refresh token; a subsequent refresh with it returns HTTP 401. |
| AUTH-LOGIN-007 | Reject disabled or locked accounts. | Disabled and locked users cannot authenticate; the response is the same generic HTTP 401 used for other invalid login attempts. |

### Security and API behavior

| ID | Requirement | Measurable acceptance criterion |
|---|---|---|
| AUTH-SEC-001 | Never persist plain-text passwords. | Repository and integration tests verify persistence contains a BCrypt hash and responses do not contain the password or hash. |
| AUTH-SEC-002 | Authenticate protected requests with Spring Security. | `/api/v1/auth/me` returns HTTP 401 without a valid bearer JWT and HTTP 200 with one. |
| AUTH-SEC-003 | Verify JWT signature and expiration. | Missing, malformed, tampered, wrongly signed, or expired tokens are rejected with HTTP 401. |
| AUTH-SEC-004 | Keep only intended endpoints public. | Register, login, and refresh permit anonymous requests; logout and `/me` require authentication. |
| AUTH-SEC-005 | Externalize secrets and sensitive settings. | Startup fails when required signing configuration is missing/invalid; no JWT secret or database password is committed. |
| AUTH-SEC-006 | Avoid sensitive log disclosure. | Authentication paths do not log raw passwords, bearer tokens, refresh tokens, or signing secrets. |
| AUTH-SEC-007 | Apply stateless API protections. | Security uses stateless sessions and disables CSRF for this bearer-token-only API; CORS allows only configured origins. |
| AUTH-SEC-008 | Return consistent error responses. | Validation, conflict, authentication, and authorization failures use the documented JSON error envelope; authentication failures do not expose account existence. |

### Quality requirements

| ID | Requirement | Measurable acceptance criterion |
|---|---|---|
| AUTH-NFR-001 | Keep a maintainable layered design. | HTTP controllers delegate to services, persistence is behind repositories, and API DTOs do not expose JPA entities. |
| AUTH-NFR-002 | Persist schema changes safely. | Flyway owns schema creation; Hibernate uses `ddl-auto=validate`, never production schema auto-update. |
| AUTH-NFR-003 | Make behavior testable. | Focused JUnit 5/Mockito tests cover service rules; integration tests cover SQL Server persistence and HTTP security when Docker is available. |
| AUTH-NFR-004 | Apply transaction boundaries. | Registration and refresh rotation are transactional; database uniqueness constraints remain authoritative under concurrent requests. |
| AUTH-NFR-005 | Keep configuration deployable. | Database URL/credentials, signing key, issuer, and CORS origins are externally configurable, with no production credentials in defaults. |

## Out of scope

Email verification, password reset, lockout policy, rate limiting, MFA,
administrative role assignment, refresh-token family theft detection, and
access-token revocation are not implemented in this scope. Deployment-specific
rate limiting and secret provisioning remain operational responsibilities.

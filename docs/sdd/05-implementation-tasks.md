# Phase 5: Implementation Task Breakdown

Statuses are updated as work is completed. Dependencies below are actual
prerequisites, not merely the order shown.

| ID | Status | Description | Requirements | Files affected | Dependencies | Acceptance criteria and tests |
|---|---|---|---|---|---|---|
| TASK-001 | Done | Create Maven/Spring Boot project and external configuration. | AUTH-NFR-005 | `pom.xml`, `mvnw.cmd`, `.mvn/wrapper`, `src/main/resources/application.yml`, `.gitignore` | None | Java 21 project and Maven Wrapper compile; secrets are environment-configured. |
| TASK-002 | Done | Create user and role entities/repositories. | AUTH-REG-003, AUTH-REG-006, AUTH-LOGIN-007 | `user/entity`, `user/repository`, `role/entity`, `role/repository` | TASK-001 | Models include unique identities, status flags, STUDENT role; service unit tests pass. |
| TASK-003 | Done (runtime pending) | Add Flyway schema and seed role migration. | AUTH-NFR-002, AUTH-REG-003 | `src/main/resources/db/migration/V1__auth_schema.sql` | TASK-001 | SQL migration is packaged; execution awaits SQL Server/Docker availability. |
| TASK-004 | Done | Implement DTO validation and common error responses. | AUTH-REG-001, AUTH-REG-002, AUTH-REG-004, AUTH-SEC-008 | `auth/dto`, `common/exception`, `common/response` | TASK-001 | Password policy and validation source compile; validator tests pass. |
| TASK-005 | Done | Implement BCrypt registration and safe user response. | AUTH-REG-001–007, AUTH-SEC-001 | `auth/service`, `user/service`, related tests | TASK-002, TASK-003, TASK-004 | Registration normalization, STUDENT assignment, hash, and conflicts implemented; service tests pass. |
| TASK-006 | Done | Implement JWT issuance/verification and refresh-token persistence. | AUTH-LOGIN-003–006, AUTH-SEC-003, AUTH-SEC-005 | `auth/security`, `auth/service`, `refresh_token/entity`, `refresh_token/repository` | TASK-001, TASK-002, TASK-003 | JWT unit tests pass; SQL integration coverage is present but Docker-gated. |
| TASK-007 | Done | Configure stateless Spring Security and CORS. | AUTH-SEC-002–007 | `config/SecurityConfig.java`, security handlers | TASK-001, TASK-006 | Stateless route policy and handlers compile; protected route integration coverage is present but Docker-gated. |
| TASK-008 | Done | Implement login, refresh, logout, and `/me` services/controllers. | AUTH-LOGIN-001–007, AUTH-SEC-002, AUTH-SEC-004 | `auth/controller`, `auth/service`, DTOs | TASK-002, TASK-004, TASK-006, TASK-007 | All documented endpoint handlers are implemented; service tests pass. |
| TASK-009 | Blocked (tests added) | Add SQL Server integration and security tests. | AUTH-NFR-003, AUTH-SEC-001–004 | `src/test/java`, `pom.xml` | TASK-003, TASK-005, TASK-006, TASK-007, TASK-008 | Three SQL Server Testcontainers integration tests are present but skipped because Docker is unavailable. |
| TASK-010 | Done | Verify build, synchronize API docs and implementation report. | All | `README.md`, `docs/sdd/04-api-specification.md`, `06-testing-strategy.md`, `07-implementation-report.md`, tests | TASK-001–009 | Maven test/package pass; three Docker-gated tests and database startup remain unverified and are reported. |
| UPG-001 | Done | Specify and review the Spring Boot 4 migration. | Platform upgrade | `docs/sdd/08-spring-boot-upgrade-spec.md` | None | Upgrade target, compatibility scope, phased tasks, and acceptance criteria documented and reviewed before source changes. |
| UPG-002 | Done | Establish a passing latest Spring Boot 3.5.x intermediate baseline. | Platform upgrade | `pom.xml`, `SecurityConfig.java` | UPG-001 | Spring Boot 3.5.16 `clean verify` passed; deprecated DaoAuthenticationProvider APIs were removed. |
| UPG-003 | Done | Upgrade Maven dependency management and modular starters to Spring Boot 4.2.1. | Platform upgrade | `pom.xml` | UPG-002 | Dependency tree resolves with Boot 4.2.1, Spring 7.1.1, Security 7.2.1, Flyway 12.11.0, and Jackson 3.1.9. |
| UPG-004 | Done | Migrate Jackson 2 direct imports and resolve framework API changes. | Platform upgrade | `SecurityConfig.java`, `AuthFlowIntegrationTest.java` | UPG-003 | Production/test compilation passes against Jackson 3 with no deprecated API warnings. |
| UPG-005 | Blocked (runtime verification) | Run migration, authentication, and API regression tests. | Platform upgrade | Test suite, SQL Server runtime | UPG-004 | 9 tests pass; 3 SQL Server integration tests are skipped because Docker is unavailable. |
| UPG-006 | In progress | Finalize configuration and update upgrade verification report. | Platform upgrade | `README.md`, `pom.xml`, `docs/sdd/07-implementation-report.md` | UPG-005 | Documentation reflects Boot 4.2.1; live SQL Server startup/migration validation remains blocked. |

## Task details

### TASK-001 — Project and configuration

Create a Maven project using the selected Java 21/Spring Boot baseline, package
structure `com.example.authservice`, environment-backed SQL Server/JWT/CORS
settings, and safe local defaults that do not contain secrets. Add the
dependencies listed in the design. Acceptance requires a Maven compile when
Maven is available.

### TASK-002/TASK-003 — Persistence

Model users, roles, user-role mapping, and refresh-token hashes. Use database
unique constraints for normalized email/username and Flyway for schema
creation. Test repository persistence and duplicate constraint behavior.

### TASK-004/TASK-005 — Registration

Define request/response DTOs and validation. Normalize identities, enforce
password policy, hash with BCrypt, assign STUDENT, and map duplicate conflicts
without exposing entity fields. Test invalid input, duplicates, role, and hash.

### TASK-006/TASK-008 — Authentication lifecycle

Use external HS256 key material, short-lived JWT access tokens, opaque
refresh tokens stored as hashes, atomic rotation, and user-scoped revocation.
Authenticate email/username through Spring Security. Test valid/invalid
credentials, disabled/locked users, expired/invalid JWT, refresh rotation,
and logout.

### TASK-007/TASK-009 — HTTP security and integration

Use stateless bearer security, secure public route allowlisting, configured
CORS, and consistent JSON errors. Test access to protected routes with
missing/invalid/valid tokens. Run SQL Server Testcontainers tests when Docker
is present.

### TASK-010 — Verification and reporting

Run the narrow available build/test commands; do not claim unexecuted tests
passed. Keep the specification and API contract synchronized with actual
behavior and list environment-blocked validation in the implementation
report.

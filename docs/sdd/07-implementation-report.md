# Phase 8: Implementation Report

## Status

The authentication application is upgraded to Spring Boot 4.2.1. Maven
compilation, unit tests, and package creation passed. SQL Server integration
tests were skipped because Docker is unavailable; therefore database
migration execution and a live application startup were not verified.

## Planned scope

- Registration with normalized unique identities, BCrypt password storage,
  and server-assigned STUDENT role.
- Login by email or username; HS256 access JWT and rotating opaque refresh
  token.
- Authenticated logout and current-user endpoints.
- SQL Server persistence, Flyway schema, stateless Spring Security, and
  documented JSON error responses.

## Architecture

Standalone Maven/Spring Boot 4.2.1 service, layered
controller/service/repository design, base package
`com.example.authservice`; SQL Server is configured externally. The framework
upgrade did not change authentication architecture or API contracts. See
`03-technical-design.md` and `08-spring-boot-upgrade-spec.md`.

## Files created and modified

- Build/runtime: `pom.xml`, `.gitignore`, `.mvn/wrapper/maven-wrapper.jar`,
  `.mvn/wrapper/maven-wrapper.properties`, `mvnw.cmd`, `README.md`,
  `src/main/resources/application.yml`.
- Application files: `AuthServiceApplication.java`;
  `auth/controller/AuthController.java`;
  `auth/dto/{LoginRequest,LogoutRequest,PasswordPolicy,PasswordPolicyValidator,RefreshRequest,RegisterRequest,TokenResponse,UserResponse}.java`;
  `auth/security/{JwtAuthenticationFilter,JwtService}.java`;
  `auth/service/AuthService.java`;
  `user/{entity/User.java,repository/UserRepository.java,service/AuthUserDetailsService.java}`;
  `role/{entity/Role.java,repository/RoleRepository.java}`;
  `refresh_token/{entity/RefreshToken.java,repository/RefreshTokenRepository.java}`;
  `config/SecurityConfig.java`;
  `common/exception/{ApiException,AuthenticationFailedException,GlobalExceptionHandler,UserConflictException}.java`;
  `common/response/ApiError.java`.
- Database: `src/main/resources/db/migration/V1__auth_schema.sql` creates
  `users`, `roles`, `user_roles`, and `refresh_tokens`, with foreign keys,
  unique constraints/indexes, and STUDENT/ADMIN seed roles. Migration source is
  present; it was not run against SQL Server in this environment.
- Tests: `auth/dto/PasswordPolicyValidatorTest.java`,
  `auth/security/JwtServiceTest.java`,
  `auth/service/AuthServiceTest.java`, and
  `AuthFlowIntegrationTest.java` cover password policy, JWT, registration
  service, and Testcontainers HTTP flows.
- SDD: all seven original documents and the upgrade specification in
  `docs/sdd/` are synchronized with the implementation and verification
  results.

## API endpoints

Implemented endpoints are:

- `POST /api/v1/auth/register`
- `POST /api/v1/auth/login`
- `POST /api/v1/auth/refresh`
- `POST /api/v1/auth/logout`
- `GET /api/v1/auth/me`

See `04-api-specification.md` for request/response contracts.

## Test results

Commands executed from `D:\download\auth-service`:

- `.\mvnw.cmd --batch-mode --no-transfer-progress '-Dmaven.compiler.showDeprecation=true' clean verify`
  on Spring Boot 4.2.1 — **BUILD SUCCESS**; 12 tests discovered, 9 passed,
  0 failures/errors, and 3 SQL Server integration tests skipped because Docker
  is unavailable.
- `.\mvnw.cmd --batch-mode --no-transfer-progress clean verify` on the
  intermediate Spring Boot 3.5.16 baseline — **BUILD SUCCESS**.
- `.\mvnw.cmd --batch-mode --no-transfer-progress test` on the original baseline — **BUILD SUCCESS**;
  12 tests discovered, 9 passed, 0 failures/errors, 3 SQL Server integration
  tests skipped because no Docker environment is available.
- `.\mvnw.cmd --batch-mode --no-transfer-progress dependency:tree` with
  framework/Jackson/Flyway filters — **BUILD SUCCESS**; resolved Boot 4.2.1,
  Spring Framework 7.1.1, Spring Security 7.2.1, Flyway 12.11.0, and Jackson
  3.1.9 through the Boot BOM.

The build used Java 21 and the Maven Wrapper. The Boot 4.2.1 `clean verify`
also packaged the executable Spring Boot JAR. SQL Server migrations,
Testcontainers integration behavior, configuration diagnostics at application
startup, and live database startup were not exercised.

## Requirement status

The registration, login, refresh/logout, JWT validation, protected profile,
password hashing, role assignment, validation, and externalized configuration
requirements have corresponding implementation and test coverage. Actual
SQL Server migration/persistence acceptance remains pending the Docker-gated
integration run.

Upgrade requirements AUTH-UPG-001, AUTH-UPG-002, AUTH-UPG-004, AUTH-UPG-005,
and AUTH-UPG-006 pass at compile/dependency level. AUTH-UPG-003 persistence
runtime checks and AUTH-UPG-007 live configuration/startup checks remain
unverified because Docker and SQL Server are unavailable. The integration
tests compiled but were skipped; they are not reported as passing.

## Known limitations and outstanding tasks

- Start Docker Desktop and rerun `.\mvnw.cmd test` to execute all three
  SQL Server-backed HTTP integration tests and validate Flyway/schema mapping.
- Supply a reachable SQL Server database and strong external JWT key, then
  start the service to verify deployment configuration and migrations.
- Rate limiting, email verification, password reset, account lockout policy,
  MFA, and access-token revocation remain intentionally out of scope.
- Logout revokes refresh credentials only; an already issued access JWT stays
  valid until its 15-minute expiration.

Requirements are specified in `02-user-authentication-spec.md`; implementation
task statuses, including the Docker-blocked test execution, are in
`05-implementation-tasks.md`.

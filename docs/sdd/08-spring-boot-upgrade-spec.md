# Spring Boot Upgrade Specification

## Change record

- Baseline: Spring Boot 3.4.5, Java 21, Maven.
- Target: Spring Boot 4.2.1 (4.2.0 was requested; 4.2.1 is the latest
  maintenance release available when this change was planned).
- Recommendation: pass through the latest Spring Boot 3.5.x release before
  moving to Boot 4, as advised by the
  [official migration guide](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.0-Migration-Guide).
- Scope: framework/dependency compatibility only. Do not change auth behavior,
  API contracts, SQL schema, or token lifetimes unless a compatibility issue
  requires and documents a separate design decision.

## Phase 1: Upgrade repository analysis

The existing Maven project targets Java 21 and uses Spring Boot 3.4.5 with
Spring MVC, Security, Data JPA, Validation, SQL Server, Flyway, JJWT, and
Testcontainers. The Maven Wrapper is present. The POM explicitly pins Flyway
10.20.1 and Testcontainers 1.20.6. Application code imports Jackson 2
`com.fasterxml.jackson.databind.ObjectMapper` in the security error handler
and integration test. The existing SQL Server test suite is Docker-gated;
Docker was unavailable during the previous validation.

The migration guide documents Boot 4's modular starter changes, Spring
Framework 7 / Spring Security 7 / Jakarta EE 11 baseline, Jackson 3 migration,
and property migration support. Java 21 satisfies Boot 4's Java 17 minimum.

## Phase 2: Upgrade requirements and acceptance criteria

| ID | Requirement | Acceptance criterion |
|---|---|---|
| AUTH-UPG-001 | Upgrade the managed Spring Boot platform to 4.2.1. | The Maven parent resolves to 4.2.1 and `clean package` succeeds on Java 21. |
| AUTH-UPG-002 | Preserve the public authentication API. | Existing endpoint paths, methods, status codes, JSON field names, and security permissions remain unchanged; API integration tests pass. |
| AUTH-UPG-003 | Preserve persistence behavior. | Flyway migration V1 remains unchanged, Hibernate validates the SQL Server schema, and Testcontainers persistence tests pass when Docker is available. |
| AUTH-UPG-004 | Align application and test dependencies with Boot 4 modules. | No unresolved/deprecated Boot 3 starter is intentionally retained; dependency tree resolves without overriding Boot-managed Spring versions. |
| AUTH-UPG-005 | Migrate direct Jackson usage to the supported Boot 4 JSON stack. | Production and test sources compile against Jackson 3, or any temporary Jackson 2 compatibility is explicitly recorded and removed before completion. |
| AUTH-UPG-006 | Preserve authentication/security behavior. | Password policy, BCrypt, JWT verification/expiry, refresh rotation/revocation, generic login failures, and endpoint authorization tests pass. |
| AUTH-UPG-007 | Keep deployment settings valid. | Configuration property diagnostics show no deprecated/renamed properties; startup succeeds against SQL Server with external credentials and JWT key. |

## Phase 3: Technical design

- Retain Java 21, Maven, SQL Server, Flyway migrations, JJWT, and the existing
  layered application architecture.
- Change the managed Boot baseline to 4.2.1 after first establishing a
  passing latest-3.5.x intermediate state.
- Use Boot 4 modular starters: Web MVC, Jackson, Flyway, and focused Web MVC,
  Data JPA, and Security test starters. Keep Data JPA, Security, and
  Validation starters.
- Let the Boot BOM manage platform and Flyway versions. Keep the SQL Server
  Flyway database module, but remove the old Flyway version override unless a
  documented compatibility test requires one.
- Move direct Jackson imports from `com.fasterxml.jackson.databind` to the
  Jackson 3 `tools.jackson.databind` packages. JJWT's Jackson 2 adapter is an
  independent integration; verify that its transitive dependencies do not
  replace Boot's Jackson 3 mapper.
- Do not change API DTOs, database entities, migration V1, authentication
  requirements, or security rules for framework migration alone.
- Add `spring-boot-properties-migrator` only temporarily if needed to identify
  changed configuration properties; remove it from the final dependency set.

## Phase 4: API contract impact

No API changes are planned. The existing API specification remains the
acceptance contract. Any discovered serializer or HTTP status change must be
resolved or explicitly approved and documented before release.

## Phase 5: Implementation task breakdown

| ID | Status | Description | Files affected | Dependencies | Acceptance |
|---|---|---|---|---|---|
| UPG-001 | Done | Update this upgrade specification and record dependency baseline. | `docs/sdd/08-spring-boot-upgrade-spec.md`, SDD task/test docs | None | Scope and measurable criteria are reviewed before source changes. |
| UPG-002 | Done | Establish the latest Spring Boot 3.5.x intermediate build and remove deprecated APIs. | `pom.xml`, `SecurityConfig.java` | UPG-001 | Boot 3.5.16 `clean verify` passed; deprecated authentication provider construction was removed. |
| UPG-003 | Done | Upgrade POM to Boot 4.2.1 and replace/align modular production and test starters. | `pom.xml` | UPG-002 | Dependency tree resolves with platform dependencies managed by the Boot BOM. |
| UPG-004 | Done | Migrate Jackson 2 direct imports and address compile-time API changes. | `SecurityConfig.java`, `AuthFlowIntegrationTest.java` | UPG-003 | Production/test compilation passes against Jackson 3 with no deprecated API warnings. |
| UPG-005 | Blocked (runtime verification) | Run unit, HTTP/security, SQL Server migration, and persistence regression tests. | Test sources and SQL Server runtime | UPG-004 | 9 tests pass; 3 Testcontainers tests are skipped because Docker is unavailable. |
| UPG-006 | In progress | Verify configuration/startup and update final report. | `pom.xml`, README, SDD report | UPG-005 | Build/report are updated; SQL Server startup and migration checks await Docker/database access. |

## Phase 6: Implementation constraints

Upgrade incrementally and preserve existing authentication behavior. Do not
edit Flyway migration V1 or change public DTOs to accommodate framework
defaults without documenting the impact. Run the smallest relevant Maven
verification after each task. Keep the original SDD records as the baseline
and use this document to track the upgrade decision and target.

## Phase 7: Verification plan

Run, in order:

1. `.\mvnw.cmd --batch-mode --no-transfer-progress clean verify` after the
   Boot 3.5.x intermediate update.
2. Dependency resolution/tree review after the Boot 4.2.1 POM change.
3. Focused unit tests and the full `clean verify` suite.
4. SQL Server Testcontainers tests and Flyway/Hibernate validation when Docker
   is available.
5. Application startup and endpoint smoke checks against configured SQL
   Server.

## Phase 8: Reporting

The Boot 4.2.1 build and package are successful and are recorded in
`07-implementation-report.md`. Runtime acceptance is not fully complete:
Docker-backed migration, persistence, and HTTP checks remain blocked and are
listed as outstanding rather than claimed as passed.

The verified dependency tree resolves Spring Boot 4.2.1, Spring Framework
7.1.1, Spring Security 7.2.1, Flyway 12.11.0, and Jackson 3.1.9 from Boot
dependency management; Testcontainers is explicitly set to 1.21.4. The Maven
build passes with Jackson 3 imports and no deprecated-API compiler warnings.
Configuration/startup diagnostics against an actual SQL Server were not
possible in the current environment.

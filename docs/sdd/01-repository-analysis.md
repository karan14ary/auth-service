# Phase 1: Repository Analysis

## Scope inspected

The requested destination is `D:\download\auth-service`. The top level of
`D:\download` contains no Maven or Gradle project descriptor. A shallow check
of its existing immediate child directories found no Maven or Gradle build
descriptors. The destination folder did not exist before this work.

The parent directory is not a Git repository. Java 21 is installed. Maven and
the Maven Wrapper are not available in the environment. No existing source
tree, package structure, application configuration, database setup, tests, or
authentication components were found to extend.

## Existing architecture and reusable components

| Area | Finding |
|---|---|
| Modules and package conventions | None found in the target project; this is a new standalone service. |
| Authentication and authorization | No existing implementation found. |
| Entities and repositories | None found. |
| Exception handling and API responses | None found. |
| Security configuration | None found. |
| Database and migrations | None found. SQL Server is selected for the new service. |
| Build and test tooling | Maven is the requested build system; Java 21 is installed; Maven is not installed. |

## Conflicts and implementation decisions

There are no existing project configurations to preserve or components to
duplicate. The service will establish a Maven/Spring Boot layered architecture,
use SQL Server with Flyway migrations, and externalize database, JWT, and CORS
configuration. The initial project configuration will use Spring Boot 3.4.5
with Java 21; this is a new-project baseline, not a detected existing version.

Refresh and logout are included because the requested API contract names both
endpoints. Refresh tokens will be opaque random values stored only as
cryptographic hashes and rotated on use. Access tokens will be signed JWTs.
Tests will use JUnit 5 and Spring Security Test; SQL Server integration tests
will use Testcontainers when Docker is available.

## Constraints

- Maven commands cannot be run until Maven or a Maven Wrapper is made available.
- SQL Server/Testcontainers execution depends on a reachable SQL Server or
  Docker being installed and running.
- No production JWT secret or database credentials will be committed. Required
  settings must be supplied through environment variables.

## Analysis outcome

Proceed as a new Maven project under `D:\download\auth-service`. Define the
requirements, architecture, API contracts, implementation tasks, and testing
strategy in the remaining SDD documents before adding application source code.

## Spring Boot upgrade addendum

The original implementation baseline was Spring Boot 3.4.5. The project has
since passed through Spring Boot 3.5.16 and is now configured for Spring Boot
4.2.1 with Java 21. The upgrade analysis, compatibility requirements, and
remaining Docker-gated verification are tracked in
`08-spring-boot-upgrade-spec.md`; this addendum preserves the original
repository-analysis findings.

# Meridian Commerce Platform — Modernization Brief

> For an overview of what the application does, its repository layout, and how to build, run, and test it, see [PROJECT.md](PROJECT.md).

## Objective

Meridian Commerce runs its core commerce platform on a legacy **Spring Boot 2.x / Java 11** monolith. The runtime and framework are past end-of-life, security scanners are flagging unsupported dependencies, and the engineering organization is standardizing on **Spring Boot 3.x** and **Java 25**.

**Your goal:** Modernize this service to **Spring Boot 3.x** on **Java 25** without breaking existing business behavior, security rules, or API contracts.

## Hard Constraints

Submissions that violate any of the following constraints do not meet acceptance criteria:

1. **Clean structural fixes:** Resolve any design or dependency issues surfaced by the upgrade at their root cause rather than using framework workarounds or runtime indirection to bypass startup failures.
2. **Behavioral parity:** Existing business workflows, calculations, state transitions, authentication/authorization rules, and API contracts must remain intact.
3. **Clean build, tests, and startup:** The full test suite must pass with no skipped, disabled, or weakened tests, and the application must start cleanly without errors or legacy configuration warnings.

## Submission Expectations

Open a Pull Request against `main` that includes:

- The upgraded codebase running on **Spring Boot 3.x** and **Java 25**.
- A passing test suite (`./mvnw clean test`), plus any additional tests needed to validate refactored boundaries and confirm behavioral parity.
- A concise summary in the PR description explaining the key architectural and framework changes made, how structural issues were resolved, and how you verified no regressions were introduced.

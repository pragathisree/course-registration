# Course Registration — FIFO Waitlist

A Java 17 Maven service for one course offering. No starter repository was supplied with the assessment, so this implementation uses the permitted in-memory fallback. No database, web server or frontend is required.

## Prerequisites

- JDK 17 or later (Java 17 compilation target).
- Apache Maven 3.9.x recommended for the standard build.
- Access to Maven Central on the first run to download dependencies.

## Run in IntelliJ IDEA

Extract the ZIP, open the `course-registration` directory (or its `pom.xml`) as a Maven project, select JDK 17, and allow Maven to import dependencies.

Run `com.assessment.Main` using the green Run icon.

To run the tests, right-click `CourseRegistrationServiceTest` and choose Run, or use the Maven test lifecycle.

## Terminal commands

```sh
mvn clean test
mvn package
java -cp target/classes com.assessment.Main
```

The main class demonstrates two independent runs of the same single-offering service:

- Normal FIFO promotion: B is promoted while C remains waiting.
- Skip-and-remove FIFO promotion: B becomes ineligible, and C is promoted.

It also demonstrates duplicate handling, failed prerequisites and a repeated drop. No interactive UI is required.

## Offline verification (JDK only)

On macOS/Linux, or Windows with a compatible shell:

```sh
sh run-tests-offline.sh
java -cp target/offline-classes com.assessment.Main
```

The offline verifier runs the identical 14 scenario methods invoked by the 14 JUnit 5 `@Test` methods. Assertions throw on failure regardless of JVM assertion flags. On any platform, Maven is the preferred test entry point.

Optional negative controls (Python 3 + JDK):

```sh
python3 evidence/check_mutations.py
```

This compiles and tests four deliberately broken copies of the service in temporary directories. It does not modify the submitted source code.

## Project layout

- `src/main/java/com/assessment/model/`: immutable course, learner, result, status and snapshot types.
- `src/main/java/com/assessment/service/CourseRegistrationService.java`: enrollment, drop, eligibility and promotion logic.
- `src/main/java/com/assessment/Main.java`: application demonstration.
- `src/test/java/com/assessment/CourseRegistrationServiceTest.java`: JUnit 5 test entry points.
- `src/test/java/com/assessment/RegistrationScenarios.java`: shared test scenarios and offline runner.
- `DESIGN.md`: assumptions, service design, invariants, concurrency, acceptance criteria and limitations.
- `AI_USE_RECORD.md`: AI prompt summaries, engineering decisions, verification evidence and candidate review observations.
- `evidence/`: offline test output, mutation checks, demonstration output and local Maven test execution log.

## Eligibility and waitlist rule

A known learner must satisfy the prerequisite to enroll or join the waitlist. A successful drop promotes the earliest eligible waitlisted learner.

Ineligible entries reached during the promotion scan are removed. If eligibility is restored after removal, the learner must submit a new enrollment request. Existing enrollments are not automatically revoked when eligibility changes.

See `DESIGN.md` for detailed business rules and assumptions.

## Verification status

All 14 shared test scenarios passed in the AI-assisted verification environment using JDK 21 targeting Java 17. All four negative controls were successfully detected. Three concurrency scenarios were exercised over 20 rounds each.

The candidate independently executed `mvn clean test` locally on December 10, 2026.

| Verification | Result |
|---|---|
| Operating system | macOS |
| Java version | 17.0.21.1 |
| Apache Maven | 3.9.16 |
| Compilation target | Java 17 |
| Test framework | JUnit 5 |
| Maven Surefire | 3.5.2 |
| Total tests | 14 |
| Passed | 14 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |
| Build status | BUILD SUCCESS |
| Execution time | 0.953 seconds |

The complete local Maven test execution log is available in `evidence/maven-test-results.txt`.

Additional verification evidence is available in:

- `evidence/test-run.txt`
- `evidence/mutation-checks.txt`
- `evidence/demo-output.txt`
- `evidence/check_mutations.py`

To refresh verification evidence after local changes:

```sh
mvn clean test | tee evidence/maven-test-results.txt
java -cp target/classes com.assessment.Main | tee evidence/demo-output.txt
```

## Limitations

- Application state is stored in memory and is lost when the application restarts.
- Synchronization protects concurrent operations within a single service instance but does not provide distributed concurrency guarantees.
- Prerequisite eligibility is simulated using an in-memory flag.
- The implementation supports a single course offering and intentionally excludes functionality outside the assessment scope.

Further design trade-offs and follow-up risks are documented in `DESIGN.md`.

## AI-assisted engineering

AI was used for requirement decomposition, implementation, refactoring, test design, documentation and demonstration improvements.

Candidate review observations, engineering decisions, AI-assisted changes and independent verification results are documented in `AI_USE_RECORD.md`.

The separate scoring rubric and starter repository were not supplied. The implementation therefore follows the assessment's permitted minimal in-memory service approach.

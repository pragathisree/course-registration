# AI-Assisted Engineering Record

**Project:** Course Registration and FIFO Waitlist  
**AI tool:** ChatGPT  
**Scope:** Single course offering, Java 17, Maven, JUnit 5, in-memory storage.

## 1. Purpose and approach

AI was used to decompose the assessment, generate and refactor the implementation, design tests, review business rules, and improve the demonstration. No starter project was supplied in the conversation, so the permitted in-memory fallback was selected. The prompts below are engineering-focused summaries of the actual interaction, not verbatim quotations or a fabricated sequence of separate prompts. Decisions describe the resulting implementation; personal candidate review is distinguished from AI-assisted verification.

## 2. Prompt and decision record

| Engineering activity | Prompt used (summarized) | AI response / recommendation | Decision and rationale | Verification / affected files |
|---|---|---|---|---|
| Requirements and decomposition | Complete the attached assessment, covering enrollment, dropping, eligibility and FIFO promotion within the stated scope. | Separate enrollment, drop/promotion, eligibility updates and state inspection; define invariants and test cases. | Accepted in implementation. Rejected unnecessary database, frontend and REST infrastructure because the assessment permits a minimal service. | `DESIGN.md`, `CourseRegistrationService.java`; functional tests. |
| Project structure and data model | Explain the starter data model requirement and implement the recommended Java project without a starter. | Refactor the standalone prototype into a Java 17 Maven project with model records, service layer and JUnit 5 tests. Use LinkedHashSet for unique, ordered waitlist entries and HashSet for eligibility lookup. | Edited the original standalone layout to Maven; accepted ordered sets to avoid duplicate membership state. | `pom.xml`, `model/`, `service/`; compilation, FIFO and duplicate tests. |
| Eligibility policy | Explain why learners are initialized before enrollment and why prerequisite eligibility is represented in the model. | Keep known learners separate from enrolled learners. Use a boolean prerequisite flag rather than a course-history subsystem. Recheck eligibility during promotion. | Accepted in implementation as a bounded assumption; no configurable policy engine. | `Learner.java`, `CourseRegistrationService.java`, `DESIGN.md`; prerequisite failure and eligibility-change tests. |
| Correctness and concurrency review | Check the implementation against all acceptance criteria, including invalid requests, repeated drops and concurrent requests. | Use synchronized service operations to make capacity checks, state changes and promotion atomic. Return explicit statuses and immutable snapshots. | Accepted in implementation. Single-instance locking is proportionate to an in-memory service; distributed locking is out of scope. | `CourseRegistrationService.java`, `CourseSnapshot.java`, `RegistrationScenarios.java`; invalid request, duplicate drop and three concurrency scenarios. |
| Test design and verification | Complete the assessment with focused automated tests and evidence of verification. | Cover normal and edge cases, concurrency and negative controls that deliberately break important rules. | Accepted test coverage. Edited execution approach when Maven was unavailable in the AI environment: shared scenarios were run directly with Java, followed by local Maven/JUnit execution by the candidate. | `CourseRegistrationServiceTest.java`, `RegistrationScenarios.java`, `evidence/`; 14 scenarios passed offline and 14 JUnit tests passed locally. Four deliberate defects detected by AI-assisted mutation checks. |
| Demonstration review | Explain why C was promoted instead of B after A dropped, and provide improvements to the demonstration. | B was made ineligible before the drop. Show normal FIFO and skip-ineligible FIFO separately and print the eligibility change. | Accepted the revised demonstration to clearly distinguish normal FIFO promotion from ineligible learner handling. The demonstration was updated without changing the existing service rules. | `Main.java`, `evidence/demo-output.txt`; original candidate console output showed C promoted; revised demo evidence is AI-generated. |

## 3. Verification evidence

### AI-assisted checks

- Java sources compiled targeting release 17; offline execution used JDK 21.
- All 14 shared test scenarios passed, including three concurrency scenarios exercised over 20 rounds each.
- Four temporary defective variants were detected: overbooking, promoting an ineligible learner, reversing FIFO order, and failing to remove a promoted waitlist entry. The submitted service was not intentionally mutated.
- Evidence: `evidence/test-run.txt`, `evidence/mutation-checks.txt`, `evidence/check_mutations.py`.
- These checks provide useful regression evidence, not a proof of correctness for every possible thread schedule.

### Candidate-executed Maven verification

The candidate ran `mvn clean test` locally on December 10, 2026 and shared the actual console output.

| Check | Observed result |
|---|---|
| Compilation target | Java 17 |
| Main / test source files | 7 / 2 |
| Test runner | Maven Surefire 3.5.2, JUnit Platform |
| Tests executed / passed | 14 / 14 |
| Failures / errors / skipped | 0 / 0 / 0 |
| Build result | BUILD SUCCESS |
| Total time | 0.953 seconds |

Evidence: `evidence/maven-test-results.txt`. Local Maven/JUnit verification was completed using Java 17.0.21.1 and Apache Maven 3.9.16. All 14 automated tests passed with zero failures, errors, or skipped tests. The complete Maven test execution log is included in the evidence directory.

## 4. Independent Candidate Review

I reviewed the AI-generated implementation against the assessment's acceptance criteria and scope boundaries to understand the business logic, design decisions and potential limitations.

### Review observations and decisions

- **Data model — Accepted:** I reviewed the distinction between known learners and enrolled learners. Initializing learner information does not automatically enroll learners in the course.
- **Prerequisite validation — Accepted:** I reviewed the boolean-based prerequisite approach and found it appropriate for the assessment's limited scope, without introducing a separate course-history system.
- **FIFO promotion — Reviewed and refined:** During application execution, I noticed that learner C was promoted instead of learner B when learner A dropped. I investigated this behavior and identified that learner B's prerequisite eligibility had been changed to false before promotion. This clarified that promotion follows FIFO ordering among eligible learners.
- **Application demonstration — Edited:** Updated `Main.java` to demonstrate normal FIFO promotion and ineligible learner handling separately. Added an explicit console message when learner eligibility changes to improve clarity.
- **Scope management — Accepted:** Retained the standalone Java Maven implementation with in-memory storage instead of introducing unnecessary frameworks, databases or frontend components.

- **Duplicate handling — Accepted:** I reviewed the membership checks that prevent duplicate enrollment and waitlist entries. Duplicate requests preserve the existing state and waitlist position.

- **Capacity management — Accepted:** I reviewed the capacity validation and drop-and-promote workflow to ensure that enrollment does not exceed the configured course capacity.

- **Concurrency handling — Accepted:** I reviewed the synchronized service methods that protect enrollment, dropping, eligibility updates and waitlist promotion. Single-instance synchronization is appropriate for the scoped in-memory implementation.

- **Waitlist policy — Accepted:** I reviewed the skip-and-remove policy for ineligible waitlisted learners. The implementation preserves FIFO ordering among eligible learners and requires removed learners to submit a new enrollment request.

- **Limitations — Acknowledged:** I understand that the in-memory implementation does not persist data across application restarts or provide distributed concurrency guarantees. These limitations are consistent with the assessment's defined scope.

### Independent verification

I executed the automated tests locally using Maven and JUnit 5.

Command executed:

`mvn clean test`

Results:

- Total tests: 14
- Passed: 14
- Failures: 0
- Errors: 0
- Skipped: 0
- Compilation target: Java 17
- Build status: SUCCESS

Verification evidence is available in `evidence/maven-test-results.txt`.

### Final review conclusion

AI was used as an engineering assistant for requirement analysis, implementation, test generation, documentation and refinement. I questioned and investigated the generated application's behavior and independently executed the automated tests rather than relying solely on AI-generated verification results.

The implementation remains within the assessment's defined scope of enrollment, dropping and FIFO waitlist promotion for a single course offering.

### Verification Environment

- Operating system: macOS
- Java version: 17.0.21.1
- Maven version: Apache Maven 3.9.16
- JUnit: JUnit 5
- Maven Surefire: 3.5.2
- Verification date: December 10, 2026
- Build status: SUCCESS

## 5. Responsible AI use and limitations

No credentials or secrets were needed for the engineering prompts. Personal identifiers are omitted from this record. AI suggestions were treated as implementation proposals and checked through executable tests. The service is intentionally in-memory and single-instance; it does not provide durable storage or distributed concurrency guarantees. The separate scoring rubric was not supplied, so no rubric score is claimed.

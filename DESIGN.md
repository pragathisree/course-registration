# Design specification — Course Waitlist

## 1. Scope and decomposition

The service represents a single course offering, managing the enrolled learner set, the ordered waitlist, and prerequisite eligibility. No starter project was supplied alongside the assessment PDF; therefore the permitted minimal service fallback is used. The work is decomposed into: (1) define request outcomes and assumptions; (2) model unique enrollment and FIFO ordering; (3) implement enroll/drop and eligibility changes; (4) make state transitions atomic; (5) verify normal, invalid and concurrent behavior.

Out of scope: frontend, course catalog, payments, identity integration, multi-term registration, persistent storage, deployment and a configurable policy engine.

## 2. Assumptions and business rules

- Capacity is a fixed positive integer for the offering. The constructor accepts a `Course` record and a collection of `Learner` records with initial prerequisite flags. Duplicate learner IDs are rejected.
- Learner IDs are exact, case-sensitive strings. Null, blank and unknown IDs are invalid. There is no implicit registration or ID normalization.
- Prerequisite satisfaction is represented as membership in an in-memory eligible set. `setPrerequisite` models an external eligibility update; no prerequisite catalog is built.
- A learner can occupy at most one seat or one waitlist entry at any point. A learner may re-enroll after dropping if currently eligible.
- Eligibility is checked for new enrollment requests and again at promotion time. Existing enrolled learners are grandfathered if eligibility later changes; no involuntary drop is performed.
- **Skip-and-remove policy:** a learner who becomes ineligible while waiting keeps their place until a promotion scan reaches them. If still ineligible then, the learner is removed permanently from the queue and the next entry is checked. If eligibility is restored before the scan, the learner retains their original position. If eligibility is restored after removal, the learner must request enrollment again and joins at the tail if full.
- Duplicate requests report the existing enrollment or waitlist state without changing position, even if eligibility has subsequently changed. These statuses do not constitute a new enrollment or promotion.
- `drop` is only for an enrolled learner. Dropping someone who is merely waitlisted returns `NOT_ENROLLED`; waitlist cancellation is not part of this feature.
- FIFO refers to the order of successfully committed waitlist insertions; simultaneous callers are ordered by lock acquisition, not network arrival time.

## 3. Service API and data model

| Operation | Input | Output / behavior |
|---|---|---|
| Constructor | `Course`, collection of `Learner` | Reject invalid configuration and duplicate IDs; derive private membership sets |
| `enroll(id)` | learner ID | `EnrollmentResult` with enrollment, waitlist, duplicate, invalid or ineligible status |
| `drop(id)` | learner ID | `EnrollmentResult` with drop status and optional promoted learner ID |
| `setPrerequisite(id, satisfied)` | known ID and boolean | Update prerequisite state atomically; throw `IllegalArgumentException` for unknown ID |
| `snapshot()` | none | Immutable course, enrolled IDs and waiting IDs in insertion order |

`EnrollmentResult` is a Java record with `EnrollmentStatus` and `Optional<String> promoted`. Only a successful drop may have a promoted ID. `CourseSnapshot` returns immutable copies rather than references to mutable state. No network API is required for the service fallback.

| Field | Structure | Rationale |
|---|---|---|
| course | immutable Course record | Offering ID and fixed seat limit |
| known | immutable Set | Recognize valid learners |
| eligible | HashSet | Efficient membership and eligibility updates |
| enrolled | LinkedHashSet | Unique memberships and deterministic snapshot order |
| waiting | LinkedHashSet | Unique memberships plus insertion-order FIFO traversal |

## 4. State transitions

**Enroll** (atomic): validate ID → check already enrolled → check already waiting → check prerequisite → if enrolled count below capacity add to enrolled; otherwise append to waitlist. Invalid and duplicate requests never modify state.

**Drop** (atomic): validate ID → remove only if enrolled → iterate waitlist from head → remove each examined entry → skip entries that are no longer eligible → enroll first eligible learner and return their ID. If no eligible entries remain, leave the seat vacant. Only one seat can be filled per successful drop.

Example with capacity 1:

```text
Before drop: enrolled [A], waitlist [B, C, E], B now ineligible
 drop(A) -> remove A -> remove B (ineligible) -> promote C -> stop
After drop:  enrolled [C], waitlist [E]
Result:      DROPPED, promoted C
```

**Eligibility update:** update the eligible set, without reordering the queue or evicting existing enrolled learners. The same lock protects eligibility updates and promotion decisions.

## 5. Invariants and correctness argument

At each completed public operation:

1. `0 <= enrolled.size() <= capacity`.
2. Enrolled and waiting are individually unique, disjoint and subsets of known learners.
3. Every new enrollment and promotion checks eligibility at its decision point.
4. If the waitlist is nonempty, the offering is full.
5. Unexamined waitlist entries retain their relative insertion order; duplicate requests do not move an entry.

Initially both collections are empty, so all invariants hold. Enroll adds exactly one entry only after membership and capacity checks. A successful drop frees exactly one seat; removal of ineligible entries cannot increase enrollment; the first eligible entry is removed from waiting before insertion in enrolled. At most one entry is promoted. If a vacancy remains, the queue has been exhausted. Eligibility changes do not affect collection membership. Invalid and duplicate requests preserve the prior state. These transitions maintain the invariants for every serialized sequence of operations.

## 6. Concurrency and persistence

All mutable reads/writes, including snapshot and eligibility changes, are synchronized on the single service instance. This makes check-and-add, drop-and-promote and eligibility changes indivisible with respect to other public operations. There is no unlocked seat-availability window in which a new learner could bypass the queue. It also prevents two simultaneous drops of the same learner from promoting two learners. A monitor is sufficient for this small single-process feature; there is no distributed locking or database transaction to preserve.

Average enrollment and eligibility updates are O(1) with hash collections; drop is O(k), where k is the number of queue entries examined (worst case the whole queue). Snapshot is O(e + w), for enrolled and waiting counts. Memory is O(n), where n is known learners. Long runs of ineligible waitlist entries may increase lock hold time.

## 7. Acceptance criteria and evidence

All 14 scenarios passed using the offline Java verifier. The JUnit 5 entry points exercise the same scenarios. Local Maven/JUnit verification using Java 17 and Apache Maven 3.9.16 was successful: 14 tests passed, with zero failures, errors or skipped tests. See `evidence/maven-test-results.txt` and `evidence/test-run.txt` for execution evidence. The assistant-side offline verification used JDK 21 targeting Java 17.

| Criterion | Verification |
|---|---|
| 1. Available capacity + prerequisites | available capacity; prerequisite failure with and without capacity |
| 2. Full course and duplicates | full capacity and duplicates; concurrent enrollments and duplicates |
| 3. Drop and FIFO promotion | FIFO promotion and queue order; concurrent drop and new enrollment |
| 4. Ineligible learners | skip ineligible head and rejoin at tail; all waiting ineligible; prerequisite restored before promotion |
| 5. Invalid and repeated drops | invalid and repeated drops leave state unchanged; drop without waitlist and re-enrollment; concurrent duplicate drops |
| 6. Focused automated tests | 14 named tests, including three race tests of 20 rounds each; immutable snapshot/configuration checks |
| 7. AI-assisted engineering | `AI_USE_RECORD.md`, test output and negative-control evidence; candidate review observations and decisions are documented in `AI_USE_RECORD.md` |

## 8. Limitations and follow-up risks

- State is in-memory and is lost on process restart; no shared state across multiple instances. A future persistent implementation would need atomic transactions, unique constraints and a durable queue sequence, but this is deliberately outside scope.
- Eligibility is simulated rather than obtained from a trusted academic system. No automatic eviction or proactive queue cleanup; the documented skip-and-remove policy is applied when a seat opens.
- Repeated drop is harmless while the learner remains unenrolled. A stale drop after re-enrollment is indistinguishable from a new drop because there are no request IDs or enrollment version tokens.
- The lock serializes access, provides no fairness guarantee for simultaneous callers and can be held during a long promotion scan. Race tests sample interleavings; they are not exhaustive proofs.
- No network, identity or cancellation API. The runnable sample and JUnit/offline tests exercise the Java service directly.
- The official scoring rubric and starter repository were not supplied; the permitted minimal-service fallback was used. No assessment score is claimed.

## 9. Application demonstration

`Main.java` uses two fresh instances of the same single-offering service to demonstrate the following behaviors:

| Scenario | Promoted learner | Final enrolled | Final waitlist |
|---|---|---|---|
| Normal FIFO | B | [B] | [C] |
| Skip ineligible head | C | [C] | [] |

The second scenario explicitly prints the eligibility change for learner B before dropping learner A. These demonstrations exercise the same service implementation and do not introduce separate architectures or policy engines.

The candidate's review observations, AI-assisted decisions and local verification are documented in `AI_USE_RECORD.md`. Execution evidence is available in the `evidence/` directory.


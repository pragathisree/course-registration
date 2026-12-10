package com.assessment;

import com.assessment.model.Course;
import com.assessment.model.EnrollmentResult;
import com.assessment.model.EnrollmentStatus;
import com.assessment.model.Learner;
import com.assessment.service.CourseRegistrationService;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static java.util.concurrent.TimeUnit.SECONDS;

/**
 * Dependency-free test runner: failures throw AssertionError and produce a nonzero exit.
 */
public final class RegistrationScenarios {
    private static int passed;

    public static void main(String[] args) {
        run("available capacity", RegistrationScenarios::availableCapacity);
        run("full capacity and duplicates", RegistrationScenarios::duplicates);
        run("FIFO promotion and queue order", RegistrationScenarios::fifo);
        run("prerequisite failure with and without capacity", RegistrationScenarios::prerequisite);
        run("skip ineligible head and rejoin at tail", RegistrationScenarios::skipHead);
        run("all waiting ineligible", RegistrationScenarios::allIneligible);
        run("invalid and repeated drops leave state unchanged", RegistrationScenarios::invalidDrops);
        run("drop without waitlist and re-enrollment", RegistrationScenarios::dropEmptyQueue);
        run("prerequisite restored before promotion", RegistrationScenarios::restored);
        run("existing enrollment grandfathered", RegistrationScenarios::grandfathered);
        run("constructor and immutable snapshots", RegistrationScenarios::configuration);
        run("concurrent enrollments and duplicates (20 rounds)", RegistrationScenarios::concurrentEnroll);
        run("concurrent duplicate drops (20 rounds)", RegistrationScenarios::concurrentDrop);
        run("concurrent drop and new enrollment (20 rounds)", RegistrationScenarios::dropVersusEnroll);
        System.out.println("Passed " + passed + " tests");
    }

    private static CourseRegistrationService course(int capacity) {
        return new CourseRegistrationService(new Course("CS101", capacity), List.of(
                new Learner("A", true), new Learner("B", true), new Learner("C", true),
                new Learner("D", false), new Learner("E", true)));
    }

    static void availableCapacity() {
        var c = course(2);
        status("ENROLLED", c.enroll("A"));
        status("ENROLLED", c.enroll("B"));
        state(c, List.of("A", "B"), List.of());
    }

    static void duplicates() {
        var c = course(1);
        status("ENROLLED", c.enroll("A"));
        status("ALREADY_ENROLLED", c.enroll("A"));
        status("WAITLISTED", c.enroll("B"));
        status("WAITLISTED", c.enroll("C"));
        status("ALREADY_WAITLISTED", c.enroll("B"));
        state(c, List.of("A"), List.of("B", "C"));
    }

    static void fifo() {
        var c = course(2);
        for (String id : List.of("A", "B", "C", "E")) c.enroll(id);
        promotion(c.drop("B"), "C");
        state(c, List.of("A", "C"), List.of("E"));
        promotion(c.drop("A"), "E");
        state(c, List.of("C", "E"), List.of());
    }

    static void prerequisite() {
        var c = course(1);
        status("INELIGIBLE", c.enroll("D"));
        state(c, List.of(), List.of());
        c.enroll("A");
        status("INELIGIBLE", c.enroll("D"));
        state(c, List.of("A"), List.of());
    }

    static void skipHead() {
        var c = course(1);
        for (String id : List.of("A", "B", "C", "E")) c.enroll(id);
        c.setPrerequisite("B", false);
        status("ALREADY_WAITLISTED", c.enroll("B"));
        promotion(c.drop("A"), "C");
        state(c, List.of("C"), List.of("E"));
        status("INELIGIBLE", c.enroll("B"));
        c.setPrerequisite("B", true);
        status("WAITLISTED", c.enroll("B"));
        state(c, List.of("C"), List.of("E", "B"));
        promotion(c.drop("C"), "E");
    }

    static void allIneligible() {
        var c = course(1);
        for (String id : List.of("A", "B", "C")) c.enroll(id);
        c.setPrerequisite("B", false);
        c.setPrerequisite("C", false);
        promotion(c.drop("A"), null);
        state(c, List.of(), List.of());
        status("ENROLLED", c.enroll("E"));
    }

    static void invalidDrops() {
        var c = course(1);
        c.enroll("A");
        c.enroll("B");
        var before = c.snapshot();
        for (String invalid : new String[]{null, "", " ", "X"}) {
            status("INVALID_LEARNER", c.drop(invalid));
            status("INVALID_LEARNER", c.enroll(invalid));
        }
        status("NOT_ENROLLED", c.drop("B"));
        status("NOT_ENROLLED", c.drop("C"));
        eq(before, c.snapshot());
        promotion(c.drop("A"), "B");
        before = c.snapshot();
        status("NOT_ENROLLED", c.drop("A"));
        eq(before, c.snapshot());
    }

    static void dropEmptyQueue() {
        var c = course(1);
        c.enroll("A");
        promotion(c.drop("A"), null);
        state(c, List.of(), List.of());
        status("ENROLLED", c.enroll("A"));
    }

    static void restored() {
        var c = course(1);
        c.enroll("A");
        c.enroll("B");
        c.enroll("C");
        c.setPrerequisite("B", false);
        c.setPrerequisite("B", true);
        promotion(c.drop("A"), "B");
        state(c, List.of("B"), List.of("C"));
    }

    static void grandfathered() {
        var c = course(1);
        c.enroll("A");
        c.setPrerequisite("A", false);
        state(c, List.of("A"), List.of());
        status("ALREADY_ENROLLED", c.enroll("A"));
        promotion(c.drop("A"), null);
        status("INELIGIBLE", c.enroll("A"));
    }

    static void configuration() {
        throwsType(IllegalArgumentException.class, () -> course(0));
        throwsType(IllegalArgumentException.class, () -> new CourseRegistrationService(new Course("CS101", 1), List.of(new Learner("A", true), new Learner("A", false))));
        throwsType(IllegalArgumentException.class, () -> new Learner(" ", false));
        throwsType(IllegalArgumentException.class, () -> new Course(" ", 1));
        var learners = new ArrayList<>(List.of(new Learner("A", true), new Learner("B", true)));
        var c = new CourseRegistrationService(new Course("CS101", 1), learners);
        learners.clear();
        c.enroll("A");
        c.enroll("B");
        var snapshot = c.snapshot();
        throwsType(UnsupportedOperationException.class, () -> snapshot.enrolled().clear());
        throwsType(UnsupportedOperationException.class, () -> snapshot.waiting().clear());
        throwsType(IllegalArgumentException.class, () -> c.setPrerequisite("X", true));
        promotion(c.drop("A"), "B");
        eq(List.of("A"), snapshot.enrolled());
        eq(List.of("B"), snapshot.waiting());
        state(c, List.of("B"), List.of());
    }

    static void concurrentEnroll() {
        for (int round = 0; round < 20; round++) {
            var c = course(1);
            List<Callable<EnrollmentResult>> jobs = new ArrayList<>();
            for (String id : List.of("A", "B", "C", "A", "B", "C")) jobs.add(() -> c.enroll(id));
            var counts = new HashMap<String, Integer>();
            for (var r : race(jobs)) counts.merge(r.status().name(), 1, Integer::sum);
            eq(1, counts.get("ENROLLED"));
            eq(2, counts.get("WAITLISTED"));
            eq(3, counts.getOrDefault("ALREADY_ENROLLED", 0) + counts.getOrDefault("ALREADY_WAITLISTED", 0));
            var s = c.snapshot();
            eq(1, s.enrolled().size());
            eq(2, s.waiting().size());
            var all = new HashSet<>(s.enrolled());
            all.addAll(s.waiting());
            eq(Set.of("A", "B", "C"), all);
            promotion(c.drop(s.enrolled().get(0)), s.waiting().get(0));
        }
    }

    static void concurrentDrop() {
        for (int round = 0; round < 20; round++) {
            var c = course(1);
            c.enroll("A");
            c.enroll("B");
            c.enroll("C");
            var results = race(List.of(() -> c.drop("A"), () -> c.drop("A")));
            eq(1L, results.stream().filter(r -> r.status() == EnrollmentStatus.DROPPED && r.promoted().equals(Optional.of("B"))).count());
            eq(1L, results.stream().filter(r -> r.status() == EnrollmentStatus.NOT_ENROLLED && r.promoted().isEmpty()).count());
            state(c, List.of("B"), List.of("C"));
        }
    }

    static void dropVersusEnroll() {
        for (int round = 0; round < 20; round++) {
            var c = course(1);
            c.enroll("A");
            c.enroll("B");
            var results = race(List.of(() -> c.drop("A"), () -> c.enroll("C")));
            promotion(results.get(0), "B");
            status("WAITLISTED", results.get(1));
            state(c, List.of("B"), List.of("C"));
        }
    }

    private static List<EnrollmentResult> race(List<Callable<EnrollmentResult>> jobs) {
        var pool = Executors.newFixedThreadPool(jobs.size());
        var ready = new CountDownLatch(jobs.size());
        var start = new CountDownLatch(1);
        try {
            List<Future<EnrollmentResult>> futures = new ArrayList<>();
            for (var job : jobs)
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    start.await();
                    return job.call();
                }));
            if (!ready.await(5, SECONDS)) throw new AssertionError("Workers did not become ready");
            start.countDown();
            List<EnrollmentResult> results = new ArrayList<>();
            for (var f : futures) results.add(f.get(5, SECONDS));
            return results;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError(e);
        } catch (Exception e) {
            throw new AssertionError(e);
        } finally {
            pool.shutdownNow();
        }
    }

    private static void state(CourseRegistrationService c, List<String> enrolled, List<String> waiting) {
        var s = c.snapshot();
        eq(enrolled, s.enrolled());
        eq(waiting, s.waiting());
        if (s.enrolled().size() > s.capacity()) throw new AssertionError("Capacity exceeded");
        var unique = new HashSet<>(s.enrolled());
        unique.addAll(s.waiting());
        eq(s.enrolled().size() + s.waiting().size(), unique.size());
        if (!s.waiting().isEmpty()) eq(s.capacity(), s.enrolled().size());
    }

    private static void promotion(EnrollmentResult result, String learner) {
        status("DROPPED", result);
        eq(Optional.ofNullable(learner), result.promoted());
    }

    private static void throwsType(Class<? extends Throwable> type, Runnable job) {
        try {
            job.run();
        } catch (Throwable e) {
            if (type.isInstance(e)) return;
            throw new AssertionError("Unexpected exception", e);
        }
        throw new AssertionError("Expected " + type.getSimpleName());
    }

    private static void status(String expected, EnrollmentResult actual) {
        eq(expected, actual.status().name());
    }

    private static void eq(Object expected, Object actual) {
        if (!Objects.equals(expected, actual)) throw new AssertionError("Expected " + expected + ", got " + actual);
    }

    private static void run(String name, Runnable test) {
        try {
            test.run();
        } catch (AssertionError e) {
            throw new AssertionError("FAIL " + name, e);
        }
        passed++;
        System.out.println("PASS " + name);
    }
}

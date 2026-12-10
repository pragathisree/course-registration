package com.assessment.service;

import com.assessment.model.Course;
import com.assessment.model.CourseSnapshot;
import com.assessment.model.EnrollmentResult;
import com.assessment.model.EnrollmentStatus;
import com.assessment.model.Learner;

import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Manages one course offering. Every mutable state access uses this instance's monitor.
 */
public final class CourseRegistrationService {
    private final Course course;
    private final Set<String> known;
    private final Set<String> eligible;
    private final Set<String> enrolled = new LinkedHashSet<>();
    private final Set<String> waiting = new LinkedHashSet<>();

    public CourseRegistrationService(Course course, Collection<Learner> learners) {
        this.course = Objects.requireNonNull(course, "course");
        Objects.requireNonNull(learners, "learners");
        Set<String> ids = new HashSet<>();
        this.eligible = new HashSet<>();
        for (Learner learner : learners) {
            Objects.requireNonNull(learner, "learner");
            if (!ids.add(learner.id())) throw new IllegalArgumentException("Duplicate learner ID: " + learner.id());
            if (learner.prerequisiteSatisfied()) eligible.add(learner.id());
        }
        this.known = Set.copyOf(ids);
    }

    public synchronized EnrollmentResult enroll(String id) {
        if (!valid(id)) return result(EnrollmentStatus.INVALID_LEARNER);
        if (enrolled.contains(id)) return result(EnrollmentStatus.ALREADY_ENROLLED);
        if (waiting.contains(id)) return result(EnrollmentStatus.ALREADY_WAITLISTED);
        if (!eligible.contains(id)) return result(EnrollmentStatus.INELIGIBLE);

        if (enrolled.size() < course.capacity()) {
            enrolled.add(id);
            return result(EnrollmentStatus.ENROLLED);
        }
        waiting.add(id);
        return result(EnrollmentStatus.WAITLISTED);
    }

    public synchronized EnrollmentResult drop(String id) {
        if (!valid(id)) return result(EnrollmentStatus.INVALID_LEARNER);
        if (!enrolled.remove(id)) return result(EnrollmentStatus.NOT_ENROLLED);

        // One seat opened: discard ineligible entries until the first eligible learner.
        Iterator<String> iterator = waiting.iterator();
        while (iterator.hasNext()) {
            String next = iterator.next();
            iterator.remove();
            if (eligible.contains(next)) {
                enrolled.add(next);
                return new EnrollmentResult(EnrollmentStatus.DROPPED, Optional.of(next));
            }
        }
        return result(EnrollmentStatus.DROPPED);
    }

    /**
     * Simulates an external prerequisite update. Existing enrollments are grandfathered.
     */
    public synchronized void setPrerequisite(String id, boolean satisfied) {
        if (!valid(id)) throw new IllegalArgumentException("Unknown learner");
        if (satisfied) eligible.add(id);
        else eligible.remove(id);
    }

    public synchronized CourseSnapshot snapshot() {
        return new CourseSnapshot(course, new java.util.ArrayList<>(enrolled), new java.util.ArrayList<>(waiting));
    }

    private boolean valid(String id) {
        return id != null && known.contains(id);
    }

    private static EnrollmentResult result(EnrollmentStatus status) {
        return new EnrollmentResult(status, Optional.empty());
    }
}

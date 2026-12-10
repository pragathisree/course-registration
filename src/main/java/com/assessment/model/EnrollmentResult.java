package com.assessment.model;

import java.util.Objects;
import java.util.Optional;

/**
 * The operation outcome and, for a successful drop, the optional promoted learner.
 */
public record EnrollmentResult(EnrollmentStatus status, Optional<String> promoted) {
    public EnrollmentResult {
        Objects.requireNonNull(status);
        Objects.requireNonNull(promoted);
        if (status != EnrollmentStatus.DROPPED && promoted.isPresent()) {
            throw new IllegalArgumentException("Only a drop can promote a learner");
        }
    }
}

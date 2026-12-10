package com.assessment.model;

/**
 * Initial prerequisite state of a known learner.
 */
public record Learner(String id, boolean prerequisiteSatisfied) {
    public Learner {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("Learner ID is required");
    }
}

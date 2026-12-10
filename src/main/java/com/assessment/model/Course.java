package com.assessment.model;

/**
 * Configuration for one course offering.
 */
public record Course(String id, int capacity) {
    public Course {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("Course ID is required");
        if (capacity <= 0) throw new IllegalArgumentException("Capacity must be positive");
    }
}

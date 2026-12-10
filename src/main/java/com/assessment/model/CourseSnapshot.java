package com.assessment.model;

import java.util.List;
import java.util.Objects;

/**
 * A read-only view of the offering and its current membership.
 */
public record CourseSnapshot(Course course, List<String> enrolled, List<String> waiting) {
    public CourseSnapshot {
        Objects.requireNonNull(course);
        enrolled = List.copyOf(enrolled);
        waiting = List.copyOf(waiting);
    }

    public int capacity() {
        return course.capacity();
    }
}

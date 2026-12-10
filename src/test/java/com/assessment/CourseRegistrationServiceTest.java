package com.assessment;

import org.junit.jupiter.api.Test;

/**
 * JUnit entry points for the same scenarios executed by the offline verifier.
 */
class CourseRegistrationServiceTest {
    @Test
    void availableCapacity() {
        RegistrationScenarios.availableCapacity();
    }

    @Test
    void duplicates() {
        RegistrationScenarios.duplicates();
    }

    @Test
    void fifo() {
        RegistrationScenarios.fifo();
    }

    @Test
    void prerequisite() {
        RegistrationScenarios.prerequisite();
    }

    @Test
    void skipHead() {
        RegistrationScenarios.skipHead();
    }

    @Test
    void allIneligible() {
        RegistrationScenarios.allIneligible();
    }

    @Test
    void invalidDrops() {
        RegistrationScenarios.invalidDrops();
    }

    @Test
    void dropEmptyQueue() {
        RegistrationScenarios.dropEmptyQueue();
    }

    @Test
    void restored() {
        RegistrationScenarios.restored();
    }

    @Test
    void grandfathered() {
        RegistrationScenarios.grandfathered();
    }

    @Test
    void configuration() {
        RegistrationScenarios.configuration();
    }

    @Test
    void concurrentEnroll() {
        RegistrationScenarios.concurrentEnroll();
    }

    @Test
    void concurrentDrop() {
        RegistrationScenarios.concurrentDrop();
    }

    @Test
    void dropVersusEnroll() {
        RegistrationScenarios.dropVersusEnroll();
    }

}

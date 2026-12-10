
package com.assessment;

import com.assessment.model.Course;
import com.assessment.model.Learner;
import com.assessment.service.CourseRegistrationService;

import java.util.List;

public class Main {

    public static void main(String[] args) {
        demonstrateNormalFIFO();
        demonstrateIneligibleFIFO();
    }

    private static CourseRegistrationService createService() {
        return new CourseRegistrationService(
                new Course("CS101", 1),
                List.of(
                        new Learner("A", true),
                        new Learner("B", true),
                        new Learner("C", true),
                        new Learner("D", false)
                )
        );
    }

    private static void demonstrateNormalFIFO() {

        System.out.println("\n=== Scenario 1: Normal FIFO ===");

        var service = createService();

        System.out.println("Enroll A: " + service.enroll("A"));
        System.out.println("Enroll B: " + service.enroll("B"));
        System.out.println("Enroll C: " + service.enroll("C"));

        System.out.println("Duplicate A: " + service.enroll("A"));
        System.out.println("Duplicate B: " + service.enroll("B"));
        System.out.println("Enroll D: " + service.enroll("D"));

        System.out.println("Before drop: " + service.snapshot());

        System.out.println("Drop A: " + service.drop("A"));
        System.out.println("Repeated drop A: " + service.drop("A"));

        System.out.println("Final state: " + service.snapshot());
    }

    private static void demonstrateIneligibleFIFO() {

        System.out.println("\n=== Scenario 2: Skip Ineligible Learner ===");

        var service = createService();

        System.out.println("Enroll A: " + service.enroll("A"));
        System.out.println("Enroll B: " + service.enroll("B"));
        System.out.println("Enroll C: " + service.enroll("C"));

        System.out.println("Learner B is now ineligible.");
        service.setPrerequisite("B", false);

        System.out.println("Before drop: " + service.snapshot());

        System.out.println("Drop A: " + service.drop("A"));

        System.out.println("Final state: " + service.snapshot());
    }
}

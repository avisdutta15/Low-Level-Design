package com.lld.courseregistrationsystem;

import com.lld.courseregistrationsystem.entities.*;
import com.lld.courseregistrationsystem.observer.ConsoleNotifier;
import com.lld.courseregistrationsystem.search.SearchCriteria;

import java.util.List;
import java.util.concurrent.CountDownLatch;

public class Main {
    public static void main(String[] args) throws InterruptedException {
        CourseRegistrationSystem system = new CourseRegistrationSystem();
        system.subscribe(new ConsoleNotifier());

        // -- Setup courses --
        System.out.println("=== Setup Courses ===\n");
        system.addCourse("CS101", "Intro to Computer Science", "Dr. Smith", 3);
        system.addCourse("CS201", "Data Structures", "Dr. Johnson", 2);
        system.addCourse("MATH101", "Calculus I", "Dr. Williams", 30);
        system.addCourse("MATH201", "Linear Algebra", "Dr. Williams", 25);

        // -- Register students --
        System.out.println("=== Register Students ===\n");
        system.registerStudent("S1", "Alice", "alice@uni.edu");
        system.registerStudent("S2", "Bob", "bob@uni.edu");
        system.registerStudent("S3", "Charlie", "charlie@uni.edu");
        system.registerStudent("S4", "Dave", "dave@uni.edu");

        // -- Normal registration --
        System.out.println("=== Normal Registration ===\n");
        system.register("S1", "CS101");
        system.register("S2", "CS101");
        system.register("S1", "MATH101");

        // -- View student courses --
        System.out.println("\n=== Alice's Courses ===\n");
        List<Course> aliceCourses = system.getStudentCourses("S1");
        for (Course c : aliceCourses) {
            System.out.println("    " + c);
        }

        // -- Duplicate registration (should fail) --
        System.out.println("\n=== Duplicate Registration ===\n");
        try {
            system.register("S1", "CS101");
        } catch (RuntimeException e) {
            System.out.println("    Expected: " + e.getMessage());
        }

        // -- Fill course to capacity --
        System.out.println("\n=== Fill CS101 to Capacity ===\n");
        system.register("S3", "CS101");  // 3rd seat -- now full

        // -- Registration when full (should fail) --
        System.out.println("\n=== Registration When Full ===\n");
        try {
            system.register("S4", "CS101");
        } catch (RuntimeException e) {
            System.out.println("    Expected: " + e.getMessage());
        }

        // -- Drop course --
        System.out.println("\n=== Drop Course ===\n");
        system.drop("S2", "CS101");  // frees a seat

        // -- Register after drop (seat available again) --
        System.out.println("\n=== Register After Drop ===\n");
        system.register("S4", "CS101");  // takes the freed seat

        // -- Search courses --
        System.out.println("\n=== Search: CS courses ===\n");
        List<Course> csCourses = system.searchCourses(new SearchCriteria().setCode("CS"));
        for (Course c : csCourses) {
            System.out.println("    " + c);
        }

        System.out.println("\n=== Search: Available only ===\n");
        List<Course> available = system.searchCourses(new SearchCriteria().setAvailableOnly(true));
        for (Course c : available) {
            System.out.println("    " + c);
        }

        System.out.println("\n=== Search: By instructor 'Williams' ===\n");
        List<Course> byInstructor = system.searchCourses(new SearchCriteria().setInstructor("Williams"));
        for (Course c : byInstructor) {
            System.out.println("    " + c);
        }

        // -- Concurrent registration race (CS201 has only 2 seats, 4 students race) --
        System.out.println("\n=== Concurrent Registration Race (CS201, 2 seats, 4 students) ===\n");
        CountDownLatch latch = new CountDownLatch(1);
        String[] studentIds = {"S1", "S2", "S3", "S4"};
        boolean[] results = new boolean[4];

        Thread[] threads = new Thread[4];
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            threads[i] = new Thread(() -> {
                try { latch.await(); } catch (InterruptedException e) { return; }
                try {
                    system.register(studentIds[idx], "CS201");
                    results[idx] = true;
                } catch (RuntimeException e) {
                    results[idx] = false;
                }
            });
            threads[i].start();
        }
        latch.countDown();  // release all 4 simultaneously
        for (Thread t : threads) t.join();

        int successCount = 0;
        for (int i = 0; i < 4; i++) {
            System.out.printf("    %s: %s%n", studentIds[i], results[i] ? "ENROLLED" : "REJECTED");
            if (results[i]) successCount++;
        }
        System.out.printf("    Total enrolled: %d (capacity: 2)%n", successCount);
        System.out.printf("    Course state: %s%n", system.getCourse("CS201"));

        // -- Registration history --
        System.out.println("\n=== Registration History ===\n");
        for (Registration reg : system.getRegistrationHistory()) {
            System.out.println("    " + reg);
        }
    }
}

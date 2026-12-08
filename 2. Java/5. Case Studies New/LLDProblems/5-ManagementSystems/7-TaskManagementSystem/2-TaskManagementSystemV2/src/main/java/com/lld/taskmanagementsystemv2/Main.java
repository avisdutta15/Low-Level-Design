package com.lld.taskmanagementsystemv2;

import com.lld.taskmanagementsystemv2.entities.*;
import com.lld.taskmanagementsystemv2.enums.TaskPriority;
import com.lld.taskmanagementsystemv2.enums.TaskStatus;

import java.time.LocalDate;
import java.util.concurrent.CountDownLatch;

public class Main {
    public static void main(String[] args) throws InterruptedException {
        TaskManagementSystem system = TaskManagementSystem.getInstance();

        User alice = system.createUser("Alice", "alice@mail.com");
        User bob = system.createUser("Bob", "bob@mail.com");

        // -- Create tasks --
        System.out.println("=== Create Tasks ===\n");
        Task task1 = system.createTask("Build login", "OAuth implementation",
                LocalDate.of(2025, 8, 1), TaskPriority.HIGH, alice);
        Task task2 = system.createTask("Write tests", "Cover auth",
                LocalDate.of(2025, 8, 5), TaskPriority.MEDIUM, alice);

        task1.assign(alice);
        task2.assign(bob);

        // -- Subtasks --
        System.out.println("\n=== Subtasks ===\n");
        Task sub1 = system.createTask("Google OAuth", "SSO",
                LocalDate.of(2025, 7, 30), TaskPriority.HIGH, alice);
        Task sub2 = system.createTask("GitHub OAuth", "SSO",
                LocalDate.of(2025, 7, 31), TaskPriority.MEDIUM, alice);
        task1.addSubtask(sub1);
        task1.addSubtask(sub2);

        // -- Scenario 1: Concurrent StartProgress on same task --
        // Only one thread should succeed (per-task lock)
        System.out.println("\n=== Scenario 1: Concurrent StartProgress (only one should succeed) ===\n");
        CountDownLatch latch1 = new CountDownLatch(1);
        boolean[] results = new boolean[2];

        Thread t1 = new Thread(() -> { await(latch1); results[0] = task2.startProgress(); });
        Thread t2 = new Thread(() -> { await(latch1); results[1] = task2.startProgress(); });
        t1.start(); t2.start();
        latch1.countDown(); // release both simultaneously
        t1.join(); t2.join();

        System.out.printf("    Thread 1: %s%n", results[0] ? "SUCCESS" : "FAILED");
        System.out.printf("    Thread 2: %s%n", results[1] ? "SUCCESS" : "FAILED");
        System.out.println("    (Exactly one should succeed -- per-task lock)");
        System.out.printf("    Status: %s%n", task2.getStatus());

        // -- Scenario 2: Complete with subtask guard --
        System.out.println("\n=== Scenario 2: Complete with subtask guard ===\n");
        task1.startProgress();
        task1.completeTask(); // FAIL: subtasks not done

        sub1.startProgress(); sub1.completeTask();
        sub2.startProgress(); sub2.completeTask();
        task1.completeTask(); // NOW succeeds

        // -- Scenario 3: Concurrent complete vs reopen --
        System.out.println("\n=== Scenario 3: Concurrent Complete vs Reopen ===\n");
        Task task3 = system.createTask("Quick task", "Test",
                LocalDate.of(2025, 8, 1), TaskPriority.LOW, bob);
        task3.startProgress();

        CountDownLatch latch2 = new CountDownLatch(1);
        boolean[] results2 = new boolean[2];

        Thread t3 = new Thread(() -> { await(latch2); results2[0] = task3.completeTask(); });
        Thread t4 = new Thread(() -> { await(latch2); results2[1] = task3.reopenTask(); });
        t3.start(); t4.start();
        latch2.countDown();
        t3.join(); t4.join();

        System.out.printf("    Complete: %s%n", results2[0] ? "SUCCESS" : "FAILED");
        System.out.printf("    Reopen:   %s%n", results2[1] ? "SUCCESS" : "FAILED");
        System.out.printf("    Final: %s (per-task lock ensures one wins)%n", task3.getStatus());

        // -- Scenario 4: Normal lifecycle --
        System.out.println("\n=== Scenario 4: Full lifecycle ===\n");
        task2.completeTask();
        task1.addComment(new Comment(bob, "Looks good!"));
        task1.updatePriority(TaskPriority.CRITICAL);
        task1.addTag(new Tag("auth"));

        // -- Activity Log --
        System.out.println("\n=== Activity Log: task1 ===\n");
        for (ActivityLog log : task1.getActivityLogs()) {
            System.out.println("    " + log);
        }
    }

    private static void await(CountDownLatch latch) {
        try { latch.await(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }
}

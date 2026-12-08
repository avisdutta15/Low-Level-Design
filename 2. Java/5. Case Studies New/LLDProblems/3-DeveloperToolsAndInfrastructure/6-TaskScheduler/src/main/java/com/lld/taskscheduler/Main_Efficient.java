package com.lld.taskscheduler;

import com.lld.taskscheduler.entities.*;
import com.lld.taskscheduler.observer.ConsoleObserver;

import java.util.List;

public class Main_Efficient {
    public static void main(String[] args) throws InterruptedException {
        Scheduler_Efficient scheduler = new Scheduler_Efficient(4);
        scheduler.registerObserver(new ConsoleObserver());

        System.out.println("=== Efficient Task Scheduler ===\n");

        // --- Scenario 1: Diamond DAG   A -> B, A -> C, B+C -> D
        System.out.println("--- Scenario 1: Diamond DAG ---");
        scheduler.schedule("A", "Task-A", () -> {
            sleep(200);
            System.out.println("  -> A done");
        });

        scheduler.schedule("B", "Task-B", () -> {
            sleep(300);
            System.out.println("  -> B done");
        }, List.of("A"));

        scheduler.schedule("C", "Task-C", () -> {
            sleep(100);
            System.out.println("  -> C done");
        }, List.of("A"));

        scheduler.schedule("D", "Task-D", () -> {
            System.out.println("  -> D done (after B and C)");
        }, List.of("B", "C"));

        // --- Scenario 2: Failure propagation
        System.out.println("\n--- Scenario 2: Failure Propagation ---");
        scheduler.schedule("fail", "Failing-Task", () -> {
            throw new RuntimeException("Boom!");
        }, System.currentTimeMillis() + 1000);

        scheduler.schedule("dep1", "Dep-1", () -> {
            System.out.println("  -> dep1 (should NOT run)");
        }, List.of("fail"));

        scheduler.schedule("dep2", "Dep-2", () -> {
            System.out.println("  -> dep2 (should NOT run)");
        }, List.of("dep1"));

        // --- Scenario 3: Recurring task (heartbeat every 2 seconds)
        System.out.println("\n--- Scenario 3: Recurring Task ---");
        scheduler.scheduleRecurring("hb", "Heartbeat", () -> {
            System.out.println("  -> heartbeat ping");
        }, 2000);

        // --- Scenario 4: Cancellation
        System.out.println("\n--- Scenario 4: Cancellation ---");
        scheduler.schedule("cancel-me", "Cancelled-Task", () -> {
            System.out.println("  -> should NOT run");
        }, System.currentTimeMillis() + 5000);

        Thread cancelThread = new Thread(() -> {
            sleep(500);
            boolean cancelled = scheduler.cancelTask("cancel-me");
            System.out.println("  cancel-me cancelled: " + cancelled);
        });
        cancelThread.start();

        // --- Scenario 5: Future-scheduled task
        System.out.println("\n--- Scenario 5: Future Scheduled ---");
        scheduler.schedule("future", "Future-Task", () -> {
            System.out.println("  -> Future task executed (was scheduled 3s ahead)");
        }, System.currentTimeMillis() + 3000);

        // --- Scenario 6: Cycle detection (new!)
        System.out.println("\n--- Scenario 6: Cycle Detection ---");
        scheduler.schedule("X", "Task-X", () -> {}, List.of("D")); // X depends on D (fine)
        try {
            // Y depends on X, Z depends on Y, then try to make X depend on Z -- cycle!
            scheduler.schedule("Y", "Task-Y", () -> {}, List.of("X"));
            scheduler.schedule("Z", "Task-Z", () -> {}, List.of("Y"));
            scheduler.schedule("W", "Task-W", () -> {}, List.of("Z", "X")); // fine, diamond
            // This would be a cycle: registering a task "X2" that depends on Z, then Z depends on Y depends on X
            // Let's try a direct cycle:
            scheduler.schedule("cycleA", "Cycle-A", () -> {}, List.of("cycleB"));
            scheduler.schedule("cycleB", "Cycle-B", () -> {}, List.of("cycleA"));
        } catch (IllegalArgumentException e) {
            System.out.println("  Caught: " + e.getMessage());
        }

        // Let everything run for 8 seconds
        Thread.sleep(8000);

        System.out.println("\n=== Initiating shutdown... ===");
        scheduler.shutdown();
        System.out.println("=== Shutdown complete ===");
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}

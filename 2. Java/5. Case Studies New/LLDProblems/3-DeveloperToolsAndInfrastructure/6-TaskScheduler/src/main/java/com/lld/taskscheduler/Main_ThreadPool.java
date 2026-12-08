package com.lld.taskscheduler;

import com.lld.taskscheduler.entities.*;
import com.lld.taskscheduler.observer.ConsoleObserver;

import java.util.List;
import java.util.concurrent.Future;

public class Main_ThreadPool {
    public static void main(String[] args) throws Exception {
        Scheduler_ThreadPool scheduler = new Scheduler_ThreadPool(4);
        scheduler.registerObserver(new ConsoleObserver());

        System.out.println("=== Task Scheduler (ThreadPool version) ===\n");

        // --- Scenario 1: Diamond DAG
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

        // --- Scenario 3: Recurring task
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

        // --- Scenario 6: Future API -- wait for a task to complete
        System.out.println("\n--- Scenario 6: Future.get() ---");
        scheduler.schedule("waitForMe", "WaitableTask", () -> {
            sleep(500);
            System.out.println("  -> WaitableTask done");
        });

        // Block until the task completes using Future
        Future<Void> future = null;
        // Spin briefly until future is registered (task may not be submitted yet)
        for (int i = 0; i < 50; i++) {
            future = scheduler.getFuture("waitForMe");
            if (future != null) break;
            Thread.sleep(10);
        }
        if (future != null) {
            future.get(); // blocks until WaitableTask completes
            System.out.println("  Future.get() returned -- task is confirmed done");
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

package com.lld.taskmanagementsystemv1;

import com.lld.taskmanagementsystemv1.entities.*;
import com.lld.taskmanagementsystemv1.enums.TaskPriority;
import com.lld.taskmanagementsystemv1.enums.TaskStatus;
import com.lld.taskmanagementsystemv1.strategy.SortByPriority;

import java.time.LocalDate;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        TaskManagementSystem system = TaskManagementSystem.getInstance();

        // -- Create users --
        User alice = system.createUser("Alice", "alice@mail.com");
        User bob = system.createUser("Bob", "bob@mail.com");

        // -- Create task list --
        TaskList sprintList = system.createTaskList("Sprint 1");

        // -- Create tasks --
        System.out.println("=== Create Tasks ===\n");
        Task task1 = system.createTask("Build login page", "Implement OAuth",
                LocalDate.of(2025, 8, 1), TaskPriority.HIGH, alice);
        Task task2 = system.createTask("Write unit tests", "Cover auth module",
                LocalDate.of(2025, 8, 5), TaskPriority.MEDIUM, alice);
        Task task3 = system.createTask("Fix navbar bug", "Hamburger menu broken",
                LocalDate.of(2025, 7, 28), TaskPriority.CRITICAL, bob);

        sprintList.addTask(task1);
        sprintList.addTask(task2);
        sprintList.addTask(task3);

        // -- Assign + Tags --
        System.out.println("\n=== Assign + Tags ===\n");
        task1.assign(alice);
        task2.assign(bob);
        task3.assign(bob);
        task1.addTag(new Tag("frontend"));
        task1.addTag(new Tag("auth"));
        task3.addTag(new Tag("bug"));

        // -- Subtasks (Composite) --
        System.out.println("\n=== Subtasks ===\n");
        Task sub1 = system.createTask("Google OAuth", "Integrate Google SSO",
                LocalDate.of(2025, 7, 30), TaskPriority.HIGH, alice);
        Task sub2 = system.createTask("GitHub OAuth", "Integrate GitHub SSO",
                LocalDate.of(2025, 7, 31), TaskPriority.MEDIUM, alice);
        task1.addSubtask(sub1);
        task1.addSubtask(sub2);

        // -- State Transitions --
        System.out.println("\n=== State Transitions ===\n");
        task3.startProgress();         // TODO -> IN_PROGRESS
        task3.completeTask();          // IN_PROGRESS -> DONE

        task1.startProgress();         // TODO -> IN_PROGRESS
        task1.completeTask();          // FAIL: subtasks not done

        sub1.startProgress();
        sub1.completeTask();
        sub2.startProgress();
        sub2.completeTask();
        task1.completeTask();          // NOW succeeds -- all subtasks done

        // -- Invalid Transition --
        System.out.println("\n=== Invalid Transitions ===\n");
        task2.completeTask();          // FAIL: TODO -> DONE not allowed

        // -- Reopen --
        System.out.println("\n=== Reopen ===\n");
        task3.reopenTask();            // DONE -> TODO

        // -- Comments --
        System.out.println("\n=== Comments ===\n");
        task1.addComment(new Comment(bob, "Looks good, merging!"));
        task2.addComment(new Comment(alice, "Let's prioritize this"));

        // -- Priority Update --
        System.out.println("\n=== Priority Update ===\n");
        task2.updatePriority(TaskPriority.HIGH);

        // -- Display Task List --
        System.out.println("\n=== Sprint 1 ===\n");
        sprintList.display();

        // -- Filter by Status --
        System.out.println("\n=== Filter: DONE tasks ===\n");
        List<Task> doneTasks = system.listTasksByStatus(TaskStatus.DONE);
        for (Task t : doneTasks) {
            System.out.println("    " + t);
        }

        // -- Search with Sort --
        System.out.println("\n=== Search 'OAuth' sorted by priority ===\n");
        List<Task> results = system.searchTasks("OAuth", new SortByPriority());
        for (Task t : results) {
            System.out.println("    " + t);
        }

        // -- Activity Log --
        System.out.println("\n=== Activity Log: task1 ===\n");
        for (ActivityLog log : task1.getActivityLogs()) {
            System.out.println("    " + log);
        }
    }
}

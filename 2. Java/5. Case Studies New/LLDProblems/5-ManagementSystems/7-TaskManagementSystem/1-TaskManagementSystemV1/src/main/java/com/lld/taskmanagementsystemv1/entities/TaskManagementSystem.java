package com.lld.taskmanagementsystemv1.entities;

import com.lld.taskmanagementsystemv1.enums.TaskPriority;
import com.lld.taskmanagementsystemv1.enums.TaskStatus;
import com.lld.taskmanagementsystemv1.observer.ActivityLogger;
import com.lld.taskmanagementsystemv1.observer.TaskObserver;
import com.lld.taskmanagementsystemv1.strategy.TaskSortStrategy;

import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

// Singleton facade -- single coordination point for creating/managing tasks and users.
public class TaskManagementSystem {
    private static TaskManagementSystem instance;

    private final Map<String, User> users = new ConcurrentHashMap<>();
    private final Map<String, Task> tasks = new ConcurrentHashMap<>();
    private final Map<String, TaskList> taskLists = new ConcurrentHashMap<>();
    private final TaskObserver logger = new ActivityLogger();

    private TaskManagementSystem() {}

    public static TaskManagementSystem getInstance() {
        if (instance == null) {
            instance = new TaskManagementSystem();
        }
        return instance;
    }

    // -- Users --

    public User createUser(String name, String email) {
        User user = new User(UUID.randomUUID().toString().substring(0, 8), name, email);
        users.put(user.getId(), user);
        return user;
    }

    // -- Task Lists --

    public TaskList createTaskList(String name) {
        TaskList list = new TaskList(name);
        taskLists.put(list.getId(), list);
        return list;
    }

    // -- Tasks --

    public Task createTask(String title, String description, LocalDate dueDate,
                           TaskPriority priority, User createdBy) {
        Task task = new Task(title, description, createdBy, dueDate, priority);
        task.addObserver(logger); // auto-attach logger
        tasks.put(task.getId(), task);
        System.out.printf("    [Created] %s%n", task);
        return task;
    }

    public void deleteTask(String taskId) {
        Task removed = tasks.remove(taskId);
        if (removed != null) {
            System.out.printf("    [Deleted] \"%s\"%n", removed.getTitle());
        }
    }

    // -- Filtering --

    public List<Task> listTasksByUser(String userId) {
        return tasks.values().stream()
                .filter(t -> t.getAssignee() != null && t.getAssignee().getId().equals(userId))
                .collect(Collectors.toList());
    }

    public List<Task> listTasksByStatus(TaskStatus status) {
        return tasks.values().stream()
                .filter(t -> t.getStatus() == status)
                .collect(Collectors.toList());
    }

    public List<Task> searchTasks(String keyword, TaskSortStrategy sortStrategy) {
        List<Task> results = tasks.values().stream()
                .filter(t -> t.getTitle().toLowerCase().contains(keyword.toLowerCase()) ||
                             t.getDescription().toLowerCase().contains(keyword.toLowerCase()) ||
                             t.getTags().stream().anyMatch(
                                     tag -> tag.getName().toLowerCase().contains(keyword.toLowerCase())))
                .collect(Collectors.toList());

        if (sortStrategy != null) {
            sortStrategy.sort(results);
        }
        return results;
    }
}

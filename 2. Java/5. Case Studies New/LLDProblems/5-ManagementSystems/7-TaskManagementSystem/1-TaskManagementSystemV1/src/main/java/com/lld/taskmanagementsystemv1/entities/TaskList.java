package com.lld.taskmanagementsystemv1.entities;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

// Named collection of tasks (e.g., "Sprint 1", "Backlog").
public class TaskList {
    private final String id;
    private final String name;
    private final List<Task> tasks = new ArrayList<>();

    public TaskList(String name) {
        this.id = UUID.randomUUID().toString().substring(0, 8);
        this.name = name;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public List<Task> getTasks() { return Collections.unmodifiableList(tasks); }

    public void addTask(Task task) { tasks.add(task); }

    public void display() {
        System.out.printf("    === %s (%d tasks) ===%n", name, tasks.size());
        for (Task task : tasks) {
            task.display("      ");
        }
    }
}

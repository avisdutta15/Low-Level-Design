package com.lld.taskmanagementsystemv2.entities;

import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

// Named collection of tasks -- thread-safe via CopyOnWriteArrayList.
public class TaskList {
    private final String id;
    private final String name;
    private final List<Task> tasks = new CopyOnWriteArrayList<>();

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

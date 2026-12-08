package com.lld.taskmanagementsystemv2.observer;

import com.lld.taskmanagementsystemv2.entities.Task;

// Concrete observer -- logs all task changes to console.
public class ActivityLogger implements TaskObserver {
    @Override
    public void update(Task task, String message) {
        System.out.printf("    [Log] Task \"%s\": %s%n", task.getTitle(), message);
    }
}

package com.lld.taskmanagementsystemv1.observer;

import com.lld.taskmanagementsystemv1.entities.Task;

// Concrete observer -- logs all task changes to console.
public class ActivityLogger implements TaskObserver {
    @Override
    public void update(Task task, String message) {
        System.out.printf("    [Log] Task \"%s\": %s%n", task.getTitle(), message);
    }
}

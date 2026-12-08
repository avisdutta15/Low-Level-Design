package com.lld.taskmanagementsystemv1.observer;

import com.lld.taskmanagementsystemv1.entities.Task;

// Observer interface -- notified on task changes (status, assignment, priority, etc.).
public interface TaskObserver {
    void update(Task task, String message);
}

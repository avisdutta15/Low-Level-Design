package com.lld.taskmanagementsystemv2.observer;

import com.lld.taskmanagementsystemv2.entities.Task;

// Observer interface -- notified on task changes (status, assignment, priority, etc.).
public interface TaskObserver {
    void update(Task task, String message);
}

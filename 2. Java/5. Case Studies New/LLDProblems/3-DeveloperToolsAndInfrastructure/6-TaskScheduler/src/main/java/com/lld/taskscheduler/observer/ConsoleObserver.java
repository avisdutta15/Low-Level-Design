package com.lld.taskscheduler.observer;

import com.lld.taskscheduler.entities.TaskEvent;

public class ConsoleObserver implements TaskObserver {
    private final Object consoleLock = new Object();

    @Override
    public void onEvent(TaskEvent event) {
        synchronized (consoleLock) {
            String thread = Thread.currentThread().getName();
            String msg = event.getException() != null
                    ? " -- " + event.getException().getMessage()
                    : "";
            System.out.printf("  [%-10s] [%-14s] %s%s%n",
                    event.getEventType(), thread, event.getTaskName(), msg);
        }
    }
}

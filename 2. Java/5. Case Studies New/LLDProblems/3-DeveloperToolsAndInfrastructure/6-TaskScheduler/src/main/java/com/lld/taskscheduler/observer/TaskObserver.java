package com.lld.taskscheduler.observer;

import com.lld.taskscheduler.entities.TaskEvent;

public interface TaskObserver {
    void onEvent(TaskEvent event);
}

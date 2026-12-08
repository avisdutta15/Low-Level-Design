package com.lld.taskmanagementsystemv1.state;

import com.lld.taskmanagementsystemv1.entities.Task;
import com.lld.taskmanagementsystemv1.enums.TaskStatus;

// DoneState: can reopen, cannot start progress or complete again.
public class DoneState implements TaskState {

    @Override
    public void startProgress(Task task) {
        // Must reopen first
        System.out.printf("    [Error] \"%s\" is done. Reopen first.%n", task.getTitle());
    }

    @Override
    public void completeTask(Task task) {
        // Already done
        System.out.printf("    [Error] \"%s\" is already done.%n", task.getTitle());
    }

    @Override
    public void reopenTask(Task task) {
        // DONE -> TODO
        task.setState(new TodoState());
        task.addLog("Status: DONE -> TODO (reopened)");
        task.notifyObservers("Reopened from DONE to TODO");
    }

    @Override
    public TaskStatus getStatus() { return TaskStatus.DONE; }
}

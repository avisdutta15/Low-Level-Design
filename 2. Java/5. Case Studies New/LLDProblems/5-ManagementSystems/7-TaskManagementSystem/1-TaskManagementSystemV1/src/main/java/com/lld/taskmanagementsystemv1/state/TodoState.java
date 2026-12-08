package com.lld.taskmanagementsystemv1.state;

import com.lld.taskmanagementsystemv1.entities.Task;
import com.lld.taskmanagementsystemv1.enums.TaskStatus;

// TodoState: can start progress, CANNOT complete directly (must go through InProgress).
public class TodoState implements TaskState {

    @Override
    public void startProgress(Task task) {
        // TODO -> IN_PROGRESS: valid transition
        task.setState(new InProgressState());
        task.addLog("Status: TODO -> IN_PROGRESS");
        task.notifyObservers("Status changed to IN_PROGRESS");
    }

    @Override
    public void completeTask(Task task) {
        // TODO -> DONE: not allowed, must go through IN_PROGRESS first
        System.out.printf("    [Error] Cannot complete \"%s\" directly from TODO. Start progress first.%n",
                task.getTitle());
    }

    @Override
    public void reopenTask(Task task) {
        // Already in TODO
        System.out.printf("    [Error] \"%s\" is already in TODO.%n", task.getTitle());
    }

    @Override
    public TaskStatus getStatus() { return TaskStatus.TODO; }
}

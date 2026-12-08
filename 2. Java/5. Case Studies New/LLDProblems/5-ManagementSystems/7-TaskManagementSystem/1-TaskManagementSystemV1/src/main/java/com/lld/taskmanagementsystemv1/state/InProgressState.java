package com.lld.taskmanagementsystemv1.state;

import com.lld.taskmanagementsystemv1.entities.Task;
import com.lld.taskmanagementsystemv1.enums.TaskStatus;

// InProgressState: can complete (if subtasks are done) or reopen back to TODO.
public class InProgressState implements TaskState {

    @Override
    public void startProgress(Task task) {
        // Already in progress
        System.out.printf("    [Error] \"%s\" is already in progress.%n", task.getTitle());
    }

    @Override
    public void completeTask(Task task) {
        // Composite guard: parent can only complete if ALL subtasks are DONE.
        // This is a TOCTOU risk in V1 -- the check and state change are not atomic.
        if (task.isComposite() &&
            task.getSubtasks().stream().anyMatch(s -> s.getStatus() != TaskStatus.DONE)) {
            System.out.printf("    [Error] Cannot complete \"%s\" -- subtasks not all done.%n",
                    task.getTitle());
            return;
        }

        // IN_PROGRESS -> DONE
        task.setState(new DoneState());
        task.addLog("Status: IN_PROGRESS -> DONE");
        task.notifyObservers("Status changed to DONE");
    }

    @Override
    public void reopenTask(Task task) {
        // IN_PROGRESS -> TODO
        task.setState(new TodoState());
        task.addLog("Status: IN_PROGRESS -> TODO (reopened)");
        task.notifyObservers("Reopened to TODO");
    }

    @Override
    public TaskStatus getStatus() { return TaskStatus.IN_PROGRESS; }
}

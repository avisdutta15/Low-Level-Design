package com.lld.taskmanagementsystemv1.state;

import com.lld.taskmanagementsystemv1.entities.Task;
import com.lld.taskmanagementsystemv1.enums.TaskStatus;

// State Pattern interface -- each state defines which transitions are valid.
// Invalid transitions print an error and do nothing.
//
// Transition rules:
//   TODO        -> startProgress -> IN_PROGRESS
//   IN_PROGRESS -> completeTask  -> DONE  (only if all subtasks are DONE)
//   IN_PROGRESS -> reopenTask    -> TODO
//   DONE        -> reopenTask    -> TODO
//   TODO        -> completeTask  -> BLOCKED (must go through IN_PROGRESS)
//   DONE        -> startProgress -> BLOCKED (must reopen first)
public interface TaskState {
    void startProgress(Task task);
    void completeTask(Task task);
    void reopenTask(Task task);
    TaskStatus getStatus();
}

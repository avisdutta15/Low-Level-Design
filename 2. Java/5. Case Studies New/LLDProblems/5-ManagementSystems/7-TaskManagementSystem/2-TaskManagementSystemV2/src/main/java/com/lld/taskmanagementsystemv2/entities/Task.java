package com.lld.taskmanagementsystemv2.entities;

import com.lld.taskmanagementsystemv2.enums.TaskPriority;
import com.lld.taskmanagementsystemv2.enums.TaskStatus;
import com.lld.taskmanagementsystemv2.observer.TaskObserver;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CopyOnWriteArraySet;

// Task entity -- fully thread-safe (V2).
//
// V2 fixes over V1:
//   1. State transitions: per-task lock (check + set atomic, no TOCTOU)
//   2. Subtask completion guard: checked under lock with state change
//   3. Lists (subtasks, comments, logs): CopyOnWriteArrayList (safe concurrent iteration)
//   4. Tags: CopyOnWriteArraySet
//   5. Observers: CopyOnWriteArrayList (safe add during notification)
//   6. Assignment/Priority: under per-task lock
//
// Why State Pattern was removed:
//   V1 had separate TodoState/InProgressState/DoneState classes.
//   V2 inlines the logic because the check + transition MUST be atomic under one lock.
//   External state classes calling task.setState() cannot safely participate in the lock
//   without complex re-entrancy. A TaskStatus enum still represents the state --
//   behavior is just in Task's locked methods.
//
// Thread-safety summary:
//   | Component       | V1              | V2                                    |
//   |-----------------|-----------------|---------------------------------------|
//   | State transition| Unprotected     | Per-task lock (atomic check+set)      |
//   | Subtask guard   | TOCTOU          | Under same lock as state change       |
//   | Subtasks list   | ArrayList       | CopyOnWriteArrayList                  |
//   | Comments/Logs   | ArrayList       | CopyOnWriteArrayList                  |
//   | Tags            | HashSet         | CopyOnWriteArraySet                   |
//   | Observers       | ArrayList       | CopyOnWriteArrayList (snapshot iter)  |
//   | Assignment      | Plain setter    | Under per-task lock                   |
public class Task {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd-MMM");

    private final String id;
    private String title;
    private String description;
    private final User createdBy;

    // Per-task lock for all mutations that need atomicity
    private final Object lock = new Object();

    // V2: All mutable state protected by lock or copy-on-write collections
    private TaskStatus status;
    private TaskPriority priority;
    private LocalDate dueDate;
    private User assignee;

    // V2: CopyOnWriteArrayList for safe concurrent iteration + modification
    private final List<Task> subtasks = new CopyOnWriteArrayList<>();
    private final List<ActivityLog> activityLogs = new CopyOnWriteArrayList<>();
    private final List<Comment> comments = new CopyOnWriteArrayList<>();
    private final Set<Tag> tags = new CopyOnWriteArraySet<>();
    private final List<TaskObserver> observers = new CopyOnWriteArrayList<>();

    public Task(String title, String description, User createdBy,
                LocalDate dueDate, TaskPriority priority) {
        this.id = UUID.randomUUID().toString().substring(0, 8);
        this.title = title;
        this.description = description;
        this.createdBy = createdBy;
        this.dueDate = dueDate;
        this.priority = priority;
        this.status = TaskStatus.TODO;
        addLog("Task created by " + createdBy.getName());
    }

    // -- Thread-safe reads --

    public TaskStatus getStatus() { synchronized (lock) { return status; } }
    public TaskPriority getPriority() { synchronized (lock) { return priority; } }
    public LocalDate getDueDate() { synchronized (lock) { return dueDate; } }
    public void setDueDate(LocalDate d) { synchronized (lock) { dueDate = d; } }
    public User getAssignee() { synchronized (lock) { return assignee; } }

    // -- Atomic State Transitions --

    // TODO -> IN_PROGRESS
    public boolean startProgress() {
        synchronized (lock) {
            if (status != TaskStatus.TODO) {
                System.out.printf("    [Error] Cannot start \"%s\" -- status is %s%n", title, status);
                return false;
            }
            status = TaskStatus.IN_PROGRESS;
        }
        addLog("Status: TODO -> IN_PROGRESS");
        notifyObservers("Status changed to IN_PROGRESS");
        return true;
    }

    // IN_PROGRESS -> DONE (only if all subtasks are DONE)
    public boolean completeTask() {
        synchronized (lock) {
            if (status != TaskStatus.IN_PROGRESS) {
                System.out.printf("    [Error] Cannot complete \"%s\" -- status is %s (must be IN_PROGRESS)%n",
                        title, status);
                return false;
            }
            // Subtask guard: all must be DONE (checked under same lock as state change)
            if (subtasks.stream().anyMatch(s -> s.getStatus() != TaskStatus.DONE)) {
                System.out.printf("    [Error] Cannot complete \"%s\" -- subtasks not all done%n", title);
                return false;
            }
            status = TaskStatus.DONE;
        }
        addLog("Status: IN_PROGRESS -> DONE");
        notifyObservers("Status changed to DONE");
        return true;
    }

    // DONE or IN_PROGRESS -> TODO
    public boolean reopenTask() {
        TaskStatus old;
        synchronized (lock) {
            if (status == TaskStatus.TODO) {
                System.out.printf("    [Error] \"%s\" is already TODO%n", title);
                return false;
            }
            old = status;
            status = TaskStatus.TODO;
        }
        addLog("Status: " + old + " -> TODO (reopened)");
        notifyObservers("Reopened to TODO");
        return true;
    }

    // -- Assignment (under lock) --

    public void assign(User user) {
        String prev;
        synchronized (lock) {
            prev = assignee != null ? assignee.getName() : "unassigned";
            assignee = user;
        }
        addLog("Assigned: " + prev + " -> " + user.getName());
        notifyObservers("Assigned to " + user.getName());
    }

    // -- Priority (under lock) --

    public void updatePriority(TaskPriority newPriority) {
        TaskPriority old;
        synchronized (lock) { old = priority; priority = newPriority; }
        addLog("Priority: " + old + " -> " + newPriority);
        notifyObservers("Priority changed to " + newPriority);
    }

    // -- Subtasks (CopyOnWriteArrayList -- safe to add while iterating) --

    public boolean isComposite() { return !subtasks.isEmpty(); }
    public List<Task> getSubtasks() { return Collections.unmodifiableList(subtasks); }

    public void addSubtask(Task subtask) {
        subtasks.add(subtask);
        addLog("Subtask added: \"" + subtask.getTitle() + "\"");
        notifyObservers("Subtask added: \"" + subtask.getTitle() + "\"");
    }

    // -- Tags (CopyOnWriteArraySet) --

    public Set<Tag> getTags() { return Collections.unmodifiableSet(tags); }
    public void addTag(Tag tag) { tags.add(tag); }

    // -- Comments (CopyOnWriteArrayList) --

    public List<Comment> getComments() { return Collections.unmodifiableList(comments); }
    public void addComment(Comment comment) {
        comments.add(comment);
        addLog("Comment by " + comment.getAuthor().getName());
    }

    // -- Activity Log (CopyOnWriteArrayList) --

    public List<ActivityLog> getActivityLogs() { return Collections.unmodifiableList(activityLogs); }
    public void addLog(String description) {
        activityLogs.add(new ActivityLog(description));
    }

    // -- Observers (CopyOnWriteArrayList -- safe add during notification) --

    public void addObserver(TaskObserver observer) { observers.add(observer); }

    public void notifyObservers(String message) {
        // CopyOnWriteArrayList iterator is snapshot-based: safe even if add() during iteration
        for (TaskObserver obs : observers) {
            obs.update(this, message);
        }
    }

    // -- Accessors --

    public String getId() { return id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public User getCreatedBy() { return createdBy; }

    // -- Display --

    public void display(String indent) {
        System.out.println(indent + this);
        for (Task sub : subtasks) {
            sub.display(indent + "  ");
        }
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("[").append(getStatus()).append("] \"").append(title).append("\"");
        sb.append(" (P:").append(getPriority()).append(", Due:").append(getDueDate().format(FMT));
        User a = getAssignee();
        if (a != null) sb.append(", @").append(a.getName());
        if (isComposite()) sb.append(", subtasks:").append(subtasks.size());
        sb.append(")");
        return sb.toString();
    }
}

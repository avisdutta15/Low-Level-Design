package com.lld.taskmanagementsystemv1.entities;

import com.lld.taskmanagementsystemv1.enums.TaskPriority;
import com.lld.taskmanagementsystemv1.enums.TaskStatus;
import com.lld.taskmanagementsystemv1.observer.TaskObserver;
import com.lld.taskmanagementsystemv1.state.TaskState;
import com.lld.taskmanagementsystemv1.state.TodoState;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

// Task entity with Composite (subtasks) and State (transitions) patterns.
//
// V1 Thread-Safety Issues (fixed in V2):
//   1. State transition race (TOCTOU): _currentState read + write not atomic
//   2. Subtask guard race: check subtasks and set state separately
//   3. List concurrent modification: plain ArrayList for subtasks/comments/logs
//   4. Observer list race: add during notification crashes
//   5. Assignment race: last write wins, no coordination
public class Task {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd-MMM");

    private final String id;
    private String title;
    private String description;
    private final User createdBy;
    private LocalDate dueDate;
    private TaskPriority priority;
    private User assignee;

    // State Pattern: delegates transitions to current state object
    private TaskState currentState;

    // Composite: subtasks are child tasks
    private final List<Task> subtasks = new ArrayList<>();
    private final List<ActivityLog> activityLogs = new ArrayList<>();
    private final Set<Tag> tags = new HashSet<>();
    private final List<Comment> comments = new ArrayList<>();
    private final List<TaskObserver> observers = new ArrayList<>();

    public Task(String title, String description, User createdBy,
                LocalDate dueDate, TaskPriority priority) {
        this.id = UUID.randomUUID().toString().substring(0, 8);
        this.title = title;
        this.description = description;
        this.createdBy = createdBy;
        this.dueDate = dueDate;
        this.priority = priority;
        this.currentState = new TodoState();
        addLog("Task created by " + createdBy.getName());
    }

    // -- State Pattern delegates --

    public void startProgress() { currentState.startProgress(this); }
    public void completeTask() { currentState.completeTask(this); }
    public void reopenTask() { currentState.reopenTask(this); }
    public TaskStatus getStatus() { return currentState.getStatus(); }

    // Called by state classes to change the current state
    public void setState(TaskState state) { this.currentState = state; }

    // -- Composite: subtasks --

    public List<Task> getSubtasks() { return Collections.unmodifiableList(subtasks); }
    public boolean isComposite() { return !subtasks.isEmpty(); }

    public void addSubtask(Task subtask) {
        subtasks.add(subtask);
        addLog("Subtask added: \"" + subtask.getTitle() + "\"");
        notifyObservers("Subtask added: \"" + subtask.getTitle() + "\"");
    }

    // -- Assignment --

    public void assign(User user) {
        String prev = assignee != null ? assignee.getName() : "unassigned";
        this.assignee = user;
        addLog("Assigned: " + prev + " -> " + user.getName());
        notifyObservers("Assigned to " + user.getName());
    }

    // -- Priority --

    public void updatePriority(TaskPriority newPriority) {
        TaskPriority old = this.priority;
        this.priority = newPriority;
        addLog("Priority: " + old + " -> " + newPriority);
        notifyObservers("Priority changed to " + newPriority);
    }

    // -- Tags --

    public Set<Tag> getTags() { return Collections.unmodifiableSet(tags); }
    public void addTag(Tag tag) { tags.add(tag); }

    // -- Comments --

    public List<Comment> getComments() { return Collections.unmodifiableList(comments); }
    public void addComment(Comment comment) {
        comments.add(comment);
        addLog("Comment by " + comment.getAuthor().getName());
    }

    // -- Activity Log --

    public List<ActivityLog> getActivityLogs() { return Collections.unmodifiableList(activityLogs); }
    public void addLog(String description) {
        activityLogs.add(new ActivityLog(description));
    }

    // -- Observer --

    public void addObserver(TaskObserver observer) { observers.add(observer); }
    public void removeObserver(TaskObserver observer) { observers.remove(observer); }
    public void notifyObservers(String message) {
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
    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
    public TaskPriority getPriority() { return priority; }
    public User getAssignee() { return assignee; }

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
        sb.append(" (P:").append(priority).append(", Due:").append(dueDate.format(FMT));
        if (assignee != null) sb.append(", @").append(assignee.getName());
        if (isComposite()) sb.append(", subtasks:").append(subtasks.size());
        sb.append(")");
        return sb.toString();
    }
}

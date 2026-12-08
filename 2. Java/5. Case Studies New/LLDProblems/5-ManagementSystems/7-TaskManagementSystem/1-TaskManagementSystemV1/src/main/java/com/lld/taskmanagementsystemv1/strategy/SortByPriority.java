package com.lld.taskmanagementsystemv1.strategy;

import com.lld.taskmanagementsystemv1.entities.Task;

import java.util.Comparator;
import java.util.List;

// Sorts tasks by priority descending (CRITICAL first).
public class SortByPriority implements TaskSortStrategy {
    @Override
    public void sort(List<Task> tasks) {
        tasks.sort(Comparator.comparing(Task::getPriority).reversed());
    }
}

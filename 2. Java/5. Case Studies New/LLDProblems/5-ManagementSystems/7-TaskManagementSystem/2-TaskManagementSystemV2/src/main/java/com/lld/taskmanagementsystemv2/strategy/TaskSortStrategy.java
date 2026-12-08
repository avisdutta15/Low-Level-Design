package com.lld.taskmanagementsystemv2.strategy;

import com.lld.taskmanagementsystemv2.entities.Task;

import java.util.List;

// Strategy Pattern interface for sorting tasks in different orders.
// New sort orders = new class, no changes to existing code.
public interface TaskSortStrategy {
    void sort(List<Task> tasks);
}

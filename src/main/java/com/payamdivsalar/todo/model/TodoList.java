package com.payamdivsalar.todo.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class TodoList {
    private final ListId id;
    private final UserId ownerId;
    private final ListName name;
    private final Map<TaskId, Task> tasks = new LinkedHashMap<>();

    public TodoList(ListId id, UserId ownerId, ListName name) {
        if (id == null || ownerId == null || name == null) {
            throw new IllegalArgumentException("TodoList fields are required");
        }
        this.id = id;
        this.ownerId = ownerId;
        this.name = name;
    }

    public ListId getId() {
        return id;
    }

    public ListName getName() {
        return name;
    }

    public boolean isOwnedBy(UserId userId) {
        return ownerId.equals(userId);
    }

    public Task addTask(TaskId id, TaskTitle title, Priority priority, Optional<DueDate> dueDate) {
        if (id == null || title == null || priority == null || dueDate == null) {
            throw new IllegalArgumentException("Task fields are required");
        }
        if (tasks.containsKey(id)) {
            throw new IllegalArgumentException("Task ID already exists");
        }
        Task task = new Task(id, title, priority, dueDate);
        tasks.put(id, task);
        return task;
    }

    public Optional<Task> findTask(TaskId id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(tasks.get(id));
    }

    public void removeTask(TaskId id) {
        tasks.remove(id);
    }

    public List<Task> getTasks() {
        return List.copyOf(tasks.values());
    }

    public int countPendingTasks() {
        int count = 0;
        for (Task task : tasks.values()) {
            if (task.getStatus() == TaskStatus.PENDING) {
                count++;
            }
        }
        return count;
    }

    public List<Task> findOverdueTasks(LocalDate today) {
        if (today == null) {
            throw new IllegalArgumentException("Today is required");
        }
        List<Task> overdue = new ArrayList<>();
        for (Task task : tasks.values()) {
            if (task.isOverdue(today)) {
                overdue.add(task);
            }
        }
        return overdue;
    }

    public boolean isEmpty() {
        return tasks.isEmpty();
    }
}

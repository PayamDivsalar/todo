package com.payamdivsalar.todo.model;

import java.time.LocalDate;
import java.util.Optional;

public final class Task {
    private final TaskId id;
    private TaskTitle title;
    private Priority priority;
    private DueDate dueDate;
    private TaskStatus status;

    public Task(TaskId id, TaskTitle title, Priority priority, Optional<DueDate> dueDate) {
        if (id == null || title == null || priority == null || dueDate == null) {
            throw new IllegalArgumentException("Task fields are required");
        }
        this.id = id;
        this.title = title;
        this.priority = priority;
        this.dueDate = dueDate.orElse(null);
        this.status = TaskStatus.PENDING;
    }

    public void edit(TaskTitle title, Priority priority, Optional<DueDate> dueDate) {
        if (title == null || priority == null || dueDate == null) {
            throw new IllegalArgumentException("Task fields are required");
        }
        if (status == TaskStatus.DONE) {
            throw new IllegalStateException("Done task cannot be edited");
        }
        this.title = title;
        this.priority = priority;
        this.dueDate = dueDate.orElse(null);
    }

    public void changeStatus(TaskStatus target) {
        if (target == null) {
            throw new IllegalArgumentException("Target status is required");
        }
        if (target == status) {
            throw new IllegalStateException("Task already has this status");
        }
        this.status = target;
    }

    public boolean isOverdue(LocalDate today) {
        if (today == null) {
            throw new IllegalArgumentException("Today is required");
        }
        return status == TaskStatus.PENDING
                && dueDate != null
                && dueDate.isBefore(today);
    }

    public TaskId getId() {
        return id;
    }

    public TaskTitle getTitle() {
        return title;
    }

    public Priority getPriority() {
        return priority;
    }

    public Optional<DueDate> getDueDate() {
        return Optional.ofNullable(dueDate);
    }

    public TaskStatus getStatus() {
        return status;
    }
}

package com.payamdivsalar.todo.model;

public record OverdueTask(
        TaskId taskId,
        TaskTitle title,
        Priority priority,
        DueDate dueDate,
        TaskStatus status,
        ListName listName) {
}

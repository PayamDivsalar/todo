package com.payamdivsalar.todo.ui;

import com.payamdivsalar.todo.model.Task;
import com.payamdivsalar.todo.model.TaskStatus;
import com.payamdivsalar.todo.service.Result;
import com.payamdivsalar.todo.service.TaskService;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Console workflow for US7 (add task), US8 (view tasks), US9 (edit task),
 * US10 (change status) and US11 (delete task).
 */
final class TaskMenuHandler {
    private final TaskService taskService;
    private final ConsoleIO io;

    TaskMenuHandler(TaskService taskService, ConsoleIO io) {
        if (taskService == null || io == null) {
            throw new IllegalArgumentException("Task service and console IO are required");
        }
        this.taskService = taskService;
        this.io = io;
    }

    void addTask() {
        Optional<Long> listId = io.readId(Messages.PROMPT_LIST_ID);
        if (listId.isEmpty()) {
            return;
        }
        Optional<String> title = io.promptLine(Messages.PROMPT_TASK_TITLE);
        if (title.isEmpty()) {
            return;
        }
        Optional<String> priorityLine = io.promptLine(Messages.PROMPT_PRIORITY);
        if (priorityLine.isEmpty()) {
            return;
        }
        String priorityLabel = io.priorityLabel(priorityLine.get());
        if (priorityLabel == null) {
            io.println(Messages.INVALID_PRIORITY);
            return;
        }
        Optional<String> dueDate = io.promptLine(Messages.PROMPT_DUE_DATE);
        if (dueDate.isEmpty()) {
            return;
        }
        Result<Task> result = taskService.addTask(listId.get(), title.get(), priorityLabel, dueDate.get());
        if (result.isSuccess()) {
            io.println(Messages.TASK_ADDED_PREFIX + result.value().getId().value());
        } else {
            io.printError(result.error());
        }
    }

    void viewTasks() {
        Optional<Long> listId = io.readId(Messages.PROMPT_LIST_ID);
        if (listId.isEmpty()) {
            return;
        }
        Result<List<Task>> result = taskService.getTasks(listId.get());
        if (!result.isSuccess()) {
            io.printError(result.error());
            return;
        }
        List<Task> tasks = result.value();
        if (tasks.isEmpty()) {
            io.println(Messages.NO_TASKS);
            return;
        }
        io.println(Messages.TASKS_HEADER);
        for (Task task : tasks) {
            String due = task.getDueDate().isPresent()
                    ? task.getDueDate().get().toString()
                    : Messages.NO_DUE_DATE;
            io.println(String.format(Locale.ROOT, Messages.TASK_LINE_FORMAT,
                    task.getId().value(),
                    task.getTitle().value(),
                    task.getPriority().label(),
                    due,
                    task.getStatus().label()));
        }
    }

    void editTask() {
        Optional<Long> taskId = io.readId(Messages.PROMPT_TASK_ID);
        if (taskId.isEmpty()) {
            return;
        }
        Optional<String> title = io.promptLine(Messages.PROMPT_EDIT_TITLE);
        if (title.isEmpty()) {
            return;
        }
        Optional<String> priorityLine = io.promptLine(Messages.PROMPT_EDIT_PRIORITY);
        if (priorityLine.isEmpty()) {
            return;
        }
        String priorityInput;
        if (priorityLine.get().isBlank()) {
            priorityInput = "";
        } else {
            priorityInput = io.priorityLabel(priorityLine.get());
            if (priorityInput == null) {
                io.println(Messages.INVALID_PRIORITY);
                return;
            }
        }
        Optional<String> dueDate = io.promptLine(Messages.PROMPT_EDIT_DUE_DATE);
        if (dueDate.isEmpty()) {
            return;
        }
        Result<Task> result = taskService.editTask(taskId.get(), title.get(), priorityInput, dueDate.get());
        if (result.isSuccess()) {
            io.println(Messages.TASK_EDITED);
        } else {
            io.printError(result.error());
        }
    }

    void changeStatus() {
        Optional<Long> taskId = io.readId(Messages.PROMPT_TASK_ID);
        if (taskId.isEmpty()) {
            return;
        }
        Optional<String> statusLine = io.promptLine(Messages.PROMPT_NEW_STATUS);
        if (statusLine.isEmpty()) {
            return;
        }
        TaskStatus target = io.statusChoice(statusLine.get());
        if (target == null) {
            io.println(Messages.INVALID_STATUS);
            return;
        }
        Result<Task> result = taskService.changeStatus(taskId.get(), target);
        if (result.isSuccess()) {
            io.println(Messages.STATUS_CHANGED);
        } else {
            io.printError(result.error());
        }
    }

    void deleteTask() {
        Optional<Long> taskId = io.readId(Messages.PROMPT_TASK_ID);
        if (taskId.isEmpty()) {
            return;
        }
        Optional<String> confirmation = io.promptLine(Messages.PROMPT_CONFIRM_DELETE);
        if (confirmation.isEmpty()) {
            return;
        }
        String answer = confirmation.get().strip();
        boolean confirmed;
        if ("1".equals(answer)) {
            confirmed = true;
        } else if ("2".equals(answer)) {
            confirmed = false;
        } else {
            io.println(Messages.INVALID_CONFIRMATION);
            return;
        }
        Result<Boolean> result = taskService.deleteTask(taskId.get(), confirmed);
        if (!result.isSuccess()) {
            io.printError(result.error());
            return;
        }
        io.println(result.value() ? Messages.TASK_DELETED : Messages.DELETION_CANCELLED);
    }
}

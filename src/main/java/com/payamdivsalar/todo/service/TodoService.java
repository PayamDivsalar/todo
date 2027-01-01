package com.payamdivsalar.todo.service;

import com.payamdivsalar.todo.model.DueDate;
import com.payamdivsalar.todo.model.ListId;
import com.payamdivsalar.todo.model.ListName;
import com.payamdivsalar.todo.model.ListSummary;
import com.payamdivsalar.todo.model.OverdueTask;
import com.payamdivsalar.todo.model.Priority;
import com.payamdivsalar.todo.model.Task;
import com.payamdivsalar.todo.model.TaskId;
import com.payamdivsalar.todo.model.TaskStatus;
import com.payamdivsalar.todo.model.TaskTitle;
import com.payamdivsalar.todo.model.TodoList;
import com.payamdivsalar.todo.model.UserId;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class TodoService {
    private static final String REMOVE_DUE_DATE = "-";

    private final Session session;
    private final Clock clock;
    private final Map<ListId, TodoList> lists = new LinkedHashMap<>();
    private long nextListId = 1;
    private long nextTaskId = 1;

    public TodoService(Session session, Clock clock) {
        if (session == null || clock == null) {
            throw new IllegalArgumentException("Session and clock are required");
        }
        this.session = session;
        this.clock = clock;
    }

    public Result<TodoList> createList(String rawName) {
        if (!session.isLoggedIn()) {
            return Result.failure(ErrorCode.NOT_LOGGED_IN);
        }
        UserId ownerId = session.requireUserId();
        ListName name;
        try {
            name = ListName.of(rawName);
        } catch (IllegalArgumentException ex) {
            return Result.failure(ErrorCode.INVALID_LIST_NAME);
        }
        for (TodoList list : lists.values()) {
            if (list.isOwnedBy(ownerId) && list.getName().equals(name)) {
                return Result.failure(ErrorCode.LIST_NAME_TAKEN);
            }
        }
        TodoList list = new TodoList(ListId.of(nextListId++), ownerId, name);
        lists.put(list.getId(), list);
        return Result.success(list);
    }

    public Result<List<ListSummary>> getLists() {
        if (!session.isLoggedIn()) {
            return Result.failure(ErrorCode.NOT_LOGGED_IN);
        }
        UserId ownerId = session.requireUserId();
        List<ListSummary> summaries = new ArrayList<>();
        for (TodoList list : lists.values()) {
            if (list.isOwnedBy(ownerId)) {
                summaries.add(new ListSummary(list.getId(), list.getName(), list.countPendingTasks()));
            }
        }
        return Result.success(summaries);
    }

    public Result<Void> deleteList(long listId) {
        if (!session.isLoggedIn()) {
            return Result.failure(ErrorCode.NOT_LOGGED_IN);
        }
        Optional<TodoList> found = findOwnedList(session.requireUserId(), ListId.of(listId));
        if (found.isEmpty()) {
            return Result.failure(ErrorCode.NOT_FOUND);
        }
        TodoList list = found.get();
        if (!list.isEmpty()) {
            return Result.failure(ErrorCode.LIST_NOT_EMPTY);
        }
        lists.remove(list.getId());
        return Result.success(null);
    }

    public Result<Task> addTask(long listId, String rawTitle, String rawPriority, String rawDueDate) {
        if (!session.isLoggedIn()) {
            return Result.failure(ErrorCode.NOT_LOGGED_IN);
        }
        Optional<TodoList> found = findOwnedList(session.requireUserId(), ListId.of(listId));
        if (found.isEmpty()) {
            return Result.failure(ErrorCode.NOT_FOUND);
        }
        TaskTitle title;
        try {
            title = TaskTitle.of(rawTitle);
        } catch (IllegalArgumentException ex) {
            return Result.failure(ErrorCode.INVALID_TITLE);
        }
        Priority priority;
        try {
            priority = Priority.parse(rawPriority);
        } catch (IllegalArgumentException ex) {
            return Result.failure(ErrorCode.INVALID_PRIORITY);
        }
        Optional<DueDate> dueDate;
        if (rawDueDate == null || rawDueDate.isBlank()) {
            dueDate = Optional.empty();
        } else {
            try {
                dueDate = Optional.of(DueDate.parseNew(rawDueDate, LocalDate.now(clock)));
            } catch (IllegalArgumentException ex) {
                return Result.failure(ErrorCode.INVALID_DUE_DATE);
            }
        }
        Task task = found.get().addTask(TaskId.of(nextTaskId++), title, priority, dueDate);
        return Result.success(task);
    }

    public Result<List<Task>> getTasks(long listId) {
        if (!session.isLoggedIn()) {
            return Result.failure(ErrorCode.NOT_LOGGED_IN);
        }
        Optional<TodoList> found = findOwnedList(session.requireUserId(), ListId.of(listId));
        if (found.isEmpty()) {
            return Result.failure(ErrorCode.NOT_FOUND);
        }
        return Result.success(found.get().getTasks());
    }

    public Result<Task> editTask(long taskId, String rawTitle, String rawPriority, String rawDueDate) {
        if (!session.isLoggedIn()) {
            return Result.failure(ErrorCode.NOT_LOGGED_IN);
        }
        Optional<ListedTask> found = findOwnedTask(session.requireUserId(), TaskId.of(taskId));
        if (found.isEmpty()) {
            return Result.failure(ErrorCode.NOT_FOUND);
        }
        Task task = found.get().task();
        if (task.getStatus() == TaskStatus.DONE) {
            return Result.failure(ErrorCode.TASK_DONE);
        }

        TaskTitle newTitle = task.getTitle();
        if (rawTitle != null && !rawTitle.isBlank()) {
            try {
                newTitle = TaskTitle.of(rawTitle);
            } catch (IllegalArgumentException ex) {
                return Result.failure(ErrorCode.INVALID_TITLE);
            }
        }

        Priority newPriority = task.getPriority();
        if (rawPriority != null && !rawPriority.isBlank()) {
            try {
                newPriority = Priority.parse(rawPriority);
            } catch (IllegalArgumentException ex) {
                return Result.failure(ErrorCode.INVALID_PRIORITY);
            }
        }

        Optional<DueDate> newDueDate = task.getDueDate();
        if (rawDueDate != null && !rawDueDate.isBlank()) {
            String trimmedDueDate = rawDueDate.strip();
            if (REMOVE_DUE_DATE.equals(trimmedDueDate)) {
                newDueDate = Optional.empty();
            } else {
                try {
                    newDueDate = Optional.of(DueDate.parseNew(trimmedDueDate, LocalDate.now(clock)));
                } catch (IllegalArgumentException ex) {
                    return Result.failure(ErrorCode.INVALID_DUE_DATE);
                }
            }
        }

        task.edit(newTitle, newPriority, newDueDate);
        return Result.success(task);
    }

    public Result<Task> changeStatus(long taskId, TaskStatus target) {
        if (!session.isLoggedIn()) {
            return Result.failure(ErrorCode.NOT_LOGGED_IN);
        }
        Optional<ListedTask> found = findOwnedTask(session.requireUserId(), TaskId.of(taskId));
        if (found.isEmpty()) {
            return Result.failure(ErrorCode.NOT_FOUND);
        }
        if (target == null) {
            return Result.failure(ErrorCode.INVALID_STATUS);
        }
        Task task = found.get().task();
        if (task.getStatus() == target) {
            return Result.failure(ErrorCode.SAME_STATUS);
        }
        task.changeStatus(target);
        return Result.success(task);
    }

    public Result<Boolean> deleteTask(long taskId, boolean confirmed) {
        if (!session.isLoggedIn()) {
            return Result.failure(ErrorCode.NOT_LOGGED_IN);
        }
        Optional<ListedTask> found = findOwnedTask(session.requireUserId(), TaskId.of(taskId));
        if (found.isEmpty()) {
            return Result.failure(ErrorCode.NOT_FOUND);
        }
        if (!confirmed) {
            return Result.success(false);
        }
        found.get().list().removeTask(TaskId.of(taskId));
        return Result.success(true);
    }

    public Result<List<OverdueTask>> getOverdueTasks() {
        if (!session.isLoggedIn()) {
            return Result.failure(ErrorCode.NOT_LOGGED_IN);
        }
        UserId ownerId = session.requireUserId();
        LocalDate today = LocalDate.now(clock);
        List<OverdueTask> overdue = new ArrayList<>();
        for (TodoList list : lists.values()) {
            if (!list.isOwnedBy(ownerId)) {
                continue;
            }
            for (Task task : list.findOverdueTasks(today)) {
                overdue.add(new OverdueTask(
                        task.getId(),
                        task.getTitle(),
                        task.getPriority(),
                        task.getDueDate().orElseThrow(),
                        task.getStatus(),
                        list.getName()));
            }
        }
        overdue.sort(Comparator.comparing(OverdueTask::dueDate).thenComparing(OverdueTask::taskId));
        return Result.success(overdue);
    }

    private Optional<TodoList> findOwnedList(UserId ownerId, ListId listId) {
        TodoList list = lists.get(listId);
        if (list == null || !list.isOwnedBy(ownerId)) {
            return Optional.empty();
        }
        return Optional.of(list);
    }

    private Optional<ListedTask> findOwnedTask(UserId ownerId, TaskId taskId) {
        for (TodoList list : lists.values()) {
            if (!list.isOwnedBy(ownerId)) {
                continue;
            }
            Optional<Task> task = list.findTask(taskId);
            if (task.isPresent()) {
                return Optional.of(new ListedTask(list, task.get()));
            }
        }
        return Optional.empty();
    }

    private record ListedTask(TodoList list, Task task) {
    }
}

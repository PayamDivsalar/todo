package com.payamdivsalar.todo.service;

import com.payamdivsalar.todo.model.DueDate;
import com.payamdivsalar.todo.model.ListId;
import com.payamdivsalar.todo.model.Priority;
import com.payamdivsalar.todo.model.Task;
import com.payamdivsalar.todo.model.TaskId;
import com.payamdivsalar.todo.model.TaskStatus;
import com.payamdivsalar.todo.model.TaskTitle;
import com.payamdivsalar.todo.model.TodoList;
import com.payamdivsalar.todo.model.UserId;
import com.payamdivsalar.todo.service.repository.DataAccessException;
import com.payamdivsalar.todo.service.repository.TodoListRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public final class TaskService {
    private static final String REMOVE_DUE_DATE = "-";

    private final TodoListRepository repository;
    private final Session session;
    private final Clock clock;
    private long nextTaskId = 1;

    public TaskService(TodoListRepository repository, Session session, Clock clock) {
        if (repository == null || session == null || clock == null) {
            throw new IllegalArgumentException("Todo list repository, session and clock are required");
        }
        this.repository = repository;
        this.session = session;
        this.clock = clock;
    }

    public Result<Task> addTask(long listId, String rawTitle, String rawPriority, String rawDueDate) {
        if (!session.isLoggedIn()) {
            return Result.failure(ErrorCode.NOT_LOGGED_IN);
        }
        Optional<TodoList> found;
        try {
            found = findOwnedList(session.requireUserId(), ListId.of(listId));
        } catch (DataAccessException ex) {
            return Result.failure(ErrorCode.DATA_ACCESS_ERROR);
        }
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
        TodoList list = found.get();
        Task task = list.addTask(TaskId.of(nextTaskId), title, priority, dueDate);
        try {
            repository.save(list);
        } catch (DataAccessException ex) {
            return Result.failure(ErrorCode.DATA_ACCESS_ERROR);
        }
        nextTaskId++;
        return Result.success(task);
    }

    public Result<List<Task>> getTasks(long listId) {
        if (!session.isLoggedIn()) {
            return Result.failure(ErrorCode.NOT_LOGGED_IN);
        }
        Optional<TodoList> found;
        try {
            found = findOwnedList(session.requireUserId(), ListId.of(listId));
        } catch (DataAccessException ex) {
            return Result.failure(ErrorCode.DATA_ACCESS_ERROR);
        }
        if (found.isEmpty()) {
            return Result.failure(ErrorCode.NOT_FOUND);
        }
        return Result.success(found.get().getTasks());
    }

    public Result<Task> editTask(long taskId, String rawTitle, String rawPriority, String rawDueDate) {
        if (!session.isLoggedIn()) {
            return Result.failure(ErrorCode.NOT_LOGGED_IN);
        }
        List<TodoList> owned;
        try {
            owned = repository.findAllByOwner(session.requireUserId());
        } catch (DataAccessException ex) {
            return Result.failure(ErrorCode.DATA_ACCESS_ERROR);
        }
        Optional<LocatedTask> found = locateTask(owned, TaskId.of(taskId));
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
        try {
            repository.save(found.get().list());
        } catch (DataAccessException ex) {
            return Result.failure(ErrorCode.DATA_ACCESS_ERROR);
        }
        return Result.success(task);
    }

    public Result<Task> changeStatus(long taskId, TaskStatus target) {
        if (!session.isLoggedIn()) {
            return Result.failure(ErrorCode.NOT_LOGGED_IN);
        }
        List<TodoList> owned;
        try {
            owned = repository.findAllByOwner(session.requireUserId());
        } catch (DataAccessException ex) {
            return Result.failure(ErrorCode.DATA_ACCESS_ERROR);
        }
        Optional<LocatedTask> found = locateTask(owned, TaskId.of(taskId));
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
        try {
            repository.save(found.get().list());
        } catch (DataAccessException ex) {
            return Result.failure(ErrorCode.DATA_ACCESS_ERROR);
        }
        return Result.success(task);
    }

    public Result<Boolean> deleteTask(long taskId, boolean confirmed) {
        if (!session.isLoggedIn()) {
            return Result.failure(ErrorCode.NOT_LOGGED_IN);
        }
        List<TodoList> owned;
        try {
            owned = repository.findAllByOwner(session.requireUserId());
        } catch (DataAccessException ex) {
            return Result.failure(ErrorCode.DATA_ACCESS_ERROR);
        }
        Optional<LocatedTask> found = locateTask(owned, TaskId.of(taskId));
        if (found.isEmpty()) {
            return Result.failure(ErrorCode.NOT_FOUND);
        }
        if (!confirmed) {
            return Result.success(false);
        }
        found.get().list().removeTask(TaskId.of(taskId));
        try {
            repository.save(found.get().list());
        } catch (DataAccessException ex) {
            return Result.failure(ErrorCode.DATA_ACCESS_ERROR);
        }
        return Result.success(true);
    }

    private Optional<TodoList> findOwnedList(UserId ownerId, ListId listId) {
        Optional<TodoList> found = repository.findById(listId);
        if (found.isEmpty() || !found.get().isOwnedBy(ownerId)) {
            return Optional.empty();
        }
        return found;
    }

    private Optional<LocatedTask> locateTask(List<TodoList> ownedLists, TaskId taskId) {
        for (TodoList list : ownedLists) {
            Optional<Task> task = list.findTask(taskId);
            if (task.isPresent()) {
                return Optional.of(new LocatedTask(list, task.get()));
            }
        }
        return Optional.empty();
    }

    private record LocatedTask(TodoList list, Task task) {
    }
}

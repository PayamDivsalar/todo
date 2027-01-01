package com.payamdivsalar.todo.service;

import com.payamdivsalar.todo.model.OverdueTask;
import com.payamdivsalar.todo.model.Task;
import com.payamdivsalar.todo.model.TodoList;
import com.payamdivsalar.todo.model.UserId;
import com.payamdivsalar.todo.service.repository.DataAccessException;
import com.payamdivsalar.todo.service.repository.TodoListRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class OverdueService {
    private final TodoListRepository repository;
    private final Session session;
    private final Clock clock;

    public OverdueService(TodoListRepository repository, Session session, Clock clock) {
        if (repository == null || session == null || clock == null) {
            throw new IllegalArgumentException("Todo list repository, session and clock are required");
        }
        this.repository = repository;
        this.session = session;
        this.clock = clock;
    }

    public Result<List<OverdueTask>> getOverdueTasks() {
        if (!session.isLoggedIn()) {
            return Result.failure(ErrorCode.NOT_LOGGED_IN);
        }
        UserId ownerId = session.requireUserId();
        List<TodoList> owned;
        try {
            owned = repository.findAllByOwner(ownerId);
        } catch (DataAccessException ex) {
            return Result.failure(ErrorCode.DATA_ACCESS_ERROR);
        }
        LocalDate today = LocalDate.now(clock);
        List<OverdueTask> overdue = new ArrayList<>();
        for (TodoList list : owned) {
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
}

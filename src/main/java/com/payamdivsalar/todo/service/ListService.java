package com.payamdivsalar.todo.service;

import com.payamdivsalar.todo.model.ListId;
import com.payamdivsalar.todo.model.ListName;
import com.payamdivsalar.todo.model.ListSummary;
import com.payamdivsalar.todo.model.TodoList;
import com.payamdivsalar.todo.model.UserId;
import com.payamdivsalar.todo.service.repository.DataAccessException;
import com.payamdivsalar.todo.service.repository.TodoListRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class ListService {
    private final TodoListRepository repository;
    private final Session session;
    private long nextListId = 1;

    public ListService(TodoListRepository repository, Session session) {
        if (repository == null || session == null) {
            throw new IllegalArgumentException("Todo list repository and session are required");
        }
        this.repository = repository;
        this.session = session;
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
        List<TodoList> owned;
        try {
            owned = repository.findAllByOwner(ownerId);
        } catch (DataAccessException ex) {
            return Result.failure(ErrorCode.DATA_ACCESS_ERROR);
        }
        for (TodoList list : owned) {
            if (list.getName().equals(name)) {
                return Result.failure(ErrorCode.LIST_NAME_TAKEN);
            }
        }
        TodoList list = new TodoList(ListId.of(nextListId), ownerId, name);
        try {
            repository.save(list);
        } catch (DataAccessException ex) {
            return Result.failure(ErrorCode.DATA_ACCESS_ERROR);
        }
        nextListId++;
        return Result.success(list);
    }

    public Result<List<ListSummary>> getLists() {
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
        List<ListSummary> summaries = new ArrayList<>();
        for (TodoList list : owned) {
            summaries.add(new ListSummary(list.getId(), list.getName(), list.countPendingTasks()));
        }
        return Result.success(summaries);
    }

    public Result<Void> deleteList(long listId) {
        if (!session.isLoggedIn()) {
            return Result.failure(ErrorCode.NOT_LOGGED_IN);
        }
        UserId ownerId = session.requireUserId();
        Optional<TodoList> found;
        try {
            found = repository.findById(ListId.of(listId));
        } catch (DataAccessException ex) {
            return Result.failure(ErrorCode.DATA_ACCESS_ERROR);
        }
        if (found.isEmpty() || !found.get().isOwnedBy(ownerId)) {
            return Result.failure(ErrorCode.NOT_FOUND);
        }
        TodoList list = found.get();
        if (!list.isEmpty()) {
            return Result.failure(ErrorCode.LIST_NOT_EMPTY);
        }
        try {
            repository.deleteById(list.getId());
        } catch (DataAccessException ex) {
            return Result.failure(ErrorCode.DATA_ACCESS_ERROR);
        }
        return Result.success(null);
    }
}

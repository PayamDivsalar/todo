package com.payamdivsalar.todo.infrastructure;

import com.payamdivsalar.todo.model.ListId;
import com.payamdivsalar.todo.model.TodoList;
import com.payamdivsalar.todo.model.UserId;
import com.payamdivsalar.todo.service.repository.TodoListRepository;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * In-memory {@link TodoListRepository}. Every find returns a deep copy and every
 * save stores a deep copy, so callers can only persist changes through
 * {@link #save(TodoList)}.
 */
public final class InMemoryTodoListRepository implements TodoListRepository {
    private final Map<ListId, TodoList> listsById = new LinkedHashMap<>();

    @Override
    public Optional<TodoList> findById(ListId id) {
        Objects.requireNonNull(id, "id");
        TodoList stored = listsById.get(id);
        return stored == null ? Optional.empty() : Optional.of(stored.copy());
    }

    @Override
    public List<TodoList> findAllByOwner(UserId ownerId) {
        Objects.requireNonNull(ownerId, "ownerId");
        List<TodoList> result = new ArrayList<>();
        for (TodoList stored : listsById.values()) {
            if (stored.isOwnedBy(ownerId)) {
                result.add(stored.copy());
            }
        }
        return List.copyOf(result);
    }

    @Override
    public void save(TodoList list) {
        Objects.requireNonNull(list, "list");
        listsById.put(list.getId(), list.copy());
    }

    @Override
    public void deleteById(ListId id) {
        Objects.requireNonNull(id, "id");
        listsById.remove(id);
    }
}

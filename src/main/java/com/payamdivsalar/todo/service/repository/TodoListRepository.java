package com.payamdivsalar.todo.service.repository;

import com.payamdivsalar.todo.model.ListId;
import com.payamdivsalar.todo.model.TodoList;
import com.payamdivsalar.todo.model.UserId;
import java.util.List;
import java.util.Optional;

/**
 * Persistence port for {@link TodoList} aggregates. Tasks belong to their list
 * and are persisted only through their aggregate root.
 */
public interface TodoListRepository {
    /**
     * Finds a to-do list by its id and returns an isolated copy of the aggregate
     * and all of its tasks.
     *
     * @param id the non-null list id to look up
     * @return a deep copy of the stored list, or {@link Optional#empty()} when no
     *         list has this id; never {@code null}
     * @throws DataAccessException if the storage cannot be read; this is a data
     *                             access failure and must not be reported as an
     *                             empty result
     * @implSpec This method has no side effects. Mutating the returned copy does
     * not change persisted state until {@link #save(TodoList)} is called.
     */
    Optional<TodoList> findById(ListId id);

    /**
     * Finds all lists owned by the given user and returns isolated copies.
     *
     * @param ownerId the non-null id of the owning user
     * @return an unmodifiable list of deep copies of that user's lists, in the
     *         repository's insertion order; an empty list when the user owns no
     *         lists; never {@code null}
     * @throws DataAccessException if the storage cannot be read; this is a data
     *                             access failure and must not be reported as an
     *                             empty result
     * @implSpec This method has no side effects and never returns lists owned by
     * another user. Mutating a returned copy does not change persisted state
     * until {@link #save(TodoList)} is called.
     */
    List<TodoList> findAllByOwner(UserId ownerId);

    /**
     * Stores a to-do list aggregate, inserting it or replacing the list with the
     * same {@link ListId} together with all of its tasks.
     *
     * @param list the non-null aggregate to persist; a deep copy is stored so
     *             later changes to the caller's object do not leak into storage
     * @throws DataAccessException if the aggregate cannot be persisted; on
     *                             failure the previously stored aggregate (or
     *                             absence of one) must remain unchanged
     * @implSpec This method changes persisted state only when it returns
     * normally. Changes to a loaded copy persist only through this method.
     */
    void save(TodoList list);

    /**
     * Deletes the list with the given id, if it exists.
     *
     * @param id the non-null list id to remove
     * @throws DataAccessException if the deletion cannot be completed; on failure
     *                             the stored data must remain unchanged
     * @implSpec This method has no effect when no list has the given id. It
     * changes persisted state otherwise.
     */
    void deleteById(ListId id);
}

package com.payamdivsalar.todo.service.repository;

import com.payamdivsalar.todo.model.User;
import com.payamdivsalar.todo.model.Username;
import java.util.Optional;

/**
 * Persistence port for {@link User} accounts.
 */
public interface UserRepository {
    /**
     * Finds the account registered with the given username.
     *
     * @param username the trimmed, non-null username to look up; comparison is
     *                 exact and case-sensitive by {@link Username#equals(Object)}
     * @return the matching immutable {@link User}, or {@link Optional#empty()}
     *         when no account exists; never {@code null}
     * @throws DataAccessException if the storage cannot be read; this is a data
     *                             access failure and must not be reported as an
     *                             empty result
     * @implSpec This method has no side effects.
     */
    Optional<User> findByUsername(Username username);

    /**
     * Stores a user account, inserting a new user or replacing the account with
     * the same {@link com.payamdivsalar.todo.model.UserId}.
     *
     * @param user the non-null immutable user to persist; its id, username and
     *             password hash are stored
     * @throws DataAccessException if the account cannot be persisted; on failure
     *                             the repository must remain unchanged
     * @implSpec This method changes persisted state only when it returns
     * normally. Replacing an existing id is atomic from the caller's point of
     * view.
     */
    void save(User user);
}

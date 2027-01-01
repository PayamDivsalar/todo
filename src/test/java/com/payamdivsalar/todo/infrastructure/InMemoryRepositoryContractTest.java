package com.payamdivsalar.todo.infrastructure;

import com.payamdivsalar.todo.service.repository.RepositoryContract;
import com.payamdivsalar.todo.service.repository.TodoListRepository;
import com.payamdivsalar.todo.service.repository.UserRepository;

class InMemoryRepositoryContractTest extends RepositoryContract {
    @Override
    protected UserRepository createUserRepository() {
        return new InMemoryUserRepository();
    }

    @Override
    protected TodoListRepository createTodoListRepository() {
        return new InMemoryTodoListRepository();
    }
}

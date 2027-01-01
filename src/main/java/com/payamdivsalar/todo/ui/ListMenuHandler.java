package com.payamdivsalar.todo.ui;

import com.payamdivsalar.todo.model.ListSummary;
import com.payamdivsalar.todo.model.TodoList;
import com.payamdivsalar.todo.service.ListService;
import com.payamdivsalar.todo.service.Result;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** Console workflow for US4 (create list), US5 (view lists) and US6 (delete list). */
final class ListMenuHandler {
    private final ListService listService;
    private final ConsoleIO io;

    ListMenuHandler(ListService listService, ConsoleIO io) {
        if (listService == null || io == null) {
            throw new IllegalArgumentException("List service and console IO are required");
        }
        this.listService = listService;
        this.io = io;
    }

    void createList() {
        Optional<String> name = io.promptLine(Messages.PROMPT_LIST_NAME);
        if (name.isEmpty()) {
            return;
        }
        Result<TodoList> result = listService.createList(name.get());
        if (result.isSuccess()) {
            io.println(Messages.LIST_CREATED_PREFIX + result.value().getId().value());
        } else {
            io.printError(result.error());
        }
    }

    void viewLists() {
        Result<List<ListSummary>> result = listService.getLists();
        if (!result.isSuccess()) {
            io.printError(result.error());
            return;
        }
        List<ListSummary> summaries = result.value();
        if (summaries.isEmpty()) {
            io.println(Messages.NO_LISTS);
            return;
        }
        io.println(Messages.LISTS_HEADER);
        for (ListSummary summary : summaries) {
            io.println(String.format(Locale.ROOT, Messages.LIST_LINE_FORMAT,
                    summary.listId().value(),
                    summary.name().value(),
                    summary.pendingCount()));
        }
    }

    void deleteList() {
        Optional<Long> listId = io.readId(Messages.PROMPT_LIST_ID);
        if (listId.isEmpty()) {
            return;
        }
        Result<Void> result = listService.deleteList(listId.get());
        if (result.isSuccess()) {
            io.println(Messages.LIST_DELETED);
        } else {
            io.printError(result.error());
        }
    }
}

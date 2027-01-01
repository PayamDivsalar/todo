package com.payamdivsalar.todo.ui;

import com.payamdivsalar.todo.model.OverdueTask;
import com.payamdivsalar.todo.service.OverdueService;
import com.payamdivsalar.todo.service.Result;
import java.util.List;
import java.util.Locale;

/** Console workflow for US12 (view overdue tasks). */
final class OverdueMenuHandler {
    private final OverdueService overdueService;
    private final ConsoleIO io;

    OverdueMenuHandler(OverdueService overdueService, ConsoleIO io) {
        if (overdueService == null || io == null) {
            throw new IllegalArgumentException("Overdue service and console IO are required");
        }
        this.overdueService = overdueService;
        this.io = io;
    }

    void viewOverdue() {
        Result<List<OverdueTask>> result = overdueService.getOverdueTasks();
        if (!result.isSuccess()) {
            io.printError(result.error());
            return;
        }
        List<OverdueTask> overdue = result.value();
        if (overdue.isEmpty()) {
            io.println(Messages.NO_OVERDUE);
            return;
        }
        io.println(Messages.OVERDUE_HEADER);
        for (OverdueTask item : overdue) {
            io.println(String.format(Locale.ROOT, Messages.OVERDUE_LINE_FORMAT,
                    item.taskId().value(),
                    item.title().value(),
                    item.priority().label(),
                    item.dueDate().toString(),
                    item.status().label(),
                    item.listName().value()));
        }
    }
}

package com.payamdivsalar.todo.ui;

import com.payamdivsalar.todo.model.ListSummary;
import com.payamdivsalar.todo.model.OverdueTask;
import com.payamdivsalar.todo.model.Priority;
import com.payamdivsalar.todo.model.Task;
import com.payamdivsalar.todo.model.TaskStatus;
import com.payamdivsalar.todo.model.TodoList;
import com.payamdivsalar.todo.service.AuthService;
import com.payamdivsalar.todo.service.ErrorCode;
import com.payamdivsalar.todo.service.Result;
import com.payamdivsalar.todo.service.TodoService;
import java.io.PrintStream;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public final class ConsoleApp {
    private final AuthService auth;
    private final TodoService todo;
    private final InputReader input;
    private final PrintStream out;
    private boolean exitRequested;

    public ConsoleApp(AuthService auth, TodoService todo, InputReader input, PrintStream out) {
        if (auth == null || todo == null || input == null || out == null) {
            throw new IllegalArgumentException("Console dependencies are required");
        }
        this.auth = auth;
        this.todo = todo;
        this.input = input;
        this.out = out;
    }

    public void run() {
        boolean running = true;
        while (running && !exitRequested) {
            Optional<String> line;
            if (auth.currentUser().isPresent()) {
                printUserMenu();
                line = readLine();
                if (line.isEmpty()) {
                    break;
                }
                running = handleUserChoice(line.get().strip());
            } else {
                printGuestMenu();
                line = readLine();
                if (line.isEmpty()) {
                    break;
                }
                running = handleGuestChoice(line.get().strip());
            }
        }
        if (exitRequested) {
            out.println(Messages.END_OF_INPUT);
        } else {
            out.println(Messages.GOODBYE);
        }
    }

    private void printGuestMenu() {
        out.println(Messages.GUEST_MENU_TITLE);
        out.println(Messages.MENU_REGISTER);
        out.println(Messages.MENU_LOGIN);
        out.println(Messages.MENU_EXIT);
        out.println(Messages.MENU_PROMPT);
    }

    private void printUserMenu() {
        out.println(Messages.USER_MENU_TITLE);
        out.println(Messages.MENU_CREATE_LIST);
        out.println(Messages.MENU_VIEW_LISTS);
        out.println(Messages.MENU_DELETE_LIST);
        out.println(Messages.MENU_ADD_TASK);
        out.println(Messages.MENU_VIEW_TASKS);
        out.println(Messages.MENU_EDIT_TASK);
        out.println(Messages.MENU_CHANGE_STATUS);
        out.println(Messages.MENU_DELETE_TASK);
        out.println(Messages.MENU_OVERDUE);
        out.println(Messages.MENU_LOGOUT);
        out.println(Messages.MENU_EXIT);
        out.println(Messages.MENU_PROMPT);
    }

    private boolean handleGuestChoice(String choice) {
        switch (choice) {
            case "1" -> register();
            case "2" -> login();
            case "0" -> {
                return false;
            }
            default -> out.println(Messages.INVALID_MENU_CHOICE);
        }
        return true;
    }

    private boolean handleUserChoice(String choice) {
        switch (choice) {
            case "1" -> createList();
            case "2" -> viewLists();
            case "3" -> deleteList();
            case "4" -> addTask();
            case "5" -> viewTasks();
            case "6" -> editTask();
            case "7" -> changeStatus();
            case "8" -> deleteTask();
            case "9" -> viewOverdue();
            case "10" -> logout();
            case "0" -> {
                return false;
            }
            default -> out.println(Messages.INVALID_MENU_CHOICE);
        }
        return true;
    }

    private void register() {
        Optional<String> username = promptLine(Messages.PROMPT_USERNAME);
        if (username.isEmpty()) {
            return;
        }
        Optional<String> password = promptLine(Messages.PROMPT_PASSWORD);
        if (password.isEmpty()) {
            return;
        }
        Result<?> result = auth.register(username.get(), password.get());
        if (result.isSuccess()) {
            out.println(Messages.REGISTER_SUCCESS);
        } else {
            printError(result.error());
        }
    }

    private void login() {
        Optional<String> username = promptLine(Messages.PROMPT_USERNAME);
        if (username.isEmpty()) {
            return;
        }
        Optional<String> password = promptLine(Messages.PROMPT_PASSWORD);
        if (password.isEmpty()) {
            return;
        }
        Result<?> result = auth.login(username.get(), password.get());
        if (result.isSuccess()) {
            out.println(Messages.welcome(auth.currentUser().orElseThrow().getUsername().value()));
        } else {
            printError(result.error());
        }
    }

    private void logout() {
        auth.logout();
        out.println(Messages.LOGOUT_SUCCESS);
    }

    private void createList() {
        Optional<String> name = promptLine(Messages.PROMPT_LIST_NAME);
        if (name.isEmpty()) {
            return;
        }
        Result<TodoList> result = todo.createList(name.get());
        if (result.isSuccess()) {
            out.println(Messages.LIST_CREATED_PREFIX + result.value().getId().value());
        } else {
            printError(result.error());
        }
    }

    private void viewLists() {
        Result<List<ListSummary>> result = todo.getLists();
        if (!result.isSuccess()) {
            printError(result.error());
            return;
        }
        List<ListSummary> summaries = result.value();
        if (summaries.isEmpty()) {
            out.println(Messages.NO_LISTS);
            return;
        }
        out.println(Messages.LISTS_HEADER);
        for (ListSummary summary : summaries) {
            out.println(String.format(Locale.ROOT, Messages.LIST_LINE_FORMAT,
                    summary.listId().value(),
                    summary.name().value(),
                    summary.pendingCount()));
        }
    }

    private void deleteList() {
        Optional<Long> listId = readId(Messages.PROMPT_LIST_ID);
        if (listId.isEmpty()) {
            return;
        }
        Result<Void> result = todo.deleteList(listId.get());
        if (result.isSuccess()) {
            out.println(Messages.LIST_DELETED);
        } else {
            printError(result.error());
        }
    }

    private void addTask() {
        Optional<Long> listId = readId(Messages.PROMPT_LIST_ID);
        if (listId.isEmpty()) {
            return;
        }
        Optional<String> title = promptLine(Messages.PROMPT_TASK_TITLE);
        if (title.isEmpty()) {
            return;
        }
        Optional<String> priorityLine = promptLine(Messages.PROMPT_PRIORITY);
        if (priorityLine.isEmpty()) {
            return;
        }
        String priorityLabel = priorityLabel(priorityLine.get());
        if (priorityLabel == null) {
            out.println(Messages.INVALID_PRIORITY);
            return;
        }
        Optional<String> dueDate = promptLine(Messages.PROMPT_DUE_DATE);
        if (dueDate.isEmpty()) {
            return;
        }
        Result<Task> result = todo.addTask(listId.get(), title.get(), priorityLabel, dueDate.get());
        if (result.isSuccess()) {
            out.println(Messages.TASK_ADDED_PREFIX + result.value().getId().value());
        } else {
            printError(result.error());
        }
    }

    private void viewTasks() {
        Optional<Long> listId = readId(Messages.PROMPT_LIST_ID);
        if (listId.isEmpty()) {
            return;
        }
        Result<List<Task>> result = todo.getTasks(listId.get());
        if (!result.isSuccess()) {
            printError(result.error());
            return;
        }
        List<Task> tasks = result.value();
        if (tasks.isEmpty()) {
            out.println(Messages.NO_TASKS);
            return;
        }
        out.println(Messages.TASKS_HEADER);
        for (Task task : tasks) {
            String due = task.getDueDate().isPresent()
                    ? task.getDueDate().get().toString()
                    : Messages.NO_DUE_DATE;
            out.println(String.format(Locale.ROOT, Messages.TASK_LINE_FORMAT,
                    task.getId().value(),
                    task.getTitle().value(),
                    task.getPriority().label(),
                    due,
                    task.getStatus().label()));
        }
    }

    private void editTask() {
        Optional<Long> taskId = readId(Messages.PROMPT_TASK_ID);
        if (taskId.isEmpty()) {
            return;
        }
        Optional<String> title = promptLine(Messages.PROMPT_EDIT_TITLE);
        if (title.isEmpty()) {
            return;
        }
        Optional<String> priorityLine = promptLine(Messages.PROMPT_EDIT_PRIORITY);
        if (priorityLine.isEmpty()) {
            return;
        }
        String priorityInput;
        if (priorityLine.get().isBlank()) {
            priorityInput = "";
        } else {
            priorityInput = priorityLabel(priorityLine.get());
            if (priorityInput == null) {
                out.println(Messages.INVALID_PRIORITY);
                return;
            }
        }
        Optional<String> dueDate = promptLine(Messages.PROMPT_EDIT_DUE_DATE);
        if (dueDate.isEmpty()) {
            return;
        }
        Result<Task> result = todo.editTask(taskId.get(), title.get(), priorityInput, dueDate.get());
        if (result.isSuccess()) {
            out.println(Messages.TASK_EDITED);
        } else {
            printError(result.error());
        }
    }

    private void changeStatus() {
        Optional<Long> taskId = readId(Messages.PROMPT_TASK_ID);
        if (taskId.isEmpty()) {
            return;
        }
        Optional<String> statusLine = promptLine(Messages.PROMPT_NEW_STATUS);
        if (statusLine.isEmpty()) {
            return;
        }
        TaskStatus target = statusChoice(statusLine.get());
        if (target == null) {
            out.println(Messages.INVALID_STATUS);
            return;
        }
        Result<Task> result = todo.changeStatus(taskId.get(), target);
        if (result.isSuccess()) {
            out.println(Messages.STATUS_CHANGED);
        } else {
            printError(result.error());
        }
    }

    private void deleteTask() {
        Optional<Long> taskId = readId(Messages.PROMPT_TASK_ID);
        if (taskId.isEmpty()) {
            return;
        }
        Optional<String> confirmation = promptLine(Messages.PROMPT_CONFIRM_DELETE);
        if (confirmation.isEmpty()) {
            return;
        }
        String answer = confirmation.get().strip();
        boolean confirmed;
        if ("1".equals(answer)) {
            confirmed = true;
        } else if ("2".equals(answer)) {
            confirmed = false;
        } else {
            out.println(Messages.INVALID_CONFIRMATION);
            return;
        }
        Result<Boolean> result = todo.deleteTask(taskId.get(), confirmed);
        if (!result.isSuccess()) {
            printError(result.error());
            return;
        }
        out.println(result.value() ? Messages.TASK_DELETED : Messages.DELETION_CANCELLED);
    }

    private void viewOverdue() {
        Result<List<OverdueTask>> result = todo.getOverdueTasks();
        if (!result.isSuccess()) {
            printError(result.error());
            return;
        }
        List<OverdueTask> overdue = result.value();
        if (overdue.isEmpty()) {
            out.println(Messages.NO_OVERDUE);
            return;
        }
        out.println(Messages.OVERDUE_HEADER);
        for (OverdueTask item : overdue) {
            out.println(String.format(Locale.ROOT, Messages.OVERDUE_LINE_FORMAT,
                    item.taskId().value(),
                    item.title().value(),
                    item.priority().label(),
                    item.dueDate().toString(),
                    item.status().label(),
                    item.listName().value()));
        }
    }

    private String priorityLabel(String input) {
        return switch (input.strip()) {
            case "1" -> Priority.LOW.label();
            case "2" -> Priority.MEDIUM.label();
            case "3" -> Priority.HIGH.label();
            default -> null;
        };
    }

    private TaskStatus statusChoice(String input) {
        return switch (input.strip()) {
            case "1" -> TaskStatus.PENDING;
            case "2" -> TaskStatus.DONE;
            default -> null;
        };
    }

    private Optional<Long> readId(String prompt) {
        Optional<String> line = promptLine(prompt);
        if (line.isEmpty()) {
            return Optional.empty();
        }
        try {
            return Optional.of(Long.parseLong(line.get().strip()));
        } catch (NumberFormatException ex) {
            out.println(Messages.INVALID_ID);
            return Optional.empty();
        }
    }

    private Optional<String> promptLine(String prompt) {
        out.println(prompt);
        return readLine();
    }

    private Optional<String> readLine() {
        Optional<String> line = input.readLine();
        if (line.isEmpty()) {
            exitRequested = true;
        }
        return line;
    }

    private void printError(ErrorCode error) {
        switch (error) {
            case REQUIRED_FIELD -> out.println(Messages.REQUIRED_FIELD);
            case USERNAME_TAKEN -> out.println(Messages.USERNAME_TAKEN);
            case PASSWORD_TOO_SHORT -> out.println(Messages.PASSWORD_TOO_SHORT);
            case INVALID_CREDENTIALS -> out.println(Messages.LOGIN_FAILED);
            case NOT_LOGGED_IN -> out.println(Messages.LOGIN_REQUIRED);
            case INVALID_LIST_NAME -> out.println(Messages.INVALID_LIST_NAME);
            case LIST_NAME_TAKEN -> out.println(Messages.LIST_NAME_TAKEN);
            case NOT_FOUND -> out.println(Messages.NOT_FOUND);
            case LIST_NOT_EMPTY -> out.println(Messages.LIST_NOT_EMPTY);
            case INVALID_TITLE -> out.println(Messages.INVALID_TITLE);
            case INVALID_PRIORITY -> out.println(Messages.INVALID_PRIORITY);
            case INVALID_DUE_DATE -> out.println(Messages.INVALID_DUE_DATE);
            case TASK_DONE -> out.println(Messages.TASK_DONE);
            case SAME_STATUS -> out.println(Messages.SAME_STATUS);
            case INVALID_STATUS -> out.println(Messages.INVALID_STATUS);
            case DATA_ACCESS_ERROR -> out.println(Messages.DATA_ACCESS_ERROR);
        }
    }
}

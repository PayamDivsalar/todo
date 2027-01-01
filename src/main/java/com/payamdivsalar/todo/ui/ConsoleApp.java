package com.payamdivsalar.todo.ui;

import com.payamdivsalar.todo.service.AuthService;
import com.payamdivsalar.todo.service.ListService;
import com.payamdivsalar.todo.service.OverdueService;
import com.payamdivsalar.todo.service.TaskService;
import java.io.PrintStream;
import java.util.Optional;

/**
 * Presentation entry point. It only renders menus, routes the selected option
 * to the matching menu handler, and prints the closing message.
 */
public final class ConsoleApp {
    private final AuthService auth;
    private final AuthMenuHandler authMenu;
    private final ListMenuHandler listMenu;
    private final TaskMenuHandler taskMenu;
    private final OverdueMenuHandler overdueMenu;
    private final ConsoleIO io;

    public ConsoleApp(
            AuthService auth,
            ListService listService,
            TaskService taskService,
            OverdueService overdueService,
            InputReader input,
            PrintStream out) {
        if (auth == null || listService == null || taskService == null
                || overdueService == null || input == null || out == null) {
            throw new IllegalArgumentException("Console dependencies are required");
        }
        this.auth = auth;
        this.io = new ConsoleIO(input, out);
        this.authMenu = new AuthMenuHandler(auth, io);
        this.listMenu = new ListMenuHandler(listService, io);
        this.taskMenu = new TaskMenuHandler(taskService, io);
        this.overdueMenu = new OverdueMenuHandler(overdueService, io);
    }

    public void run() {
        boolean running = true;
        while (running && !io.isExitRequested()) {
            Optional<String> line;
            if (auth.currentUser().isPresent()) {
                printUserMenu();
                line = io.readLine();
                if (line.isEmpty()) {
                    break;
                }
                running = handleUserChoice(line.get().strip());
            } else {
                printGuestMenu();
                line = io.readLine();
                if (line.isEmpty()) {
                    break;
                }
                running = handleGuestChoice(line.get().strip());
            }
        }
        if (io.isExitRequested()) {
            io.println(Messages.END_OF_INPUT);
        } else {
            io.println(Messages.GOODBYE);
        }
    }

    private void printGuestMenu() {
        io.println(Messages.GUEST_MENU_TITLE);
        io.println(Messages.MENU_REGISTER);
        io.println(Messages.MENU_LOGIN);
        io.println(Messages.MENU_EXIT);
        io.println(Messages.MENU_PROMPT);
    }

    private void printUserMenu() {
        io.println(Messages.USER_MENU_TITLE);
        io.println(Messages.MENU_CREATE_LIST);
        io.println(Messages.MENU_VIEW_LISTS);
        io.println(Messages.MENU_DELETE_LIST);
        io.println(Messages.MENU_ADD_TASK);
        io.println(Messages.MENU_VIEW_TASKS);
        io.println(Messages.MENU_EDIT_TASK);
        io.println(Messages.MENU_CHANGE_STATUS);
        io.println(Messages.MENU_DELETE_TASK);
        io.println(Messages.MENU_OVERDUE);
        io.println(Messages.MENU_LOGOUT);
        io.println(Messages.MENU_EXIT);
        io.println(Messages.MENU_PROMPT);
    }

    private boolean handleGuestChoice(String choice) {
        switch (choice) {
            case "1" -> authMenu.register();
            case "2" -> authMenu.login();
            case "0" -> {
                return false;
            }
            default -> io.println(Messages.INVALID_MENU_CHOICE);
        }
        return true;
    }

    private boolean handleUserChoice(String choice) {
        switch (choice) {
            case "1" -> listMenu.createList();
            case "2" -> listMenu.viewLists();
            case "3" -> listMenu.deleteList();
            case "4" -> taskMenu.addTask();
            case "5" -> taskMenu.viewTasks();
            case "6" -> taskMenu.editTask();
            case "7" -> taskMenu.changeStatus();
            case "8" -> taskMenu.deleteTask();
            case "9" -> overdueMenu.viewOverdue();
            case "10" -> authMenu.logout();
            case "0" -> {
                return false;
            }
            default -> io.println(Messages.INVALID_MENU_CHOICE);
        }
        return true;
    }
}

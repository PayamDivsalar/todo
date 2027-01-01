package com.payamdivsalar.todo.ui;

import com.payamdivsalar.todo.model.Priority;
import com.payamdivsalar.todo.model.TaskStatus;
import com.payamdivsalar.todo.service.ErrorCode;
import java.io.PrintStream;
import java.util.Optional;

/**
 * Console input/output helper shared by the menu handlers. It prints prompts
 * and messages, parses ids and menu values, and remembers whether input ended.
 */
final class ConsoleIO {
    private final InputReader input;
    private final PrintStream out;
    private boolean exitRequested;

    ConsoleIO(InputReader input, PrintStream out) {
        if (input == null || out == null) {
            throw new IllegalArgumentException("Console input and output are required");
        }
        this.input = input;
        this.out = out;
    }

    void println(String line) {
        out.println(line);
    }

    Optional<String> promptLine(String prompt) {
        out.println(prompt);
        return readLine();
    }

    Optional<String> readLine() {
        Optional<String> line = input.readLine();
        if (line.isEmpty()) {
            exitRequested = true;
        }
        return line;
    }

    Optional<Long> readId(String prompt) {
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

    String priorityLabel(String input) {
        return switch (input.strip()) {
            case "1" -> Priority.LOW.label();
            case "2" -> Priority.MEDIUM.label();
            case "3" -> Priority.HIGH.label();
            default -> null;
        };
    }

    TaskStatus statusChoice(String input) {
        return switch (input.strip()) {
            case "1" -> TaskStatus.PENDING;
            case "2" -> TaskStatus.DONE;
            default -> null;
        };
    }

    void printError(ErrorCode error) {
        out.println(Messages.forError(error));
    }

    boolean isExitRequested() {
        return exitRequested;
    }
}

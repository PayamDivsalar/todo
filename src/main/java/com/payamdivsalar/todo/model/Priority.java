package com.payamdivsalar.todo.model;

public enum Priority {
    LOW("کم"),
    MEDIUM("متوسط"),
    HIGH("زیاد");

    private final String label;

    Priority(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static Priority parse(String text) {
        if (text == null) {
            throw new IllegalArgumentException("Priority is required");
        }
        String trimmed = text.strip();
        for (Priority priority : values()) {
            if (priority.label.equals(trimmed)) {
                return priority;
            }
        }
        throw new IllegalArgumentException("Priority must be Low, Medium or High");
    }
}

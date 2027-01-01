package com.payamdivsalar.todo.ui;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

public final class InputReader {
    private final BufferedReader reader;
    private boolean eof;

    public InputReader(InputStream input) {
        if (input == null) {
            throw new IllegalArgumentException("Input stream is required");
        }
        this.reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8));
    }

    public Optional<String> readLine() {
        if (eof) {
            return Optional.empty();
        }
        try {
            String line = reader.readLine();
            if (line == null) {
                eof = true;
                return Optional.empty();
            }
            return Optional.of(line);
        } catch (IOException ex) {
            eof = true;
            return Optional.empty();
        }
    }
}

package com.payamdivsalar.todo.model;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.payamdivsalar.todo.infrastructure.Pbkdf2PasswordHasher;
import org.junit.jupiter.api.Test;

class PasswordHasherTest {
    private final PasswordHasher hasher = new Pbkdf2PasswordHasher(1_000);

    @Test
    void hashesAreSaltedAndDoNotContainTheRawPassword() {
        PasswordHash first = hasher.hash("secret123");
        PasswordHash second = hasher.hash("secret123");

        assertNotEquals(first, second);
        assertNotEquals("secret123", first.value());
        assertFalse(first.value().contains("secret123"));
        assertTrue(first.value().startsWith("pbkdf2-sha256$1000$"));
        assertNotEquals(first.value().split("\\$")[2], second.value().split("\\$")[2]);
    }

    @Test
    void matchesOnlyTheCorrectPassword() {
        PasswordHash hash = hasher.hash("secret123");

        assertTrue(hasher.matches("secret123", hash));
        assertFalse(hasher.matches("secret124", hash));
        assertFalse(hasher.matches("", hash));
        assertFalse(hasher.matches(null, hash));
    }

    @Test
    void malformedOrForeignHashesDoNotMatch() {
        assertFalse(hasher.matches("secret123", null));
        assertFalse(hasher.matches("secret123", PasswordHash.of("plain-text")));
        assertFalse(hasher.matches("secret123", PasswordHash.of("pbkdf2-sha256$x$bad$bad")));
        assertFalse(hasher.matches("secret123", PasswordHash.of("pbkdf2-sha256$1000$bad$bad")));
        assertFalse(hasher.matches("secret123", PasswordHash.of("other$1000$c2FsdA==$aGFzaA==")));
    }

    @Test
    void defaultHasherUsesPBKDF2WithHmacSHA256AndRejectsInvalidIterations() {
        PasswordHasher defaultHasher = new Pbkdf2PasswordHasher();
        PasswordHash hash = defaultHasher.hash("secret123");

        assertTrue(hash.value().startsWith("pbkdf2-sha256$65536$"));
        assertTrue(defaultHasher.matches("secret123", hash));
        assertThrows(IllegalArgumentException.class, () -> new Pbkdf2PasswordHasher(0));
    }

    @Test
    void nullPasswordIsRejectedWhenHashing() {
        assertThrows(IllegalArgumentException.class, () -> hasher.hash(null));
    }
}

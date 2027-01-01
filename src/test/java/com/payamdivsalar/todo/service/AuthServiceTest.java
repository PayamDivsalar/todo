package com.payamdivsalar.todo.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.payamdivsalar.todo.model.PasswordHash;
import com.payamdivsalar.todo.model.PasswordHasher;
import com.payamdivsalar.todo.infrastructure.InMemoryUserRepository;
import com.payamdivsalar.todo.infrastructure.Pbkdf2PasswordHasher;
import com.payamdivsalar.todo.model.User;
import com.payamdivsalar.todo.model.Username;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AuthServiceTest {
    private Session session;
    private PasswordHasher hasher;
    private AuthService auth;

    @BeforeEach
    void setUp() {
        session = new Session();
        hasher = new Pbkdf2PasswordHasher(1_000);
        auth = new AuthService(new InMemoryUserRepository(), hasher, session);
    }

    @Test
    void registrationTrimsUsernameAndCreatesAccountWithoutLoggingIn() {
        Result<User> result = auth.register("  payam  ", "secret123");

        assertTrue(result.isSuccess());
        assertEquals(Username.of("payam"), result.value().getUsername());
        assertFalse(session.isLoggedIn());
        assertTrue(auth.currentUser().isEmpty());
        assertTrue(auth.login("payam", "secret123").isSuccess());
    }

    @Test
    void registrationRequiresBothFields() {
        assertEquals(ErrorCode.REQUIRED_FIELD, auth.register("", "secret123").error());
        assertEquals(ErrorCode.REQUIRED_FIELD, auth.register("   ", "secret123").error());
        assertEquals(ErrorCode.REQUIRED_FIELD, auth.register(null, "secret123").error());
        assertEquals(ErrorCode.REQUIRED_FIELD, auth.register("payam", "").error());
        assertEquals(ErrorCode.REQUIRED_FIELD, auth.register("payam", "   ").error());
        assertEquals(ErrorCode.REQUIRED_FIELD, auth.register("payam", null).error());
        assertEquals(ErrorCode.INVALID_CREDENTIALS, auth.login("payam", "secret123").error());
    }

    @Test
    void registrationRejectsPasswordShorterThanEightCharacters() {
        assertEquals(ErrorCode.PASSWORD_TOO_SHORT, auth.register("payam", "1234567").error());
        assertEquals(ErrorCode.INVALID_CREDENTIALS, auth.login("payam", "1234567").error());

        assertTrue(auth.register("payam", "12345678").isSuccess());
        assertTrue(auth.login("payam", "12345678").isSuccess());
    }

    @Test
    void registrationRejectsDuplicateUsernameAfterTrim() {
        assertTrue(auth.register("payam", "secret123").isSuccess());

        assertEquals(ErrorCode.USERNAME_TAKEN, auth.register("  payam  ", "another-pass").error());
        assertTrue(auth.login("payam", "secret123").isSuccess());

        assertFalse(auth.login("payam", "another-pass").isSuccess());
    }

    @Test
    void usernameComparisonIsCaseSensitive() {
        assertTrue(auth.register("payam", "secret123").isSuccess());
        assertTrue(auth.register("Payam", "secret123").isSuccess());
        assertTrue(auth.login("Payam", "secret123").isSuccess());
        assertTrue(auth.login("payam", "secret123").isSuccess());
    }

    @Test
    void registrationStoresOnlyAHasherProducedHash() {
        RecordingHasher recording = new RecordingHasher();
        AuthService recordedAuth = new AuthService(new InMemoryUserRepository(), recording, session);

        assertTrue(recordedAuth.register("payam", "secret123").isSuccess());
        assertEquals(List.of("secret123"), recording.hashedPasswords);
        assertTrue(recordedAuth.login("payam", "secret123").isSuccess());
        assertEquals(1, recording.matchCalls);
        assertFalse(recordedAuth.login("payam", "wrong-pass").isSuccess());
        assertEquals(2, recording.matchCalls);
    }

    @Test
    void loginSucceedsAndStartsSessionForCorrectCredentials() {
        auth.register("  payam  ", "secret123");

        Result<User> result = auth.login("  payam  ", "secret123");

        assertTrue(result.isSuccess());
        assertTrue(session.isLoggedIn());
        assertEquals(Username.of("payam"), result.value().getUsername());
        assertTrue(auth.currentUser().isPresent());
        assertEquals(result.value().getId(), auth.currentUser().get().getId());
    }

    @Test
    void loginFailureShowsSameErrorForUnknownUserAndWrongPasswordAndStaysGuest() {
        auth.register("payam", "secret123");

        assertEquals(ErrorCode.INVALID_CREDENTIALS, auth.login("unknown", "secret123").error());
        assertEquals(ErrorCode.INVALID_CREDENTIALS, auth.login("payam", "wrong-pass").error());
        assertEquals(ErrorCode.INVALID_CREDENTIALS, auth.login("", "secret123").error());
        assertEquals(ErrorCode.INVALID_CREDENTIALS, auth.login("payam", "").error());
        assertFalse(session.isLoggedIn());
        assertTrue(auth.currentUser().isEmpty());
    }

    @Test
    void logoutEndsTheSessionAndRequiresLoginAgain() {
        auth.register("payam", "secret123");
        auth.login("payam", "secret123");
        assertTrue(session.isLoggedIn());

        auth.logout();

        assertFalse(session.isLoggedIn());
        assertTrue(auth.currentUser().isEmpty());
        assertFalse(auth.login("payam", "wrong-pass").isSuccess());
        assertFalse(session.isLoggedIn());
        assertTrue(auth.login("payam", "secret123").isSuccess());
    }

    private static final class RecordingHasher implements PasswordHasher {
        private final PasswordHasher delegate = new Pbkdf2PasswordHasher(1_000);
        private final List<String> hashedPasswords = new ArrayList<>();
        private int matchCalls;

        @Override
        public PasswordHash hash(String rawPassword) {
            hashedPasswords.add(rawPassword);
            return delegate.hash(rawPassword);
        }

        @Override
        public boolean matches(String rawPassword, PasswordHash hash) {
            matchCalls++;
            return delegate.matches(rawPassword, hash);
        }
    }
}

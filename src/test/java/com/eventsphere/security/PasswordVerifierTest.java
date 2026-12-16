package com.eventsphere.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PasswordVerifierTest {

    @Test
    void hashAndVerifyRoundTrip() {
        String hash = PasswordVerifier.hash("StrongPass123!");
        assertNotNull(hash);
        assertTrue(hash.startsWith("$2a$") || hash.startsWith("$2b$"));
        assertTrue(PasswordVerifier.verify("StrongPass123!", hash));
        assertFalse(PasswordVerifier.verify("WrongPass", hash));
    }

    @Test
    void verifyHandlesNullAndBlankInputsSafely() {
        String hash = PasswordVerifier.hash("secret123");
        assertFalse(PasswordVerifier.verify(null, hash));
        assertFalse(PasswordVerifier.verify("secret123", null));
        assertFalse(PasswordVerifier.verify("secret123", ""));
    }
}

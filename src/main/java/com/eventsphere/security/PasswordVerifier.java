package com.eventsphere.security;

import at.favre.lib.crypto.bcrypt.BCrypt;

public final class PasswordVerifier {
    private static final int BCRYPT_COST = 12;

    private PasswordVerifier() {
    }

    public static String hash(String plainPassword) {
        if (plainPassword == null || plainPassword.isBlank()) {
            throw new IllegalArgumentException("Password cannot be blank");
        }
        return BCrypt.withDefaults().hashToString(BCRYPT_COST, plainPassword.toCharArray());
    }

    public static boolean verify(String plainPassword, String storedHash) {
        if (plainPassword == null || storedHash == null || storedHash.isBlank()) {
            return false;
        }
        return BCrypt.verifyer().verify(plainPassword.toCharArray(), storedHash).verified;
    }
}

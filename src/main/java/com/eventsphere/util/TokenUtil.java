package com.eventsphere.util;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.UUID;

public final class TokenUtil {
    private static final SecureRandom RANDOM = new SecureRandom();

    private TokenUtil() {
    }

    public static String generateToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public static String generateInvoiceNumber() {
        String shortId = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return "INV-" + shortId;
    }
}

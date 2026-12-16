package com.eventsphere.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TokenUtilTest {

    @Test
    void generatesUniqueTokensAndInvoiceNumbers() {
        String t1 = TokenUtil.generateToken();
        String t2 = TokenUtil.generateToken();
        assertNotNull(t1);
        assertTrue(t1.length() >= 40);
        assertNotEquals(t1, t2);

        String inv = TokenUtil.generateInvoiceNumber();
        assertTrue(inv.startsWith("INV-"));
        assertEquals(12, inv.length());
    }
}

package com.eventsphere.util;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class FormatUtilTest {

    @Test
    void formatsCurrencyDateAndHourRange() {
        assertEquals("₹0.00", FormatUtil.currency(null));
        assertEquals("₹1,250.50", FormatUtil.currency(new BigDecimal("1250.50")));
        assertEquals("2026-12-09", FormatUtil.date(LocalDate.of(2026, 12, 9)));
        assertEquals("", FormatUtil.date(null));
        assertEquals("2026-12-09 14:30", FormatUtil.dateTime(LocalDateTime.of(2026, 12, 9, 14, 30)));
        assertEquals("09:00 - 17:00", FormatUtil.hourRange(9, 17));
    }
}

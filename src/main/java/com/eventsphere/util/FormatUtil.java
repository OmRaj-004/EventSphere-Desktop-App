package com.eventsphere.util;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class FormatUtil {
    private static final NumberFormat CURRENCY = NumberFormat.getCurrencyInstance(Locale.of("en", "IN"));
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private FormatUtil() {
    }

    public static String currency(BigDecimal amount) {
        return amount == null ? "₹0.00" : CURRENCY.format(amount);
    }

    public static String date(LocalDate date) {
        return date == null ? "" : DATE_FMT.format(date);
    }

    public static String dateTime(LocalDateTime dt) {
        return dt == null ? "" : DATETIME_FMT.format(dt);
    }

    public static String hourRange(int startHour, int endHour) {
        return String.format("%02d:00 - %02d:00", startHour, endHour);
    }
}

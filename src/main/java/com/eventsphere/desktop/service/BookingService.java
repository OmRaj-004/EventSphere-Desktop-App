package com.eventsphere.desktop.service;

import com.eventsphere.model.PromoCode;
import com.eventsphere.model.Venue;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

public class BookingService {

    public record BookingQuote(int hours, BigDecimal subtotal, BigDecimal discount, BigDecimal total) {
    }

    public BookingQuote calculateQuote(BigDecimal hourlyRate, int startHour, int endHour, PromoCode promo) {
        if (hourlyRate == null || hourlyRate.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Hourly rate must be non-negative.");
        }
        int hours = Math.max(1, endHour - startHour);
        BigDecimal subtotal = hourlyRate.multiply(BigDecimal.valueOf(hours)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal discount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        if (promo != null && promo.getDiscountPercent() != null && promo.getDiscountPercent().compareTo(BigDecimal.ZERO) > 0) {
            discount = subtotal.multiply(promo.getDiscountPercent())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        }
        BigDecimal total = subtotal.subtract(discount).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        return new BookingQuote(hours, subtotal, discount, total);
    }

    public String validateBookingInput(Venue venue, LocalDate date, int startHour, int endHour, int guestCount, String title) {
        if (venue == null || date == null || title == null || title.isBlank()) {
            return "Please select a venue, date, and event title.";
        }
        if (date.isBefore(LocalDate.now())) {
            return "Event date cannot be in the past.";
        }
        if (startHour < 0 || startHour > 23 || endHour < 1 || endHour > 24 || endHour <= startHour) {
            return "End hour must be after start hour (0-24).";
        }
        if (guestCount < 1) {
            return "Guest count must be at least 1.";
        }
        if (guestCount > venue.getMaxCapacity()) {
            return "Guest count exceeds venue capacity (" + venue.getMaxCapacity() + ").";
        }
        return null;
    }
}

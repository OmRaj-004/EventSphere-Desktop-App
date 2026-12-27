package com.eventsphere.dao;

import com.eventsphere.model.*;
import com.eventsphere.util.DBUtil;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class BookingTransactionIntegrationTest {

    @Test
    void atomicBookingPreventsOverlapAndPromoOveruse() throws Exception {
        Assumptions.assumeTrue(DBUtil.testConnection(), "PostgreSQL not configured; skipping integration test");

        UserDAO userDAO = new UserDAO();
        VenueDAO venueDAO = new VenueDAO();
        PromoDAO promoDAO = new PromoDAO();
        BookingDAO bookingDAO = new BookingDAO();

        String suffix = UUID.randomUUID().toString().substring(0, 6);
        User customer = null;
        Venue venue = null;
        PromoCode promo = null;
        Booking createdBooking = null;

        try {
            customer = userDAO.registerCustomer("it_" + suffix, "it_" + suffix + "@eventsphere.local",
                    "Integration Tester", null, "TestPass@123");

            venue = new Venue();
            venue.setName("IT Venue " + suffix);
            venue.setEventType("Conference");
            venue.setLocation("Pune");
            venue.setMaxCapacity(100);
            venue.setHourlyRate(new BigDecimal("1000.00"));
            venue.setActive(true);
            venueDAO.insert(venue);

            promo = new PromoCode();
            promo.setCode("IT" + suffix.toUpperCase());
            promo.setDiscountPercent(new BigDecimal("10"));
            promo.setMaxUses(1);
            promo.setActive(true);
            promoDAO.insert(promo);

            LocalDate date = LocalDate.now().plusDays(5);

            Booking b1 = new Booking();
            b1.setCustomerId(customer.getId());
            b1.setVenueId(venue.getId());
            b1.setEventTitle("IT Event 1");
            b1.setEventDate(date);
            b1.setStartHour(10);
            b1.setEndHour(13);
            b1.setGuestCount(40);
            BookingDAO.BookingCreationResult res = bookingDAO.createBookingWithBillAtomic(b1, promo.getCode());
            createdBooking = res.booking();

            assertTrue(createdBooking.getId() > 0);
            assertEquals("ISSUED", res.bill().getPaymentStatus());
            assertEquals(new BigDecimal("2700.00"), res.bill().getTotalAmount());

            // Overlapping time slot must fail
            Booking overlap = new Booking();
            overlap.setCustomerId(customer.getId());
            overlap.setVenueId(venue.getId());
            overlap.setEventTitle("IT Overlap");
            overlap.setEventDate(date);
            overlap.setStartHour(11);
            overlap.setEndHour(14);
            overlap.setGuestCount(20);
            assertThrows(IllegalStateException.class,
                    () -> bookingDAO.createBookingWithBillAtomic(overlap, null));

            // Non-overlapping slot with exhausted promo (max_uses=1) must fail
            Booking exhaustedPromo = new Booking();
            exhaustedPromo.setCustomerId(customer.getId());
            exhaustedPromo.setVenueId(venue.getId());
            exhaustedPromo.setEventTitle("IT Exhausted Promo");
            exhaustedPromo.setEventDate(date);
            exhaustedPromo.setStartHour(15);
            exhaustedPromo.setEndHour(17);
            exhaustedPromo.setGuestCount(20);
            final String promoCode = promo.getCode();
            assertThrows(IllegalStateException.class,
                    () -> bookingDAO.createBookingWithBillAtomic(exhaustedPromo, promoCode));
        } finally {
            try (Connection conn = DBUtil.getConnection()) {
                if (createdBooking != null) {
                    try (PreparedStatement ps = conn.prepareStatement("DELETE FROM events WHERE venue_id = ?")) {
                        ps.setInt(1, venue.getId());
                        ps.executeUpdate();
                    }
                }
                if (promo != null && promo.getId() > 0) {
                    try (PreparedStatement ps = conn.prepareStatement("DELETE FROM promocodes WHERE id = ?")) {
                        ps.setInt(1, promo.getId());
                        ps.executeUpdate();
                    }
                }
                if (venue != null && venue.getId() > 0) {
                    try (PreparedStatement ps = conn.prepareStatement("DELETE FROM venues WHERE id = ?")) {
                        ps.setInt(1, venue.getId());
                        ps.executeUpdate();
                    }
                }
                if (customer != null && customer.getId() > 0) {
                    try (PreparedStatement ps = conn.prepareStatement("DELETE FROM customer_users WHERE id = ?")) {
                        ps.setInt(1, customer.getId());
                        ps.executeUpdate();
                    }
                }
            } catch (Exception ignored) {
            }
        }
    }
}

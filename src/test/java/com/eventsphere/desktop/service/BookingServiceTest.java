package com.eventsphere.desktop.service;

import com.eventsphere.model.PromoCode;
import com.eventsphere.model.Venue;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class BookingServiceTest {

    private final BookingService service = new BookingService();

    @Test
    void calculateQuoteWithoutPromo() {
        BookingService.BookingQuote quote = service.calculateQuote(new BigDecimal("1500.00"), 10, 14, null);
        assertEquals(4, quote.hours());
        assertEquals(new BigDecimal("6000.00"), quote.subtotal());
        assertEquals(new BigDecimal("0.00"), quote.discount());
        assertEquals(new BigDecimal("6000.00"), quote.total());
    }

    @Test
    void calculateQuoteWithPromo() {
        PromoCode promo = new PromoCode();
        promo.setDiscountPercent(new BigDecimal("15"));
        BookingService.BookingQuote quote = service.calculateQuote(new BigDecimal("2000.00"), 9, 12, promo);
        assertEquals(3, quote.hours());
        assertEquals(new BigDecimal("6000.00"), quote.subtotal());
        assertEquals(new BigDecimal("900.00"), quote.discount());
        assertEquals(new BigDecimal("5100.00"), quote.total());
    }

    @Test
    void calculateQuoteRejectsNegativeRate() {
        assertThrows(IllegalArgumentException.class,
                () -> service.calculateQuote(new BigDecimal("-10"), 10, 12, null));
    }

    @Test
    void validateBookingInputEnforcesConstraints() {
        Venue v = new Venue();
        v.setMaxCapacity(100);

        assertNotNull(service.validateBookingInput(null, LocalDate.now().plusDays(1), 10, 12, 50, "Test"));
        assertNotNull(service.validateBookingInput(v, LocalDate.now().minusDays(1), 10, 12, 50, "Test"));
        assertNotNull(service.validateBookingInput(v, LocalDate.now().plusDays(1), 14, 12, 50, "Test"));
        assertNotNull(service.validateBookingInput(v, LocalDate.now().plusDays(1), 10, 12, 150, "Test"));
        assertNull(service.validateBookingInput(v, LocalDate.now().plusDays(1), 10, 12, 80, "Annual Gala"));
    }
}

package com.eventsphere.desktop.service;

import com.eventsphere.model.Booking;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CsvExportServiceTest {

    @Test
    void exportsBookingsCsvWithHeaderAndEscaping(@TempDir Path tempDir) throws Exception {
        Booking b = new Booking();
        b.setId(42);
        b.setEventTitle("Tech, Summit");
        b.setVenueName("Grand Hall");
        b.setCustomerName("Alice");
        b.setEventDate(LocalDate.of(2026, 12, 15));
        b.setStartHour(10);
        b.setEndHour(14);
        b.setGuestCount(120);
        b.setTotalAmount(new BigDecimal("800.00"));
        b.setStatus("CONFIRMED");

        File out = tempDir.resolve("bookings.csv").toFile();
        new CsvExportService().exportBookingsCsv(List.of(b), out);

        List<String> lines = Files.readAllLines(out.toPath());
        assertEquals(2, lines.size());
        assertEquals("ID,EventTitle,Venue,Customer,Date,TimeSlot,Guests,PromoCode,TotalAmount,Status", lines.get(0));
        assertTrue(lines.get(1).contains("\"Tech, Summit\""));
        assertTrue(lines.get(1).contains("CONFIRMED"));
    }
}

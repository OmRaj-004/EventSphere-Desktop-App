package com.eventsphere.desktop.service;

import com.eventsphere.model.Bill;
import com.eventsphere.model.Booking;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PdfInvoiceServiceTest {

    @Test
    void exportsValidPdfInvoiceAndBookingsReport(@TempDir Path tempDir) throws Exception {
        PdfInvoiceService service = new PdfInvoiceService();

        Bill bill = new Bill();
        bill.setInvoiceNumber("INV-TEST1234");
        bill.setCustomerName("Alice");
        bill.setVenueName("Grand Hall");
        bill.setSubtotal(new BigDecimal("500.00"));
        bill.setDiscountAmount(new BigDecimal("50.00"));
        bill.setTaxAmount(BigDecimal.ZERO);
        bill.setTotalAmount(new BigDecimal("450.00"));
        bill.setPaymentStatus("PAID");
        bill.setIssuedAt(LocalDateTime.of(2026, 12, 9, 12, 0));

        File invoiceFile = tempDir.resolve("invoice.pdf").toFile();
        service.exportBillPdf(bill, invoiceFile);
        byte[] invBytes = Files.readAllBytes(invoiceFile.toPath());
        assertTrue(invBytes.length > 500);
        assertEquals("%PDF", new String(invBytes, 0, 4, StandardCharsets.US_ASCII));

        Booking b = new Booking();
        b.setId(1);
        b.setEventTitle("Annual Gala");
        b.setVenueName("Grand Hall");
        b.setCustomerName("Alice");
        b.setEventDate(LocalDate.of(2026, 12, 20));
        b.setTotalAmount(new BigDecimal("450.00"));
        b.setStatus("CONFIRMED");

        File reportFile = tempDir.resolve("report.pdf").toFile();
        service.exportBookingsReport(List.of(b), reportFile);
        byte[] repBytes = Files.readAllBytes(reportFile.toPath());
        assertTrue(repBytes.length > 500);
        assertEquals("%PDF", new String(repBytes, 0, 4, StandardCharsets.US_ASCII));
    }
}

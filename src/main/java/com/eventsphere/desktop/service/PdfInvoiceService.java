package com.eventsphere.desktop.service;

import com.eventsphere.model.Bill;
import com.eventsphere.model.Booking;
import com.eventsphere.util.FormatUtil;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import java.awt.Color;
import java.awt.Desktop;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.file.Path;
import java.util.List;

public class PdfInvoiceService {

    public File exportBillPdf(Bill bill, File targetFile) throws Exception {
        Document document = new Document(PageSize.A4, 40, 40, 40, 40);
        PdfWriter.getInstance(document, new FileOutputStream(targetFile));
        document.open();

        Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 20, new Color(30, 41, 59));
        Font subFont = FontFactory.getFont(FontFactory.HELVETICA, 11, Color.DARK_GRAY);
        Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, Color.WHITE);
        Font cellFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.BLACK);

        Paragraph title = new Paragraph("EventSphere — Official Invoice", titleFont);
        title.setSpacingAfter(6);
        document.add(title);

        document.add(new Paragraph("Invoice #: " + bill.getInvoiceNumber(), subFont));
        document.add(new Paragraph("Customer: " + (bill.getCustomerName() != null ? bill.getCustomerName() : "N/A"), subFont));
        document.add(new Paragraph("Venue: " + (bill.getVenueName() != null ? bill.getVenueName() : "N/A"), subFont));
        document.add(new Paragraph("Issued At: " + FormatUtil.dateTime(bill.getIssuedAt()), subFont));
        document.add(new Paragraph("Payment Status: " + bill.getPaymentStatus(), subFont));
        document.add(Chunk.NEWLINE);

        PdfPTable table = new PdfPTable(2);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{3f, 1.5f});

        addHeader(table, "Description", headerFont);
        addHeader(table, "Amount", headerFont);

        addRow(table, "Booking Subtotal (#" + bill.getBookingId() + ")", FormatUtil.currency(bill.getSubtotal()), cellFont);
        addRow(table, "Promo Discount", "-" + FormatUtil.currency(bill.getDiscountAmount()), cellFont);
        addRow(table, "Tax", FormatUtil.currency(bill.getTaxAmount()), cellFont);
        addRow(table, "Total Due", FormatUtil.currency(bill.getTotalAmount()), FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, Color.BLACK));

        document.add(table);
        document.add(Chunk.NEWLINE);
        document.add(new Paragraph("Thank you for booking with EventSphere!", subFont));
        document.close();
        return targetFile;
    }

    public File exportBookingsReport(List<Booking> bookings, File targetFile) throws Exception {
        Document document = new Document(PageSize.A4.rotate(), 36, 36, 36, 36);
        PdfWriter.getInstance(document, new FileOutputStream(targetFile));
        document.open();

        Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, new Color(30, 41, 59));
        Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.WHITE);
        Font cellFont = FontFactory.getFont(FontFactory.HELVETICA, 9, Color.BLACK);

        Paragraph title = new Paragraph("EventSphere — Platform Bookings Report", titleFont);
        title.setSpacingAfter(12);
        document.add(title);

        PdfPTable table = new PdfPTable(7);
        table.setWidthPercentage(100);
        addHeader(table, "ID", headerFont);
        addHeader(table, "Event Title", headerFont);
        addHeader(table, "Venue", headerFont);
        addHeader(table, "Customer", headerFont);
        addHeader(table, "Date", headerFont);
        addHeader(table, "Total", headerFont);
        addHeader(table, "Status", headerFont);

        for (Booking b : bookings) {
            addRow(table, String.valueOf(b.getId()), cellFont);
            addRow(table, b.getEventTitle(), cellFont);
            addRow(table, b.getVenueName(), cellFont);
            addRow(table, b.getCustomerName(), cellFont);
            addRow(table, FormatUtil.date(b.getEventDate()), cellFont);
            addRow(table, FormatUtil.currency(b.getTotalAmount()), cellFont);
            addRow(table, b.getStatus(), cellFont);
        }

        document.add(table);
        document.close();
        return targetFile;
    }

    public void openInSystemViewer(File file) {
        try {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(file);
            }
        } catch (Exception ignored) {
        }
    }

    public File defaultTempPdf(String prefix) {
        return Path.of(System.getProperty("java.io.tmpdir"), prefix + "_" + System.currentTimeMillis() + ".pdf").toFile();
    }

    private void addHeader(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(new Color(51, 65, 85));
        cell.setPadding(8);
        table.addCell(cell);
    }

    private void addRow(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text != null ? text : "", font));
        cell.setPadding(6);
        table.addCell(cell);
    }

    private void addRow(PdfPTable table, String label, String value, Font font) {
        addRow(table, label, font);
        addRow(table, value, font);
    }
}

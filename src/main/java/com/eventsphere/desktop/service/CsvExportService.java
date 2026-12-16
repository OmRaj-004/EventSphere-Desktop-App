package com.eventsphere.desktop.service;

import com.eventsphere.model.Booking;
import com.eventsphere.util.FormatUtil;

import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class CsvExportService {

    public void exportBookingsCsv(List<Booking> bookings, File targetFile) throws Exception {
        try (PrintWriter out = new PrintWriter(new FileWriter(targetFile, StandardCharsets.UTF_8))) {
            out.println("ID,EventTitle,Venue,Customer,Date,TimeSlot,Guests,PromoCode,TotalAmount,Status");
            for (Booking b : bookings) {
                out.printf("%d,%s,%s,%s,%s,%s,%d,%s,%s,%s%n",
                        b.getId(),
                        escape(b.getEventTitle()),
                        escape(b.getVenueName()),
                        escape(b.getCustomerName()),
                        FormatUtil.date(b.getEventDate()),
                        FormatUtil.hourRange(b.getStartHour(), b.getEndHour()),
                        b.getGuestCount(),
                        escape(b.getPromoCode()),
                        b.getTotalAmount() != null ? b.getTotalAmount().toPlainString() : "0.00",
                        escape(b.getStatus()));
            }
        }
    }

    private String escape(String val) {
        if (val == null) return "\"\"";
        return "\"" + val.replace("\"", "\"\"") + "\"";
    }
}

package com.eventsphere.model;

import java.time.LocalDate;

public class Event {
    private int id;
    private int venueId;
    private String title;
    private String eventType;
    private LocalDate eventDate;
    private int startHour;
    private int endHour;
    private int expectedGuests;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getVenueId() { return venueId; }
    public void setVenueId(int venueId) { this.venueId = venueId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }

    public LocalDate getEventDate() { return eventDate; }
    public void setEventDate(LocalDate eventDate) { this.eventDate = eventDate; }

    public int getStartHour() { return startHour; }
    public void setStartHour(int startHour) { this.startHour = startHour; }

    public int getEndHour() { return endHour; }
    public void setEndHour(int endHour) { this.endHour = endHour; }

    public int getExpectedGuests() { return expectedGuests; }
    public void setExpectedGuests(int expectedGuests) { this.expectedGuests = expectedGuests; }
}

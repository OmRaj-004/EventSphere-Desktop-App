package com.eventsphere.model;

public class VenueHotspot {
    private int id;
    private int venueId;
    private String label;
    private String layer; // SEATING, STAGE, DINING
    private double posX;
    private double posY;
    private double posZ;
    private String description;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getVenueId() { return venueId; }
    public void setVenueId(int venueId) { this.venueId = venueId; }

    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }

    public String getLayer() { return layer; }
    public void setLayer(String layer) { this.layer = layer; }

    public double getPosX() { return posX; }
    public void setPosX(double posX) { this.posX = posX; }

    public double getPosY() { return posY; }
    public void setPosY(double posY) { this.posY = posY; }

    public double getPosZ() { return posZ; }
    public void setPosZ(double posZ) { this.posZ = posZ; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}

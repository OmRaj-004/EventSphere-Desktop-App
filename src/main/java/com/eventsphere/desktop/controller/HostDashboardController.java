package com.eventsphere.desktop.controller;

import com.eventsphere.dao.*;
import com.eventsphere.desktop.EventSphereApp;
import com.eventsphere.desktop.SessionContext;
import com.eventsphere.model.*;
import com.eventsphere.util.FormatUtil;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.stage.FileChooser;

import java.io.File;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class HostDashboardController {

    @FXML private Label welcomeLabel;

    // Venues & Hotspots
    @FXML private TableView<Venue> hostVenuesTable;
    @FXML private TableColumn<Venue, String> colHVName;
    @FXML private TableColumn<Venue, String> colHVType;
    @FXML private TableColumn<Venue, String> colHVLocation;
    @FXML private TableColumn<Venue, String> colHVCap;
    @FXML private TableColumn<Venue, String> colHVRate;

    @FXML private TextField venueNameField;
    @FXML private TextField venueTypeField;
    @FXML private TextField venueLocationField;
    @FXML private TextField venueCapacityField;
    @FXML private TextField venueRateField;
    @FXML private TextField venueImageField;
    @FXML private TextField venueModelField;
    @FXML private TextArea venueDescArea;
    @FXML private Label venueFormStatus;

    @FXML private TextField hsLabelField;
    @FXML private ComboBox<String> hsLayerCombo;
    @FXML private TextField hsDescField;
    @FXML private ListView<String> hotspotsList;

    // Blackout Calendar
    @FXML private ComboBox<Venue> blackoutVenueCombo;
    @FXML private DatePicker blackoutStartPicker;
    @FXML private DatePicker blackoutEndPicker;
    @FXML private TextField blackoutReasonField;
    @FXML private TableView<VenueBlackout> blackoutsTable;
    @FXML private TableColumn<VenueBlackout, String> colBoVenue;
    @FXML private TableColumn<VenueBlackout, String> colBoStart;
    @FXML private TableColumn<VenueBlackout, String> colBoEnd;
    @FXML private TableColumn<VenueBlackout, String> colBoReason;

    // Analytics & Bookings
    @FXML private Label statVenuesLabel;
    @FXML private Label statBookingsLabel;
    @FXML private Label statRevenueLabel;
    @FXML private TableView<Booking> hostBookingsTable;
    @FXML private TableColumn<Booking, String> colHBId;
    @FXML private TableColumn<Booking, String> colHBVenue;
    @FXML private TableColumn<Booking, String> colHBEvent;
    @FXML private TableColumn<Booking, String> colHBCustomer;
    @FXML private TableColumn<Booking, String> colHBDate;
    @FXML private TableColumn<Booking, String> colHBTotal;
    @FXML private TableColumn<Booking, String> colHBStatus;
    @FXML private BarChart<String, Number> hostRevenueChart;
    @FXML private ListView<String> hostNotificationsList;

    private final VenueDAO venueDAO = new VenueDAO();
    private final VenueHotspotDAO hotspotDAO = new VenueHotspotDAO();
    private final VenueBlackoutDAO blackoutDAO = new VenueBlackoutDAO();
    private final BookingDAO bookingDAO = new BookingDAO();
    private final NotificationDAO notificationDAO = new NotificationDAO();
    private final AuditDAO auditDAO = new AuditDAO();

    private Venue editingVenue;
    private List<VenueHotspot> currentHotspots = new ArrayList<>();

    @FXML
    public void initialize() {
        User u = SessionContext.getInstance().getCurrentUser();
        welcomeLabel.setText("Host: " + (u != null ? u.getFullName() : ""));

        hsLayerCombo.getItems().setAll("SEATING", "STAGE", "DINING");
        hsLayerCombo.setValue("SEATING");

        setupTables();
        hostVenuesTable.setPlaceholder(new Label("No venues created yet."));
        blackoutsTable.setPlaceholder(new Label("No scheduled blackouts."));
        hostBookingsTable.setPlaceholder(new Label("No bookings for your venues yet."));
        hostNotificationsList.setPlaceholder(new Label("No notifications."));
        hotspotsList.setPlaceholder(new Label("Select a venue to manage 3D hotspots."));
        hostVenuesTable.getSelectionModel().selectedItemProperty().addListener((o, oldV, selected) -> {
            if (selected != null) populateVenueForm(selected);
        });

        refreshAll();
    }

    private void setupTables() {
        colHVName.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getName()));
        colHVType.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getEventType()));
        colHVLocation.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getLocation()));
        colHVCap.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getMaxCapacity())));
        colHVRate.setCellValueFactory(d -> new SimpleStringProperty(FormatUtil.currency(d.getValue().getHourlyRate())));

        colBoVenue.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getVenueName()));
        colBoStart.setCellValueFactory(d -> new SimpleStringProperty(FormatUtil.date(d.getValue().getStartDate())));
        colBoEnd.setCellValueFactory(d -> new SimpleStringProperty(FormatUtil.date(d.getValue().getEndDate())));
        colBoReason.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getReason()));

        colHBId.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getId())));
        colHBVenue.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getVenueName()));
        colHBEvent.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getEventTitle()));
        colHBCustomer.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCustomerName()));
        colHBDate.setCellValueFactory(d -> new SimpleStringProperty(FormatUtil.date(d.getValue().getEventDate())));
        colHBTotal.setCellValueFactory(d -> new SimpleStringProperty(FormatUtil.currency(d.getValue().getTotalAmount())));
        colHBStatus.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStatus()));
    }

    @FXML
    public void refreshAll() {
        User u = SessionContext.getInstance().getCurrentUser();
        if (u == null) return;
        com.eventsphere.desktop.service.AsyncTaskUtil.runAsync(
                () -> {
                    List<Venue> venues = venueDAO.findByHost(u.getId());
                    List<VenueBlackout> blackouts = blackoutDAO.findByHost(u.getId());
                    List<Booking> bookings = bookingDAO.findByHost(u.getId());
                    List<Notification> notifs = notificationDAO.findForUser(u.getId(), u.getRole().name());
                    return new Object[]{venues, blackouts, bookings, notifs};
                },
                res -> {
                    @SuppressWarnings("unchecked") List<Venue> venues = (List<Venue>) res[0];
                    @SuppressWarnings("unchecked") List<VenueBlackout> blackouts = (List<VenueBlackout>) res[1];
                    @SuppressWarnings("unchecked") List<Booking> bookings = (List<Booking>) res[2];
                    @SuppressWarnings("unchecked") List<Notification> notifs = (List<Notification>) res[3];

                    hostVenuesTable.getItems().setAll(venues);
                    blackoutVenueCombo.getItems().setAll(venues);
                    blackoutsTable.getItems().setAll(blackouts);
                    hostBookingsTable.getItems().setAll(bookings);

                    statVenuesLabel.setText(String.valueOf(venues.size()));
                    statBookingsLabel.setText(String.valueOf(bookings.size()));
                    BigDecimal rev = BigDecimal.ZERO;
                    Map<String, BigDecimal> byVenue = new LinkedHashMap<>();
                    for (Booking b : bookings) {
                        if (b != null && !"CANCELLED".equalsIgnoreCase(b.getStatus())) {
                            BigDecimal amount = b.getTotalAmount() != null ? b.getTotalAmount() : BigDecimal.ZERO;
                            rev = rev.add(amount);
                            String venueKey = b.getVenueName() != null ? b.getVenueName() : "Venue #" + b.getVenueId();
                            BigDecimal existing = byVenue.get(venueKey);
                            byVenue.put(venueKey, existing != null ? existing.add(amount) : amount);
                        }
                    }
                    statRevenueLabel.setText(FormatUtil.currency(rev));

                    XYChart.Series<String, Number> series = new XYChart.Series<>();
                    byVenue.forEach((name, total) -> series.getData().add(new XYChart.Data<>(name, total)));
                    hostRevenueChart.getData().setAll(List.of(series));

                    hostNotificationsList.getItems().clear();
                    for (Notification n : notifs) {
                        hostNotificationsList.getItems().add((n.isRead() ? "[Read] " : "[NEW] ") + n.getTitle() + " — " + n.getMessage());
                    }
                },
                e -> venueFormStatus.setText("Refresh error: " + e.getMessage())
        );
    }

    private void populateVenueForm(Venue v) {
        editingVenue = v;
        venueNameField.setText(v.getName());
        venueTypeField.setText(v.getEventType());
        venueLocationField.setText(v.getLocation());
        venueCapacityField.setText(String.valueOf(v.getMaxCapacity()));
        venueRateField.setText(v.getHourlyRate().toPlainString());
        venueImageField.setText(v.getImageUrl() != null ? v.getImageUrl() : "");
        venueModelField.setText(v.getModelUrl() != null ? v.getModelUrl() : "");
        venueDescArea.setText(v.getDescription() != null ? v.getDescription() : "");
        loadHotspots(v.getId());
    }

    private void loadHotspots(int venueId) {
        try {
            currentHotspots = hotspotDAO.findByVenue(venueId);
            hotspotsList.getItems().clear();
            for (VenueHotspot h : currentHotspots) {
                String desc = (h.getDescription() != null && !h.getDescription().isBlank()) ? " — " + h.getDescription() : "";
                hotspotsList.getItems().add(String.format("[%s] %s%s", h.getLayer(), h.getLabel(), desc));
            }
        } catch (Exception ignored) {
        }
    }

    @FXML
    public void handleClearVenueForm() {
        editingVenue = null;
        currentHotspots.clear();
        venueNameField.clear();
        venueTypeField.clear();
        venueLocationField.clear();
        venueCapacityField.clear();
        venueRateField.clear();
        venueImageField.clear();
        venueModelField.clear();
        venueDescArea.clear();
        hotspotsList.getItems().clear();
    }

    @FXML
    public void handleBrowseImage() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Select Venue Photo");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg", "*.webp"));
        File f = fc.showOpenDialog(venueNameField.getScene().getWindow());
        if (f != null) {
            venueImageField.setText(f.toURI().toString());
        }
    }

    @FXML
    public void handleBrowseGlb() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Select 3D Floorplan (.glb)");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("GLB 3D Models", "*.glb", "*.gltf"));
        File f = fc.showOpenDialog(venueNameField.getScene().getWindow());
        if (f != null) {
            venueModelField.setText(f.toURI().toString());
        }
    }

    @FXML
    public void handleSaveVenue() {
        User u = SessionContext.getInstance().getCurrentUser();
        if (u == null) return;
        try {
            Venue v = editingVenue != null ? editingVenue : new Venue();
            v.setHostId(u.getId());
            v.setName(venueNameField.getText().trim());
            v.setEventType(venueTypeField.getText().trim());
            v.setLocation(venueLocationField.getText().trim());
            v.setMaxCapacity(Integer.parseInt(venueCapacityField.getText().trim()));
            v.setHourlyRate(new BigDecimal(venueRateField.getText().trim()));
            v.setImageUrl(venueImageField.getText().trim());
            v.setModelUrl(venueModelField.getText().trim());
            v.setDescription(venueDescArea.getText().trim());
            v.setActive(true);

            if (editingVenue == null) {
                venueDAO.insert(v);
                auditDAO.log(u, "VENUE_CREATED", "Created venue: " + v.getName());
            } else {
                venueDAO.update(v);
                auditDAO.log(u, "VENUE_UPDATED", "Updated venue: " + v.getName());
            }
            venueFormStatus.setText("Venue saved successfully.");
            refreshAll();
        } catch (Exception e) {
            venueFormStatus.setText("Save failed: " + e.getMessage());
        }
    }

    @FXML
    public void handleDeleteVenue() {
        Venue selected = hostVenuesTable.getSelectionModel().getSelectedItem();
        if (selected == null) return;
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete venue '" + selected.getName() + "'?", ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Confirm Venue Deletion");
        if (confirm.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) return;
        try {
            venueDAO.delete(selected.getId());
            handleClearVenueForm();
            refreshAll();
        } catch (Exception e) {
            venueFormStatus.setText("Delete failed: " + e.getMessage());
        }
    }

    @FXML
    public void handleAddHotspot() {
        if (editingVenue == null || hsLabelField.getText().isBlank()) return;
        try {
            VenueHotspot h = new VenueHotspot();
            h.setVenueId(editingVenue.getId());
            h.setLabel(hsLabelField.getText().trim());
            h.setLayer(hsLayerCombo.getValue());
            String desc = hsDescField.getText() != null ? hsDescField.getText().trim() : "";
            h.setDescription(desc.isEmpty() ? ("Host-configured " + hsLayerCombo.getValue() + " hotspot") : desc);
            hotspotDAO.insert(h);
            hsLabelField.clear();
            hsDescField.clear();
            loadHotspots(editingVenue.getId());
        } catch (Exception e) {
            venueFormStatus.setText("Hotspot error: " + e.getMessage());
        }
    }

    @FXML
    public void handleDeleteHotspot() {
        int idx = hotspotsList.getSelectionModel().getSelectedIndex();
        if (editingVenue == null || idx < 0 || idx >= currentHotspots.size()) return;
        try {
            hotspotDAO.delete(currentHotspots.get(idx).getId());
            loadHotspots(editingVenue.getId());
        } catch (Exception e) {
            venueFormStatus.setText("Hotspot delete error: " + e.getMessage());
        }
    }

    @FXML
    public void handleMarkHostNotificationsRead() {
        User u = SessionContext.getInstance().getCurrentUser();
        if (u == null) return;
        try {
            notificationDAO.markAllRead(u.getId(), u.getRole().name());
            refreshAll();
        } catch (Exception ignored) {
        }
    }

    @FXML
    public void handleAddBlackout() {
        Venue v = blackoutVenueCombo.getValue();
        if (v == null || blackoutStartPicker.getValue() == null || blackoutEndPicker.getValue() == null) {
            venueFormStatus.setText("Select a venue, start date, and end date.");
            return;
        }
        try {
            VenueBlackout b = new VenueBlackout();
            b.setVenueId(v.getId());
            b.setStartDate(blackoutStartPicker.getValue());
            b.setEndDate(blackoutEndPicker.getValue());
            b.setReason(blackoutReasonField.getText().isBlank() ? "Blocked" : blackoutReasonField.getText().trim());
            blackoutDAO.insert(b);
            blackoutReasonField.clear();
            refreshAll();
        } catch (Exception e) {
            venueFormStatus.setText("Blackout error: " + e.getMessage());
        }
    }

    @FXML
    public void handleDeleteBlackout() {
        VenueBlackout b = blackoutsTable.getSelectionModel().getSelectedItem();
        if (b == null) return;
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Remove blackout on " + b.getStartDate() + " for " + b.getVenueName() + "?",
                ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Confirm Blackout Removal");
        if (confirm.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) return;
        try {
            blackoutDAO.delete(b.getId());
            refreshAll();
        } catch (Exception e) {
            venueFormStatus.setText("Blackout remove error: " + e.getMessage());
        }
    }

    @FXML
    public void handleLogout() {
        SessionContext.getInstance().clear();
        try {
            EventSphereApp.showLogin();
        } catch (Exception ignored) {
        }
    }
}

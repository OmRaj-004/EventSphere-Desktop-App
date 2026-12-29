package com.eventsphere.desktop.controller;

import com.eventsphere.dao.*;
import com.eventsphere.desktop.EventSphereApp;
import com.eventsphere.desktop.SessionContext;
import com.eventsphere.desktop.service.PdfInvoiceService;
import com.eventsphere.desktop.service.Venue3DService;
import com.eventsphere.model.*;
import com.eventsphere.util.FormatUtil;
import com.eventsphere.util.TokenUtil;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.web.WebView;
import javafx.stage.FileChooser;

import java.io.File;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class CustomerDashboardController {

    @FXML private Label welcomeLabel;

    // Venue browser
    @FXML private ComboBox<String> filterTypeCombo;
    @FXML private TextField filterLocationField;
    @FXML private TextField filterCapacityField;
    @FXML private TextField filterRateField;
    @FXML private TableView<Venue> venuesTable;
    @FXML private TableColumn<Venue, String> colVenueName;
    @FXML private TableColumn<Venue, String> colVenueType;
    @FXML private TableColumn<Venue, String> colVenueLocation;
    @FXML private TableColumn<Venue, String> colVenueCap;
    @FXML private TableColumn<Venue, String> colVenueRate;
    @FXML private Button favoriteBtn;

    // Venue details & 3D
    @FXML private Label selectedVenueTitle;
    @FXML private Label selectedVenueMeta;
    @FXML private CheckBox layerSeatingChk;
    @FXML private CheckBox layerStageChk;
    @FXML private CheckBox layerDiningChk;
    @FXML private WebView venueWebView;
    @FXML private ListView<String> venueReviewsList;

    // Booking & Feedback
    @FXML private Tab bookingTab;
    @FXML private ComboBox<Venue> bookingVenueCombo;
    @FXML private TextField eventTitleField;
    @FXML private DatePicker eventDatePicker;
    @FXML private Spinner<Integer> guestSpinner;
    @FXML private Spinner<Integer> startHourSpinner;
    @FXML private Spinner<Integer> endHourSpinner;
    @FXML private TextField promoCodeField;
    @FXML private Label costSummaryLabel;
    @FXML private Label bookingStatusLabel;

    @FXML private ComboBox<Venue> feedbackVenueCombo;
    @FXML private Spinner<Integer> ratingSpinner;
    @FXML private TextArea feedbackCommentArea;
    @FXML private Label feedbackStatusLabel;

    // My Bookings & Bills
    @FXML private TableView<Booking> myBookingsTable;
    @FXML private TableColumn<Booking, String> colBkId;
    @FXML private TableColumn<Booking, String> colBkEvent;
    @FXML private TableColumn<Booking, String> colBkVenue;
    @FXML private TableColumn<Booking, String> colBkDate;
    @FXML private TableColumn<Booking, String> colBkTotal;
    @FXML private TableColumn<Booking, String> colBkStatus;

    @FXML private TableView<Bill> myBillsTable;
    @FXML private TableColumn<Bill, String> colBillInv;
    @FXML private TableColumn<Bill, String> colBillVenue;
    @FXML private TableColumn<Bill, String> colBillTotal;
    @FXML private TableColumn<Bill, String> colBillStatus;
    @FXML private TableColumn<Bill, String> colBillIssued;

    // Favorites & Notifications
    @FXML private ListView<String> favoritesList;
    @FXML private ListView<String> notificationsList;

    private final VenueDAO venueDAO = new VenueDAO();
    private final VenueHotspotDAO hotspotDAO = new VenueHotspotDAO();
    private final VenueBlackoutDAO blackoutDAO = new VenueBlackoutDAO();
    private final BookingDAO bookingDAO = new BookingDAO();
    private final BillDAO billDAO = new BillDAO();
    private final PromoDAO promoDAO = new PromoDAO();
    private final WaitlistDAO waitlistDAO = new WaitlistDAO();
    private final FavoriteDAO favoriteDAO = new FavoriteDAO();
    private final FeedbackDAO feedbackDAO = new FeedbackDAO();
    private final NotificationDAO notificationDAO = new NotificationDAO();
    private final AuditDAO auditDAO = new AuditDAO();
    private final UserDAO userDAO = new UserDAO();

    private final Venue3DService venue3DService = new Venue3DService();
    private final PdfInvoiceService pdfService = new PdfInvoiceService();
    private final com.eventsphere.desktop.service.BookingService bookingService = new com.eventsphere.desktop.service.BookingService();

    @FXML
    public void initialize() {
        User u = SessionContext.getInstance().getCurrentUser();
        welcomeLabel.setText("Signed in as " + (u != null ? u.getFullName() : "Customer"));

        filterTypeCombo.getItems().setAll("ALL", "Wedding", "Conference", "Concert", "Corporate", "Party");
        filterTypeCombo.setValue("ALL");

        setupTables();
        setupSpinners();
        setupPlaceholders();

        venuesTable.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        venuesTable.getSelectionModel().selectedItemProperty().addListener((obs, o, selected) -> {
            if (selected != null) onVenueSelected(selected);
        });

        refreshAll();
    }

    private void setupTables() {
        colVenueName.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getName()));
        colVenueType.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getEventType()));
        colVenueLocation.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getLocation()));
        colVenueCap.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getMaxCapacity())));
        colVenueRate.setCellValueFactory(d -> new SimpleStringProperty(FormatUtil.currency(d.getValue().getHourlyRate())));

        colBkId.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getId())));
        colBkEvent.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getEventTitle()));
        colBkVenue.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getVenueName()));
        colBkDate.setCellValueFactory(d -> new SimpleStringProperty(FormatUtil.date(d.getValue().getEventDate())));
        colBkTotal.setCellValueFactory(d -> new SimpleStringProperty(FormatUtil.currency(d.getValue().getTotalAmount())));
        colBkStatus.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStatus()));

        colBillInv.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getInvoiceNumber()));
        colBillVenue.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getVenueName()));
        colBillTotal.setCellValueFactory(d -> new SimpleStringProperty(FormatUtil.currency(d.getValue().getTotalAmount())));
        colBillStatus.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getPaymentStatus()));
        colBillIssued.setCellValueFactory(d -> new SimpleStringProperty(FormatUtil.dateTime(d.getValue().getIssuedAt())));
    }

    private void setupSpinners() {
        configureEditableIntSpinner(guestSpinner, 1, 5000, 50);
        configureEditableIntSpinner(startHourSpinner, 0, 23, 10);
        configureEditableIntSpinner(endHourSpinner, 1, 24, 14);
        configureEditableIntSpinner(ratingSpinner, 1, 5, 5);
        eventDatePicker.setValue(LocalDate.now().plusDays(1));

        startHourSpinner.valueProperty().addListener((o, a, b) -> recalculateCost());
        endHourSpinner.valueProperty().addListener((o, a, b) -> recalculateCost());
    }

    private Spinner<Integer> createEditableIntSpinner(int min, int max, int initial) {
        Spinner<Integer> spinner = new Spinner<>();
        configureEditableIntSpinner(spinner, min, max, initial);
        return spinner;
    }

    private void configureEditableIntSpinner(Spinner<Integer> spinner, int min, int max, int initial) {
        SpinnerValueFactory.IntegerSpinnerValueFactory factory =
                new SpinnerValueFactory.IntegerSpinnerValueFactory(min, max, initial);
        spinner.setValueFactory(factory);
        spinner.setEditable(true);

        TextField editor = spinner.getEditor();
        editor.setTextFormatter(new TextFormatter<>(change ->
                change.getControlNewText().matches("\\d*") ? change : null));

        Runnable commitEditor = () -> {
            String text = editor.getText();
            if (text == null || text.isBlank()) {
                editor.setText(String.valueOf(factory.getValue()));
                return;
            }
            try {
                int parsed = Integer.parseInt(text.trim());
                int clamped = Math.max(min, Math.min(max, parsed));
                factory.setValue(clamped);
                editor.setText(String.valueOf(clamped));
            } catch (NumberFormatException ex) {
                editor.setText(String.valueOf(factory.getValue()));
            }
        };

        editor.setOnAction(e -> commitEditor.run());
        spinner.focusedProperty().addListener((obs, wasFocused, isNowFocused) -> {
            if (!isNowFocused) {
                commitEditor.run();
            }
        });
    }

    private void setupPlaceholders() {
        venuesTable.setPlaceholder(new Label("No venues match your current filters."));
        myBookingsTable.setPlaceholder(new Label("You have no bookings yet."));
        myBillsTable.setPlaceholder(new Label("No invoices generated yet."));
        favoritesList.setPlaceholder(new Label("No favorite venues yet."));
        notificationsList.setPlaceholder(new Label("No notifications."));
        venueReviewsList.setPlaceholder(new Label("Select a venue to view reviews."));
    }

    @FXML
    public void refreshAll() {
        handleFilterVenues();
        loadBookingsAndBills();
        loadFavoritesAndNotifications();
    }

    @FXML
    public void handleClearFilters() {
        filterTypeCombo.setValue("ALL");
        filterLocationField.clear();
        filterCapacityField.clear();
        filterRateField.clear();
        handleFilterVenues();
    }

    @FXML
    public void handleFilterVenues() {
        String type = filterTypeCombo.getValue();
        String loc = filterLocationField.getText();
        Integer minCap = parseIntOrNull(filterCapacityField.getText());
        BigDecimal maxRate = parseDecimalOrNull(filterRateField.getText());
        com.eventsphere.desktop.service.AsyncTaskUtil.runAsync(
                () -> venueDAO.findActive(type, loc, minCap, maxRate),
                venues -> {
                    venuesTable.getItems().setAll(venues);
                    bookingVenueCombo.getItems().setAll(venues);
                    feedbackVenueCombo.getItems().setAll(venues);
                    if (!venues.isEmpty() && bookingVenueCombo.getValue() == null) {
                        bookingVenueCombo.setValue(venues.get(0));
                        recalculateCost();
                    }
                },
                e -> showAlert("Database Error", "Could not load venues: " + e.getMessage())
        );
    }

    private void onVenueSelected(Venue v) {
        selectedVenueTitle.setText(v.getName() + " — " + v.getLocation());
        try {
            List<VenueBlackout> blackouts = blackoutDAO.findByVenue(v.getId());
            String boText = blackouts.isEmpty() ? "No upcoming blackouts"
                    : "Blackouts: " + blackouts.stream()
                            .limit(3)
                            .map(b -> b.getStartDate() + ".." + b.getEndDate())
                            .collect(Collectors.joining(", "));
            selectedVenueMeta.setText(String.format("%s | Capacity: %d | Rate: %s/hr | %s\n%s",
                    v.getEventType(), v.getMaxCapacity(), FormatUtil.currency(v.getHourlyRate()), boText,
                    v.getDescription() != null ? v.getDescription() : ""));

            List<VenueHotspot> hotspots = hotspotDAO.findByVenue(v.getId());
            venue3DService.loadVenueInWebView(venueWebView, v, hotspots);

            List<Feedback> reviews = feedbackDAO.findByVenue(v.getId());
            venueReviewsList.getItems().clear();
            for (Feedback f : reviews) {
                venueReviewsList.getItems().add(String.format("★ %d/5 — %s: %s",
                        f.getRating(), f.getCustomerName(), f.getComment()));
            }
            if (reviews.isEmpty()) {
                venueReviewsList.getItems().add("No reviews yet for this venue.");
            }
        } catch (Exception ignored) {
        }
    }

    @FXML
    public void handleLayerToggle() {
        venue3DService.toggleLayer(venueWebView, "SEATING", layerSeatingChk.isSelected());
        venue3DService.toggleLayer(venueWebView, "STAGE", layerStageChk.isSelected());
        venue3DService.toggleLayer(venueWebView, "DINING", layerDiningChk.isSelected());
    }

    @FXML
    public void handleToggleFavorite() {
        Venue selected = venuesTable.getSelectionModel().getSelectedItem();
        User u = SessionContext.getInstance().getCurrentUser();
        if (selected == null || u == null) return;
        try {
            if (favoriteDAO.isFavorite(u.getId(), selected.getId())) {
                favoriteDAO.remove(u.getId(), selected.getId());
            } else {
                favoriteDAO.add(u.getId(), selected.getId());
            }
            loadFavoritesAndNotifications();
        } catch (Exception e) {
            showAlert("Error", e.getMessage());
        }
    }

    @FXML
    public void handleOpenBookingTab() {
        Venue selected = venuesTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            bookingVenueCombo.setValue(selected);
            recalculateCost();
        }
        bookingTab.getTabPane().getSelectionModel().select(bookingTab);
    }

    @FXML
    public void recalculateCost() {
        Venue v = bookingVenueCombo.getValue();
        if (v == null) return;
        int hours = Math.max(1, endHourSpinner.getValue() - startHourSpinner.getValue());
        BigDecimal subtotal = v.getHourlyRate().multiply(BigDecimal.valueOf(hours));
        BigDecimal discount = BigDecimal.ZERO;

        String code = promoCodeField.getText();
        if (code != null && !code.isBlank()) {
            try {
                Optional<PromoCode> promo = promoDAO.findValidByCode(code);
                if (promo.isPresent()) {
                    discount = subtotal.multiply(promo.get().getDiscountPercent())
                            .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                }
            } catch (Exception ignored) {
            }
        }
        BigDecimal total = subtotal.subtract(discount).max(BigDecimal.ZERO);
        costSummaryLabel.setText(String.format("Estimated Total (%d hrs, discount %s): %s",
                hours, FormatUtil.currency(discount), FormatUtil.currency(total)));
    }

    @FXML
    public void handleCreateBooking() {
        User u = SessionContext.getInstance().getCurrentUser();
        Venue v = bookingVenueCombo.getValue();
        LocalDate date = eventDatePicker.getValue();
        int start = startHourSpinner.getValue();
        int end = endHourSpinner.getValue();
        int guests = guestSpinner.getValue();
        String title = eventTitleField.getText();
        String promo = promoCodeField.getText();

        if (u == null) return;
        String validationErr = bookingService.validateBookingInput(v, date, start, end, guests, title);
        if (validationErr != null) {
            bookingStatusLabel.setText(validationErr);
            return;
        }

        bookingStatusLabel.setText("Submitting booking...");
        com.eventsphere.desktop.service.AsyncTaskUtil.runAsync(
                () -> {
                    Booking b = new Booking();
                    b.setCustomerId(u.getId());
                    b.setVenueId(v.getId());
                    b.setEventTitle(title.trim());
                    b.setEventDate(date);
                    b.setStartHour(start);
                    b.setEndHour(end);
                    b.setGuestCount(guests);
                    b.setStatus("PENDING");
                    BookingDAO.BookingCreationResult result = bookingDAO.createBookingWithBillAtomic(b, promo);
                    auditDAO.log(u, "BOOKING_CREATED", "Booking #" + result.booking().getId() + " for " + v.getName());
                    return result;
                },
                result -> {
                    bookingStatusLabel.setText("Booking #" + result.booking().getId() + " created! Invoice: " + result.bill().getInvoiceNumber());
                    loadBookingsAndBills();
                },
                e -> bookingStatusLabel.setText("Booking failed: " + e.getMessage())
        );
    }

    @FXML
    public void handleJoinWaitlist() {
        User u = SessionContext.getInstance().getCurrentUser();
        Venue v = bookingVenueCombo.getValue();
        LocalDate date = eventDatePicker.getValue();
        if (u == null || v == null || date == null) return;
        try {
            waitlistDAO.join(u.getId(), v.getId(), date, eventTitleField.getText());
            bookingStatusLabel.setText("Added to waitlist for " + v.getName() + " on " + date);
        } catch (Exception e) {
            bookingStatusLabel.setText("Waitlist error: " + e.getMessage());
        }
    }

    @FXML
    public void handleSubmitFeedback() {
        User u = SessionContext.getInstance().getCurrentUser();
        Venue v = feedbackVenueCombo.getValue();
        if (u == null || v == null) return;
        try {
            feedbackDAO.insert(u.getId(), v.getId(), ratingSpinner.getValue(), feedbackCommentArea.getText());
            feedbackStatusLabel.setText("Thank you! Your review has been submitted.");
            feedbackCommentArea.clear();
        } catch (Exception e) {
            feedbackStatusLabel.setText("Error: " + e.getMessage());
        }
    }

    @FXML
    public void handleCancelBooking() {
        Booking b = myBookingsTable.getSelectionModel().getSelectedItem();
        if (b == null) return;
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Cancel booking #" + b.getId() + " (" + b.getEventTitle() + ")?",
                ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Confirm Cancellation");
        if (confirm.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) return;

        com.eventsphere.desktop.service.AsyncTaskUtil.runAsync(
                () -> {
                    bookingDAO.updateStatus(b.getId(), "CANCELLED");
                    auditDAO.log(SessionContext.getInstance().getCurrentUser(), "BOOKING_CANCELLED", "Booking #" + b.getId());
                    return true;
                },
                ok -> loadBookingsAndBills(),
                e -> showAlert("Error", e.getMessage())
        );
    }

    @FXML
    public void handleEditBooking() {
        Booking b = myBookingsTable.getSelectionModel().getSelectedItem();
        if (b == null) {
            showAlert("Select Booking", "Please select a booking to edit.");
            return;
        }
        if ("CANCELLED".equalsIgnoreCase(b.getStatus())) {
            showAlert("Cannot Edit", "Cancelled bookings cannot be edited.");
            return;
        }
        Venue venue = venuesTable.getItems().stream()
                .filter(v -> v.getId() == b.getVenueId())
                .findFirst().orElse(null);

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Edit Booking #" + b.getId());
        ButtonType saveBtn = new ButtonType("Save Changes", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));

        TextField titleF = new TextField(b.getEventTitle());
        DatePicker dateP = new DatePicker(b.getEventDate());
        Spinner<Integer> startSp = createEditableIntSpinner(0, 23, b.getStartHour());
        Spinner<Integer> endSp = createEditableIntSpinner(1, 24, b.getEndHour());
        Spinner<Integer> guestsSp = createEditableIntSpinner(1, 5000, b.getGuestCount());

        grid.add(new Label("Event Title:"), 0, 0); grid.add(titleF, 1, 0);
        grid.add(new Label("Date:"), 0, 1); grid.add(dateP, 1, 1);
        grid.add(new Label("Start Hour:"), 0, 2); grid.add(startSp, 1, 2);
        grid.add(new Label("End Hour:"), 0, 3); grid.add(endSp, 1, 3);
        grid.add(new Label("Guests:"), 0, 4); grid.add(guestsSp, 1, 4);
        dialog.getDialogPane().setContent(grid);

        Optional<ButtonType> res = dialog.showAndWait();
        if (res.isPresent() && res.get() == saveBtn) {
            int s = startSp.getValue();
            int e = endSp.getValue();
            LocalDate d = dateP.getValue();
            int g = guestsSp.getValue();
            String newTitle = titleF.getText().trim();
            if (d == null || d.isBefore(LocalDate.now()) || newTitle.isBlank() || e <= s) {
                showAlert("Invalid Input", "Provide a valid title, non-past date, and end hour > start hour.");
                return;
            }
            if (venue != null && g > venue.getMaxCapacity()) {
                showAlert("Capacity Exceeded", "Max capacity for this venue is " + venue.getMaxCapacity());
                return;
            }
            com.eventsphere.desktop.service.AsyncTaskUtil.runAsync(
                    () -> {
                        if (blackoutDAO.isBlackedOut(b.getVenueId(), d)) {
                            throw new IllegalStateException("Venue is blacked out on " + d);
                        }
                        if (bookingDAO.hasConflictExcluding(b.getVenueId(), d, s, e, b.getId())) {
                            throw new IllegalStateException("Selected time slot conflicts with another booking.");
                        }
                        PromoCode promo = null;
                        if (b.getPromoCode() != null && !b.getPromoCode().isBlank()) {
                            promo = promoDAO.findValidByCode(b.getPromoCode()).orElse(null);
                        }
                        BigDecimal rate = venue != null ? venue.getHourlyRate() : BigDecimal.ZERO;
                        com.eventsphere.desktop.service.BookingService.BookingQuote quote =
                                bookingService.calculateQuote(rate, s, e, promo);

                        b.setEventTitle(newTitle);
                        b.setEventDate(d);
                        b.setStartHour(s);
                        b.setEndHour(e);
                        b.setGuestCount(g);
                        if (venue != null) b.setTotalAmount(quote.total());

                        bookingDAO.updateBooking(b);
                        if (venue != null) {
                            billDAO.updateAmountsForBooking(b.getId(), quote.subtotal(), quote.discount(), quote.total());
                        }
                        auditDAO.log(SessionContext.getInstance().getCurrentUser(), "BOOKING_UPDATED", "Booking #" + b.getId());
                        return true;
                    },
                    ok -> loadBookingsAndBills(),
                    ex -> showAlert("Update Failed", ex.getMessage())
            );
        }
    }

    @FXML
    public void handleMultiVenueBooking() {
        User u = SessionContext.getInstance().getCurrentUser();
        if (u == null) return;
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Multi-Venue Booking");
        dialog.setHeaderText("Select multiple venues for the same event date & time slot");
        ButtonType bookBtn = new ButtonType("Book All Selected", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(bookBtn, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));

        ListView<Venue> multiList = new ListView<>();
        multiList.getItems().setAll(venuesTable.getItems());
        multiList.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        multiList.setPrefHeight(160);
        multiList.setPrefWidth(360);

        TextField titleF = new TextField(eventTitleField.getText());
        titleF.setPromptText("Event Title");
        DatePicker dateP = new DatePicker(eventDatePicker.getValue() != null ? eventDatePicker.getValue() : LocalDate.now().plusDays(1));
        Spinner<Integer> startSp = createEditableIntSpinner(0, 23, startHourSpinner.getValue());
        Spinner<Integer> endSp = createEditableIntSpinner(1, 24, endHourSpinner.getValue());
        Spinner<Integer> guestsSp = createEditableIntSpinner(1, 5000, guestSpinner.getValue());

        grid.add(new Label("Venues (Ctrl+Click):"), 0, 0); grid.add(multiList, 1, 0);
        grid.add(new Label("Event Title:"), 0, 1); grid.add(titleF, 1, 1);
        grid.add(new Label("Date:"), 0, 2); grid.add(dateP, 1, 2);
        grid.add(new Label("Start Hour:"), 0, 3); grid.add(startSp, 1, 3);
        grid.add(new Label("End Hour:"), 0, 4); grid.add(endSp, 1, 4);
        grid.add(new Label("Guests/Venue:"), 0, 5); grid.add(guestsSp, 1, 5);
        dialog.getDialogPane().setContent(grid);

        Optional<ButtonType> res = dialog.showAndWait();
        if (res.isPresent() && res.get() == bookBtn) {
            List<Venue> selected = List.copyOf(multiList.getSelectionModel().getSelectedItems());
            String eventTitle = titleF.getText().trim();
            LocalDate d = dateP.getValue();
            int s = startSp.getValue();
            int e = endSp.getValue();
            int g = guestsSp.getValue();
            if (selected.isEmpty() || eventTitle.isBlank() || d == null || d.isBefore(LocalDate.now()) || e <= s) {
                showAlert("Invalid Input", "Select at least one venue, title, non-past date, and valid hours.");
                return;
            }
            com.eventsphere.desktop.service.AsyncTaskUtil.runAsync(
                    () -> {
                        int created = 0;
                        StringBuilder errors = new StringBuilder();
                        for (Venue v : selected) {
                            try {
                                Booking b = new Booking();
                                b.setCustomerId(u.getId());
                                b.setVenueId(v.getId());
                                b.setEventTitle(eventTitle);
                                b.setEventDate(d);
                                b.setStartHour(s);
                                b.setEndHour(e);
                                b.setGuestCount(g);
                                b.setStatus("PENDING");
                                bookingDAO.createBookingWithBillAtomic(b, null);
                                created++;
                            } catch (Exception ex) {
                                errors.append(v.getName()).append(": ").append(ex.getMessage()).append("\n");
                            }
                        }
                        auditDAO.log(u, "MULTI_VENUE_BOOKING", "Created " + created + " bookings");
                        return new Object[]{created, errors.toString()};
                    },
                    result -> {
                        int created = (int) result[0];
                        String errText = (String) result[1];
                        loadBookingsAndBills();
                        showAlert("Multi-Venue Booking", "Created " + created + " booking(s)." +
                                (errText.isEmpty() ? "" : "\nSkipped:\n" + errText));
                    },
                    ex -> showAlert("Multi-Venue Booking Failed", ex.getMessage())
            );
        }
    }

    @FXML
    public void handleCompareVenues() {
        List<Venue> selected = List.copyOf(venuesTable.getSelectionModel().getSelectedItems());
        if (selected.size() < 2) {
            showAlert("Compare Venues", "Select at least 2 venues in the table (Ctrl+Click) to compare.");
            return;
        }
        TableView<Venue> compareTable = new TableView<>();
        compareTable.setPrefSize(660, 260);
        TableColumn<Venue, String> cName = new TableColumn<>("Venue");
        cName.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getName()));
        cName.setPrefWidth(180);
        TableColumn<Venue, String> cType = new TableColumn<>("Type");
        cType.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getEventType()));
        cType.setPrefWidth(110);
        TableColumn<Venue, String> cLoc = new TableColumn<>("Location");
        cLoc.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getLocation()));
        cLoc.setPrefWidth(140);
        TableColumn<Venue, String> cCap = new TableColumn<>("Capacity");
        cCap.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getMaxCapacity())));
        cCap.setPrefWidth(80);
        TableColumn<Venue, String> cRate = new TableColumn<>("Rate/hr");
        cRate.setCellValueFactory(d -> new SimpleStringProperty(FormatUtil.currency(d.getValue().getHourlyRate())));
        cRate.setPrefWidth(100);
        compareTable.getColumns().addAll(List.of(cName, cType, cLoc, cCap, cRate));
        compareTable.getItems().setAll(selected);

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Venue Comparison");
        alert.setHeaderText("Comparing " + selected.size() + " Selected Venues");
        alert.getDialogPane().setContent(compareTable);
        alert.showAndWait();
    }

    @FXML
    public void handleEditProfile() {
        User u = SessionContext.getInstance().getCurrentUser();
        if (u == null) return;
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("My Profile");
        ButtonType saveBtn = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));

        TextField nameF = new TextField(u.getFullName());
        TextField emailF = new TextField(u.getEmail());
        TextField phoneF = new TextField(u.getPhone() != null ? u.getPhone() : "");
        PasswordField passF = new PasswordField();
        passF.setPromptText("Leave blank to keep current password");

        grid.add(new Label("Full Name:"), 0, 0); grid.add(nameF, 1, 0);
        grid.add(new Label("Email:"), 0, 1); grid.add(emailF, 1, 1);
        grid.add(new Label("Phone:"), 0, 2); grid.add(phoneF, 1, 2);
        grid.add(new Label("New Password:"), 0, 3); grid.add(passF, 1, 3);
        dialog.getDialogPane().setContent(grid);

        Optional<ButtonType> res = dialog.showAndWait();
        if (res.isPresent() && res.get() == saveBtn) {
            if (nameF.getText().isBlank() || emailF.getText().isBlank()) {
                showAlert("Validation Error", "Full name and email are required.");
                return;
            }
            if (!passF.getText().isBlank() && passF.getText().length() < 6) {
                showAlert("Validation Error", "New password must be at least 6 characters.");
                return;
            }
            try {
                u.setFullName(nameF.getText().trim());
                u.setEmail(emailF.getText().trim());
                u.setPhone(phoneF.getText().trim());
                userDAO.updateProfile(u, passF.getText());
                welcomeLabel.setText("Signed in as " + u.getFullName());
                auditDAO.log(u, "PROFILE_UPDATED", "Updated customer profile via Desktop");
                showAlert("Profile Updated", "Your profile has been saved.");
            } catch (Exception e) {
                showAlert("Update Error", e.getMessage());
            }
        }
    }

    @FXML
    public void handlePayBill() {
        Bill bill = myBillsTable.getSelectionModel().getSelectedItem();
        if (bill == null) return;
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Mark invoice " + bill.getInvoiceNumber() + " (" + FormatUtil.currency(bill.getTotalAmount()) + ") as PAID?",
                ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Confirm Payment Status");
        if (confirm.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) return;

        com.eventsphere.desktop.service.AsyncTaskUtil.runAsync(
                () -> {
                    billDAO.updatePaymentStatus(bill.getId(), "PAID");
                    return true;
                },
                ok -> loadBookingsAndBills(),
                e -> showAlert("Payment Error", e.getMessage())
        );
    }

    @FXML
    public void handleExportPdf() {
        Bill bill = myBillsTable.getSelectionModel().getSelectedItem();
        if (bill == null) {
            showAlert("Select Invoice", "Please select a bill to export.");
            return;
        }
        FileChooser fc = new FileChooser();
        fc.setTitle("Save PDF Invoice");
        fc.setInitialFileName(bill.getInvoiceNumber() + ".pdf");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF Files", "*.pdf"));
        File file = fc.showSaveDialog(myBillsTable.getScene().getWindow());
        if (file == null) return;

        com.eventsphere.desktop.service.AsyncTaskUtil.runAsync(
                () -> {
                    pdfService.exportBillPdf(bill, file);
                    return file;
                },
                saved -> pdfService.openInSystemViewer(saved),
                e -> showAlert("PDF Error", e.getMessage())
        );
    }

    @FXML
    public void handleMarkNotificationsRead() {
        User u = SessionContext.getInstance().getCurrentUser();
        if (u == null) return;
        com.eventsphere.desktop.service.AsyncTaskUtil.runAsync(
                () -> {
                    notificationDAO.markAllRead(u.getId(), u.getRole().name());
                    return true;
                },
                ok -> loadFavoritesAndNotifications(),
                e -> showAlert("Notification Error", e.getMessage())
        );
    }

    @FXML
    public void handleLogout() {
        SessionContext.getInstance().clear();
        try {
            EventSphereApp.showLogin();
        } catch (Exception e) {
            showAlert("Navigation Error", e.getMessage());
        }
    }

    private void loadBookingsAndBills() {
        User u = SessionContext.getInstance().getCurrentUser();
        if (u == null) return;
        com.eventsphere.desktop.service.AsyncTaskUtil.runAsync(
                () -> {
                    List<Booking> bookings = bookingDAO.findByCustomer(u.getId());
                    List<Bill> bills = billDAO.findByCustomer(u.getId());
                    return new Object[]{bookings, bills};
                },
                res -> {
                    @SuppressWarnings("unchecked") List<Booking> bookings = (List<Booking>) res[0];
                    @SuppressWarnings("unchecked") List<Bill> bills = (List<Bill>) res[1];
                    myBookingsTable.getItems().setAll(bookings);
                    myBillsTable.getItems().setAll(bills);
                },
                e -> showAlert("Load Error", "Failed to load bookings/bills: " + e.getMessage())
        );
    }

    private void loadFavoritesAndNotifications() {
        User u = SessionContext.getInstance().getCurrentUser();
        if (u == null) return;
        try {
            favoritesList.getItems().clear();
            for (Venue v : favoriteDAO.findFavoriteVenues(u.getId())) {
                favoritesList.getItems().add(v.getName() + " — " + v.getLocation() + " (" + FormatUtil.currency(v.getHourlyRate()) + "/hr)");
            }
            notificationsList.getItems().clear();
            for (Notification n : notificationDAO.findForUser(u.getId(), u.getRole().name())) {
                String tag = n.isRead() ? "[Read] " : "[NEW] ";
                notificationsList.getItems().add(tag + n.getTitle() + ": " + n.getMessage());
            }
        } catch (Exception ignored) {
        }
    }

    private Integer parseIntOrNull(String s) {
        try { return (s == null || s.isBlank()) ? null : Integer.parseInt(s.trim()); }
        catch (NumberFormatException e) { return null; }
    }

    private BigDecimal parseDecimalOrNull(String s) {
        try { return (s == null || s.isBlank()) ? null : new BigDecimal(s.trim()); }
        catch (NumberFormatException e) { return null; }
    }

    private void showAlert(String title, String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, msg, ButtonType.OK);
        a.setTitle(title);
        a.showAndWait();
    }
}

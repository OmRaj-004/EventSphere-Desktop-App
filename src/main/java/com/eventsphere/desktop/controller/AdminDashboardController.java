package com.eventsphere.desktop.controller;

import com.eventsphere.dao.*;
import com.eventsphere.desktop.EventSphereApp;
import com.eventsphere.desktop.SessionContext;
import com.eventsphere.desktop.service.CsvExportService;
import com.eventsphere.desktop.service.PdfInvoiceService;
import com.eventsphere.model.*;
import com.eventsphere.util.FormatUtil;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.stage.FileChooser;

import java.io.File;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class AdminDashboardController {

    @FXML private Label welcomeLabel;

    // Bookings
    @FXML private TableView<Booking> bookingsTable;
    @FXML private TableColumn<Booking, String> colABId;
    @FXML private TableColumn<Booking, String> colABEvent;
    @FXML private TableColumn<Booking, String> colABVenue;
    @FXML private TableColumn<Booking, String> colABCustomer;
    @FXML private TableColumn<Booking, String> colABDate;
    @FXML private TableColumn<Booking, String> colABTotal;
    @FXML private TableColumn<Booking, String> colABStatus;

    // Venues
    @FXML private TableView<Venue> adminVenuesTable;
    @FXML private TableColumn<Venue, String> colAVId;
    @FXML private TableColumn<Venue, String> colAVName;
    @FXML private TableColumn<Venue, String> colAVType;
    @FXML private TableColumn<Venue, String> colAVLocation;
    @FXML private TableColumn<Venue, String> colAVCap;
    @FXML private TableColumn<Venue, String> colAVRate;
    @FXML private TableColumn<Venue, String> colAVActive;

    // Users
    @FXML private ComboBox<User.Role> userRoleFilterCombo;
    @FXML private TableView<User> usersTable;
    @FXML private TableColumn<User, String> colUId;
    @FXML private TableColumn<User, String> colUUsername;
    @FXML private TableColumn<User, String> colUFullName;
    @FXML private TableColumn<User, String> colUEmail;
    @FXML private TableColumn<User, String> colUActive;

    // Promos
    @FXML private TextField promoCodeInput;
    @FXML private TextField promoDiscountInput;
    @FXML private TextField promoMaxUsesInput;
    @FXML private TableView<PromoCode> promosTable;
    @FXML private TableColumn<PromoCode, String> colPrCode;
    @FXML private TableColumn<PromoCode, String> colPrPct;
    @FXML private TableColumn<PromoCode, String> colPrUses;
    @FXML private TableColumn<PromoCode, String> colPrActive;

    // Feedback
    @FXML private TableView<Feedback> feedbackTable;
    @FXML private TableColumn<Feedback, String> colFbVenue;
    @FXML private TableColumn<Feedback, String> colFbCustomer;
    @FXML private TableColumn<Feedback, String> colFbRating;
    @FXML private TableColumn<Feedback, String> colFbComment;
    @FXML private TableColumn<Feedback, String> colFbMod;

    // Audit
    @FXML private TextField auditFilterField;
    @FXML private TableView<AuditLog> auditTable;
    @FXML private TableColumn<AuditLog, String> colAuTime;
    @FXML private TableColumn<AuditLog, String> colAuRole;
    @FXML private TableColumn<AuditLog, String> colAuUser;
    @FXML private TableColumn<AuditLog, String> colAuAction;
    @FXML private TableColumn<AuditLog, String> colAuDetails;

    private final BookingDAO bookingDAO = new BookingDAO();
    private final VenueDAO venueDAO = new VenueDAO();
    private final UserDAO userDAO = new UserDAO();
    private final PromoDAO promoDAO = new PromoDAO();
    private final FeedbackDAO feedbackDAO = new FeedbackDAO();
    private final AuditDAO auditDAO = new AuditDAO();
    private final CsvExportService csvService = new CsvExportService();
    private final PdfInvoiceService pdfService = new PdfInvoiceService();
    private List<AuditLog> cachedAuditLogs = new ArrayList<>();

    @FXML
    public void initialize() {
        User u = SessionContext.getInstance().getCurrentUser();
        welcomeLabel.setText("Admin: " + (u != null ? u.getFullName() : ""));

        userRoleFilterCombo.getItems().setAll(User.Role.CUSTOMER, User.Role.HOST, User.Role.ADMIN);
        userRoleFilterCombo.setValue(User.Role.CUSTOMER);

        setupTables();
        bookingsTable.setPlaceholder(new Label("No bookings found."));
        adminVenuesTable.setPlaceholder(new Label("No venues found."));
        usersTable.setPlaceholder(new Label("No users found for this role."));
        promosTable.setPlaceholder(new Label("No promo codes found."));
        feedbackTable.setPlaceholder(new Label("No customer feedback submitted yet."));
        auditTable.setPlaceholder(new Label("No audit log entries match your filter."));
        refreshAll();
    }

    private void setupTables() {
        colABId.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getId())));
        colABEvent.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getEventTitle()));
        colABVenue.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getVenueName()));
        colABCustomer.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCustomerName()));
        colABDate.setCellValueFactory(d -> new SimpleStringProperty(FormatUtil.date(d.getValue().getEventDate())));
        colABTotal.setCellValueFactory(d -> new SimpleStringProperty(FormatUtil.currency(d.getValue().getTotalAmount())));
        colABStatus.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStatus()));

        colAVId.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getId())));
        colAVName.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getName()));
        colAVType.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getEventType()));
        colAVLocation.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getLocation()));
        colAVCap.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getMaxCapacity())));
        colAVRate.setCellValueFactory(d -> new SimpleStringProperty(FormatUtil.currency(d.getValue().getHourlyRate())));
        colAVActive.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().isActive() ? "Yes" : "No"));

        colUId.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getId())));
        colUUsername.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getUsername()));
        colUFullName.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getFullName()));
        colUEmail.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getEmail()));
        colUActive.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().isActive() ? "Active" : "Disabled"));

        colPrCode.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCode()));
        colPrPct.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDiscountPercent() + "%"));
        colPrUses.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getUsedCount() + " / " + d.getValue().getMaxUses()));
        colPrActive.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().isActive() ? "Yes" : "No"));

        colFbVenue.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getVenueName()));
        colFbCustomer.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCustomerName()));
        colFbRating.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getRating())));
        colFbComment.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getComment()));
        colFbMod.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().isModerated() ? "Visible" : "Hidden"));

        colAuTime.setCellValueFactory(d -> new SimpleStringProperty(FormatUtil.dateTime(d.getValue().getCreatedAt())));
        colAuRole.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getActorRole()));
        colAuUser.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getActorUsername()));
        colAuAction.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getAction()));
        colAuDetails.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDetails()));
    }

    @FXML
    public void refreshAll() {
        User.Role role = userRoleFilterCombo.getValue();
        com.eventsphere.desktop.service.AsyncTaskUtil.runAsync(
                () -> {
                    List<Booking> bookings = bookingDAO.findAll();
                    List<Venue> venues = venueDAO.findAll();
                    List<User> users = role != null ? userDAO.findAllByRole(role) : List.of();
                    List<PromoCode> promos = promoDAO.findAll();
                    List<Feedback> fb = feedbackDAO.findAll();
                    List<AuditLog> logs = auditDAO.findRecent(100);
                    return new Object[]{bookings, venues, users, promos, fb, logs};
                },
                res -> {
                    @SuppressWarnings("unchecked") List<Booking> bookings = (List<Booking>) res[0];
                    @SuppressWarnings("unchecked") List<Venue> venues = (List<Venue>) res[1];
                    @SuppressWarnings("unchecked") List<User> users = (List<User>) res[2];
                    @SuppressWarnings("unchecked") List<PromoCode> promos = (List<PromoCode>) res[3];
                    @SuppressWarnings("unchecked") List<Feedback> fb = (List<Feedback>) res[4];
                    @SuppressWarnings("unchecked") List<AuditLog> logs = (List<AuditLog>) res[5];

                    bookingsTable.getItems().setAll(bookings);
                    adminVenuesTable.getItems().setAll(venues);
                    usersTable.getItems().setAll(users);
                    promosTable.getItems().setAll(promos);
                    feedbackTable.getItems().setAll(fb);
                    cachedAuditLogs = logs;
                    handleFilterAudit();
                },
                e -> showAlert("Database Error", e.getMessage())
        );
    }

    @FXML
    public void loadUsers() {
        User.Role role = userRoleFilterCombo.getValue();
        if (role == null) return;
        com.eventsphere.desktop.service.AsyncTaskUtil.runAsync(
                () -> userDAO.findAllByRole(role),
                users -> usersTable.getItems().setAll(users),
                ignored -> {}
        );
    }

    @FXML
    public void handleApproveBooking() {
        updateSelectedBooking("APPROVED");
    }

    @FXML
    public void handleCancelBooking() {
        Booking b = bookingsTable.getSelectionModel().getSelectedItem();
        if (b == null) return;
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Cancel booking #" + b.getId() + " (" + b.getEventTitle() + ")?", ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Confirm Booking Cancellation");
        if (confirm.showAndWait().orElse(ButtonType.NO) == ButtonType.YES) {
            updateSelectedBooking("CANCELLED");
        }
    }

    private void updateSelectedBooking(String status) {
        Booking b = bookingsTable.getSelectionModel().getSelectedItem();
        if (b == null) return;
        try {
            bookingDAO.updateStatus(b.getId(), status);
            auditDAO.log(SessionContext.getInstance().getCurrentUser(), "BOOKING_" + status, "Booking #" + b.getId());
            refreshAll();
        } catch (Exception e) {
            showAlert("Error", e.getMessage());
        }
    }

    @FXML
    public void handleToggleUserActive() {
        User selected = usersTable.getSelectionModel().getSelectedItem();
        if (selected == null) return;
        try {
            userDAO.setActive(selected.getRole(), selected.getId(), !selected.isActive());
            auditDAO.log(SessionContext.getInstance().getCurrentUser(), "USER_STATUS_TOGGLED",
                    selected.getRole() + " #" + selected.getId() + " -> " + !selected.isActive());
            loadUsers();
        } catch (Exception e) {
            showAlert("Error", e.getMessage());
        }
    }

    @FXML
    public void handleCreateUserDialog() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Create User");
        ButtonType createBtn = new ButtonType("Create", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(createBtn, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));

        ComboBox<User.Role> roleBox = new ComboBox<>();
        roleBox.getItems().setAll(User.Role.CUSTOMER, User.Role.HOST, User.Role.ADMIN);
        roleBox.setValue(userRoleFilterCombo.getValue());
        TextField usernameF = new TextField();
        TextField fullNameF = new TextField();
        TextField emailF = new TextField();
        PasswordField passF = new PasswordField();

        grid.add(new Label("Role:"), 0, 0); grid.add(roleBox, 1, 0);
        grid.add(new Label("Username:"), 0, 1); grid.add(usernameF, 1, 1);
        grid.add(new Label("Full Name:"), 0, 2); grid.add(fullNameF, 1, 2);
        grid.add(new Label("Email:"), 0, 3); grid.add(emailF, 1, 3);
        grid.add(new Label("Password:"), 0, 4); grid.add(passF, 1, 4);
        dialog.getDialogPane().setContent(grid);

        Optional<ButtonType> res = dialog.showAndWait();
        if (res.isPresent() && res.get() == createBtn) {
            try {
                User u = new User();
                u.setRole(roleBox.getValue());
                u.setUsername(usernameF.getText());
                u.setFullName(fullNameF.getText());
                u.setEmail(emailF.getText());
                userDAO.createUser(u, passF.getText());
                auditDAO.log(SessionContext.getInstance().getCurrentUser(), "ADMIN_CREATED_USER",
                        u.getRole() + " " + u.getUsername());
                loadUsers();
            } catch (Exception e) {
                showAlert("Create User Failed", e.getMessage());
            }
        }
    }

    @FXML
    public void handleAddPromo() {
        try {
            PromoCode p = new PromoCode();
            p.setCode(promoCodeInput.getText());
            p.setDiscountPercent(new BigDecimal(promoDiscountInput.getText().trim()));
            p.setMaxUses(Integer.parseInt(promoMaxUsesInput.getText().trim()));
            p.setActive(true);
            promoDAO.insert(p);
            promoCodeInput.clear();
            promoDiscountInput.clear();
            promoMaxUsesInput.clear();
            refreshAll();
        } catch (Exception e) {
            showAlert("Promo Error", e.getMessage());
        }
    }

    @FXML
    public void handleTogglePromoActive() {
        PromoCode p = promosTable.getSelectionModel().getSelectedItem();
        if (p == null) return;
        try {
            promoDAO.setActive(p.getId(), !p.isActive());
            auditDAO.log(SessionContext.getInstance().getCurrentUser(), "PROMO_TOGGLED",
                    p.getCode() + " -> " + !p.isActive());
            refreshAll();
        } catch (Exception e) {
            showAlert("Promo Error", e.getMessage());
        }
    }

    @FXML
    public void handleCreateVenueDialog() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Add Platform Venue");
        ButtonType createBtn = new ButtonType("Create", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(createBtn, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));

        TextField nameF = new TextField();
        TextField typeF = new TextField("Conference");
        TextField locF = new TextField();
        TextField capF = new TextField("200");
        TextField rateF = new TextField("150.00");
        TextArea descF = new TextArea();
        descF.setPrefRowCount(3);

        grid.add(new Label("Name:"), 0, 0); grid.add(nameF, 1, 0);
        grid.add(new Label("Type:"), 0, 1); grid.add(typeF, 1, 1);
        grid.add(new Label("Location:"), 0, 2); grid.add(locF, 1, 2);
        grid.add(new Label("Max Capacity:"), 0, 3); grid.add(capF, 1, 3);
        grid.add(new Label("Hourly Rate (₹):"), 0, 4); grid.add(rateF, 1, 4);
        grid.add(new Label("Description:"), 0, 5); grid.add(descF, 1, 5);
        dialog.getDialogPane().setContent(grid);

        Optional<ButtonType> res = dialog.showAndWait();
        if (res.isPresent() && res.get() == createBtn) {
            try {
                Venue v = new Venue();
                v.setName(nameF.getText().trim());
                v.setEventType(typeF.getText().trim());
                v.setLocation(locF.getText().trim());
                v.setMaxCapacity(Integer.parseInt(capF.getText().trim()));
                v.setHourlyRate(new BigDecimal(rateF.getText().trim()));
                v.setDescription(descF.getText().trim());
                v.setActive(true);
                venueDAO.insert(v);
                auditDAO.log(SessionContext.getInstance().getCurrentUser(), "ADMIN_CREATED_VENUE", v.getName());
                refreshAll();
            } catch (Exception e) {
                showAlert("Create Venue Failed", e.getMessage());
            }
        }
    }

    @FXML
    public void handleToggleVenueActive() {
        Venue v = adminVenuesTable.getSelectionModel().getSelectedItem();
        if (v == null) return;
        try {
            v.setActive(!v.isActive());
            venueDAO.update(v);
            auditDAO.log(SessionContext.getInstance().getCurrentUser(), "ADMIN_TOGGLED_VENUE",
                    v.getName() + " -> " + v.isActive());
            refreshAll();
        } catch (Exception e) {
            showAlert("Venue Error", e.getMessage());
        }
    }

    @FXML
    public void handleDeleteVenue() {
        Venue v = adminVenuesTable.getSelectionModel().getSelectedItem();
        if (v == null) return;
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete venue '" + v.getName() + "'?", ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Confirm Venue Deletion");
        if (confirm.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) return;
        try {
            venueDAO.delete(v.getId());
            auditDAO.log(SessionContext.getInstance().getCurrentUser(), "ADMIN_DELETED_VENUE", v.getName());
            refreshAll();
        } catch (Exception e) {
            showAlert("Delete Venue Error", e.getMessage());
        }
    }

    @FXML
    public void handleFilterAudit() {
        String q = auditFilterField != null && auditFilterField.getText() != null
                ? auditFilterField.getText().trim().toLowerCase() : "";
        if (q.isEmpty()) {
            auditTable.getItems().setAll(cachedAuditLogs);
            return;
        }
        List<AuditLog> filtered = new ArrayList<>();
        for (AuditLog a : cachedAuditLogs) {
            String action = a.getAction() != null ? a.getAction().toLowerCase() : "";
            String details = a.getDetails() != null ? a.getDetails().toLowerCase() : "";
            String user = a.getActorUsername() != null ? a.getActorUsername().toLowerCase() : "";
            if (action.contains(q) || details.contains(q) || user.contains(q)) {
                filtered.add(a);
            }
        }
        auditTable.getItems().setAll(filtered);
    }

    @FXML
    public void handleToggleFeedback() {
        Feedback f = feedbackTable.getSelectionModel().getSelectedItem();
        if (f == null) return;
        try {
            feedbackDAO.setModerated(f.getId(), !f.isModerated());
            refreshAll();
        } catch (Exception e) {
            showAlert("Error", e.getMessage());
        }
    }

    @FXML
    public void handleExportCsv() {
        FileChooser fc = new FileChooser();
        fc.setInitialFileName("eventsphere_bookings.csv");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
        File f = fc.showSaveDialog(bookingsTable.getScene().getWindow());
        if (f == null) return;
        List<Booking> snapshot = List.copyOf(bookingsTable.getItems());
        com.eventsphere.desktop.service.AsyncTaskUtil.runAsync(
                () -> {
                    csvService.exportBookingsCsv(snapshot, f);
                    return f;
                },
                saved -> showAlert("Export Complete", "Saved CSV to " + saved.getAbsolutePath()),
                e -> showAlert("CSV Error", e.getMessage())
        );
    }

    @FXML
    public void handleExportPdf() {
        FileChooser fc = new FileChooser();
        fc.setInitialFileName("eventsphere_bookings_report.pdf");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF Files", "*.pdf"));
        File f = fc.showSaveDialog(bookingsTable.getScene().getWindow());
        if (f == null) return;
        List<Booking> snapshot = List.copyOf(bookingsTable.getItems());
        com.eventsphere.desktop.service.AsyncTaskUtil.runAsync(
                () -> {
                    pdfService.exportBookingsReport(snapshot, f);
                    return f;
                },
                saved -> pdfService.openInSystemViewer(saved),
                e -> showAlert("PDF Error", e.getMessage())
        );
    }

    @FXML
    public void handleLogout() {
        SessionContext.getInstance().clear();
        try {
            EventSphereApp.showLogin();
        } catch (Exception ignored) {
        }
    }

    private void showAlert(String title, String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, msg, ButtonType.OK);
        a.setTitle(title);
        a.showAndWait();
    }
}

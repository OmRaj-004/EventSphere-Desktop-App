package com.eventsphere.desktop.controller;

import com.eventsphere.dao.AuditDAO;
import com.eventsphere.dao.UserDAO;
import com.eventsphere.desktop.EventSphereApp;
import com.eventsphere.desktop.SessionContext;
import com.eventsphere.desktop.service.AsyncTaskUtil;
import com.eventsphere.model.User;
import com.eventsphere.util.DBUtil;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;

import java.util.Optional;

public class LoginController {

    @FXML private Label dbStatusLabel;
    @FXML private ComboBox<User.Role> roleCombo;
    @FXML private TextField loginUsernameField;
    @FXML private PasswordField loginPasswordField;
    @FXML private TextField loginVisiblePasswordField;
    @FXML private CheckBox showPasswordChk;
    @FXML private Button loginBtn;
    @FXML private Label loginMessageLabel;

    @FXML private TextField regFullNameField;
    @FXML private TextField regEmailField;
    @FXML private PasswordField regPasswordField;
    @FXML private Button registerBtn;
    @FXML private Label regMessageLabel;

    @FXML private ComboBox<User.Role> resetRoleCombo;
    @FXML private TextField resetEmailField;
    @FXML private TextField resetTokenField;
    @FXML private PasswordField resetNewPasswordField;
    @FXML private Label resetMessageLabel;

    private final UserDAO userDAO = new UserDAO();
    private final AuditDAO auditDAO = new AuditDAO();

    @FXML
    public void initialize() {
        roleCombo.getItems().setAll(User.Role.CUSTOMER, User.Role.HOST, User.Role.ADMIN);
        roleCombo.setValue(User.Role.CUSTOMER);

        resetRoleCombo.getItems().setAll(User.Role.CUSTOMER, User.Role.HOST, User.Role.ADMIN);
        resetRoleCombo.setValue(User.Role.CUSTOMER);

        loginVisiblePasswordField.textProperty().bindBidirectional(loginPasswordField.textProperty());
        checkDatabaseAsync();
    }

    @FXML
    public void handleToggleShowPassword() {
        boolean show = showPasswordChk.isSelected();
        loginVisiblePasswordField.setVisible(show);
        loginVisiblePasswordField.setManaged(show);
        loginPasswordField.setVisible(!show);
        loginPasswordField.setManaged(!show);
    }

    private void checkDatabaseAsync() {
        dbStatusLabel.setText("DB: Connecting...");
        dbStatusLabel.setStyle("-fx-text-fill: #cbd5e1;");
        AsyncTaskUtil.runAsync(
                DBUtil::testConnection,
                ok -> {
                    if (ok) {
                        dbStatusLabel.setText("DB: Connected");
                        dbStatusLabel.setStyle("-fx-text-fill: #34d399; -fx-font-weight: bold;");
                    } else {
                        dbStatusLabel.setText("DB: Disconnected");
                        dbStatusLabel.setStyle("-fx-text-fill: #f87171; -fx-font-weight: bold;");
                    }
                },
                err -> {
                    dbStatusLabel.setText("DB: Disconnected");
                    dbStatusLabel.setStyle("-fx-text-fill: #f87171; -fx-font-weight: bold;");
                }
        );
    }

    @FXML
    public void handleLogin() {
        String userOrEmail = loginUsernameField.getText();
        String pass = loginPasswordField.getText();
        User.Role role = roleCombo.getValue();

        if (userOrEmail == null || userOrEmail.isBlank() || pass == null || pass.isBlank()) {
            setError(loginMessageLabel, "Please enter email/name and password.");
            return;
        }

        loginBtn.setDisable(true);
        loginMessageLabel.setText("Signing in...");
        loginMessageLabel.getStyleClass().removeAll("status-ok", "status-err");

        AsyncTaskUtil.runAsync(
                () -> {
                    Optional<User> userOpt = userDAO.authenticate(userOrEmail.trim(), pass, role);
                    if (userOpt.isEmpty()) {
                        auditDAO.log(null, "LOGIN_FAILED", "Role=" + role);
                        return Optional.<User>empty();
                    }
                    User user = userOpt.get();
                    auditDAO.log(user, "LOGIN_SUCCESS", "Desktop login as " + role);
                    return Optional.of(user);
                },
                userOpt -> {
                    loginBtn.setDisable(false);
                    if (userOpt.isEmpty()) {
                        setError(loginMessageLabel, "Invalid credentials.");
                        return;
                    }
                    User user = userOpt.get();
                    SessionContext.getInstance().setCurrentUser(user);
                    try {
                        switch (role) {
                            case CUSTOMER -> EventSphereApp.showCustomerDashboard();
                            case HOST -> EventSphereApp.showHostDashboard();
                            case ADMIN -> EventSphereApp.showAdminDashboard();
                        }
                    } catch (Exception e) {
                        setError(loginMessageLabel, "Unable to open dashboard: " + e.getMessage());
                    }
                },
                err -> {
                    loginBtn.setDisable(false);
                    setError(loginMessageLabel, "Login error: " + err.getMessage());
                }
        );
    }

    @FXML
    public void handleRegister() {
        String fullName = regFullNameField.getText();
        String email = regEmailField.getText();
        String pass = regPasswordField.getText();

        if (fullName == null || fullName.isBlank() || email == null || !email.contains("@") || pass == null || pass.length() < 6) {
            setError(regMessageLabel, "Enter full name, a valid email, and a password of at least 6 characters.");
            return;
        }

        registerBtn.setDisable(true);
        AsyncTaskUtil.runAsync(
                () -> {
                    User created = userDAO.registerCustomer(email, email, fullName, null, pass);
                    auditDAO.log(created, "CUSTOMER_REGISTERED", "New customer account created via Desktop");
                    return created;
                },
                created -> {
                    registerBtn.setDisable(false);
                    setSuccess(regMessageLabel, "Account created for " + created.getEmail() + ". You can now sign in.");
                    regFullNameField.clear();
                    regEmailField.clear();
                    regPasswordField.clear();
                },
                err -> {
                    registerBtn.setDisable(false);
                    setError(regMessageLabel, "Registration failed: " + err.getMessage());
                }
        );
    }

    @FXML
    public void handlePasswordReset() {
        String email = resetEmailField.getText();
        User.Role role = resetRoleCombo.getValue();
        if (email == null || email.isBlank() || !email.contains("@")) {
            setError(resetMessageLabel, "Enter a valid registered email.");
            return;
        }
        AsyncTaskUtil.runAsync(
                () -> {
                    String token = userDAO.createPasswordResetToken(email, role);
                    auditDAO.log(null, "PASSWORD_RESET_REQUEST", "Role=" + role);
                    return token;
                },
                token -> {
                    resetTokenField.setText(token);
                    setSuccess(resetMessageLabel, "Reset token created (expires in 2h) and filled below.");
                },
                err -> setError(resetMessageLabel, "Error creating reset token: " + err.getMessage())
        );
    }

    @FXML
    public void handleCompletePasswordReset() {
        String token = resetTokenField.getText();
        String newPass = resetNewPasswordField.getText();
        if (token == null || token.isBlank() || newPass == null || newPass.length() < 6) {
            setError(resetMessageLabel, "Enter a valid reset token and a new password (>= 6 chars).");
            return;
        }
        AsyncTaskUtil.runAsync(
                () -> {
                    boolean ok = userDAO.resetPasswordWithToken(token.trim(), newPass);
                    if (ok) {
                        auditDAO.log(null, "PASSWORD_RESET_COMPLETED", "Token redeemed via Desktop");
                    }
                    return ok;
                },
                ok -> {
                    if (ok) {
                        resetTokenField.clear();
                        resetNewPasswordField.clear();
                        setSuccess(resetMessageLabel, "Password updated! You can now sign in.");
                    } else {
                        setError(resetMessageLabel, "Invalid, expired, or already-used reset token.");
                    }
                },
                err -> setError(resetMessageLabel, "Reset failed: " + err.getMessage())
        );
    }

    @FXML
    public void handleDbSettings() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("PostgreSQL Connection Settings");
        dialog.setHeaderText("Configure EventSphere Database Connection");

        ButtonType saveBtn = new ButtonType("Save & Test", ButtonBar.ButtonData.OK_DONE);
        ButtonType initBtn = new ButtonType("Save & Init Schema", ButtonBar.ButtonData.APPLY);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, initBtn, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));

        TextField urlField = new TextField(DBUtil.getJdbcUrl());
        urlField.setPrefWidth(340);
        TextField userField = new TextField(DBUtil.getUsername());
        PasswordField passField = new PasswordField();
        passField.setPromptText("Enter PostgreSQL password");

        grid.add(new Label("JDBC URL:"), 0, 0);
        grid.add(urlField, 1, 0);
        grid.add(new Label("Username:"), 0, 1);
        grid.add(userField, 1, 1);
        grid.add(new Label("Password:"), 0, 2);
        grid.add(passField, 1, 2);

        dialog.getDialogPane().setContent(grid);

        Optional<ButtonType> res = dialog.showAndWait();
        if (res.isPresent() && (res.get() == saveBtn || res.get() == initBtn)) {
            DBUtil.configure(urlField.getText().trim(), userField.getText().trim(), passField.getText());
            if (res.get() == initBtn) {
                Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                        "Initialize missing tables using sql/schema.sql? Existing tables will not be dropped.",
                        ButtonType.YES, ButtonType.NO);
                confirm.setTitle("Confirm Schema Initialization");
                if (confirm.showAndWait().orElse(ButtonType.NO) == ButtonType.YES) {
                    AsyncTaskUtil.runAsync(
                            () -> {
                                DBUtil.initializeSchemaIfNeeded();
                                return true;
                            },
                            ok -> setSuccess(loginMessageLabel, "Database schema initialized successfully."),
                            ex -> setError(loginMessageLabel, "Schema init failed: " + ex.getMessage())
                    );
                }
            }
            checkDatabaseAsync();
        }
    }

    private void setError(Label label, String msg) {
        label.setText(msg);
        label.getStyleClass().removeAll("status-ok");
        if (!label.getStyleClass().contains("status-err")) label.getStyleClass().add("status-err");
    }

    private void setSuccess(Label label, String msg) {
        label.setText(msg);
        label.getStyleClass().removeAll("status-err");
        if (!label.getStyleClass().contains("status-ok")) label.getStyleClass().add("status-ok");
    }
}

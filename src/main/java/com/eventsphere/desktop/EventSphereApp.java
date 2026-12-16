package com.eventsphere.desktop;

import com.eventsphere.desktop.service.AsyncTaskUtil;
import com.eventsphere.util.DBUtil;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;

public class EventSphereApp extends Application {

    private static Stage primaryStage;

    @Override
    public void start(Stage stage) throws IOException {
        primaryStage = stage;
        primaryStage.setTitle("EventSphere Desktop — Event & Venue Platform");
        primaryStage.setMinWidth(860);
        primaryStage.setMinHeight(600);
        showLogin();
        primaryStage.show();
    }

    public static void showLogin() throws IOException {
        loadScene("/fxml/login.fxml", 900, 620, false);
    }

    public static void showCustomerDashboard() throws IOException {
        loadScene("/fxml/customer_dashboard.fxml", 1240, 780, true);
    }

    public static void showHostDashboard() throws IOException {
        loadScene("/fxml/host_dashboard.fxml", 1220, 760, true);
    }

    public static void showAdminDashboard() throws IOException {
        loadScene("/fxml/admin_dashboard.fxml", 1240, 780, true);
    }

    private static void loadScene(String fxmlPath, double defaultWidth, double defaultHeight, boolean preserveSize) throws IOException {
        URL url = EventSphereApp.class.getResource(fxmlPath);
        if (url == null) {
            throw new IOException("FXML resource not found: " + fxmlPath);
        }
        Parent root = FXMLLoader.load(url);
        Scene existing = primaryStage.getScene();
        if (existing == null) {
            Scene scene = new Scene(root, defaultWidth, defaultHeight);
            URL css = EventSphereApp.class.getResource("/css/styles.css");
            if (css != null) {
                scene.getStylesheets().add(css.toExternalForm());
            }
            primaryStage.setScene(scene);
            primaryStage.centerOnScreen();
        } else {
            existing.setRoot(root);
            if (!preserveSize && !primaryStage.isMaximized()) {
                primaryStage.setWidth(defaultWidth);
                primaryStage.setHeight(defaultHeight);
                primaryStage.centerOnScreen();
            } else if (preserveSize && !primaryStage.isMaximized() && primaryStage.getWidth() < defaultWidth) {
                primaryStage.setWidth(defaultWidth);
                primaryStage.setHeight(defaultHeight);
                primaryStage.centerOnScreen();
            }
        }
    }

    @Override
    public void stop() {
        AsyncTaskUtil.shutdown();
        DBUtil.close();
    }

    public static void main(String[] args) {
        launch(args);
    }
}

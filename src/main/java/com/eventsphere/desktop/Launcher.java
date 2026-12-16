package com.eventsphere.desktop;

import java.util.logging.Level;
import java.util.logging.Logger;

public class Launcher {
    private static final Logger JAVAFX_LOGGER = Logger.getLogger("javafx");

    public static void main(String[] args) {
        // Running JavaFX on the classpath is required on JDK 26 because javafx.web references removed jdk.jsobject.
        JAVAFX_LOGGER.setLevel(Level.SEVERE);
        EventSphereApp.main(args);
    }
}

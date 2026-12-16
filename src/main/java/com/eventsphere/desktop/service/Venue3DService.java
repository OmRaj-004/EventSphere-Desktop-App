package com.eventsphere.desktop.service;

import com.eventsphere.model.Venue;
import com.eventsphere.model.VenueHotspot;
import javafx.concurrent.Worker;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;

import java.net.URL;
import java.util.List;

public class Venue3DService {
    private static final String PROP_INITIALIZED = "eventsphere.3d.initialized";
    private static final String PROP_PENDING_SCRIPT = "eventsphere.3d.pendingScript";

    public void loadVenueInWebView(WebView webView, Venue venue, List<VenueHotspot> hotspots) {
        WebEngine engine = webView.getEngine();
        URL htmlUrl = getClass().getResource("/web/venue-3d.html");
        if (htmlUrl == null) {
            engine.loadContent("<html><body style='background:#0f172a;color:#e2e8f0;font-family:sans-serif;padding:24px;'>3D Viewer asset not found.</body></html>");
            return;
        }

        String modelUrl = venue != null && venue.getModelUrl() != null ? venue.getModelUrl() : "";
        String venueName = venue != null ? venue.getName() : "Venue";
        String hotspotsJson = toHotspotsJson(hotspots);
        String script = String.format(
                "if (window.loadEventSphereVenue) { window.loadEventSphereVenue(%s, %s, %s); }",
                jsString(venueName),
                jsString(modelUrl),
                hotspotsJson
        );

        boolean initialized = Boolean.TRUE.equals(webView.getProperties().get(PROP_INITIALIZED));
        if (!initialized) {
            webView.getProperties().put(PROP_INITIALIZED, Boolean.TRUE);
            webView.getProperties().put(PROP_PENDING_SCRIPT, script);
            engine.getLoadWorker().stateProperty().addListener((obs, oldState, newState) -> {
                if (newState == Worker.State.SUCCEEDED) {
                    Object pending = webView.getProperties().get(PROP_PENDING_SCRIPT);
                    if (pending instanceof String s) {
                        engine.executeScript(s);
                    }
                }
            });
            engine.load(htmlUrl.toExternalForm());
        } else {
            webView.getProperties().put(PROP_PENDING_SCRIPT, script);
            if (engine.getLoadWorker().getState() == Worker.State.SUCCEEDED) {
                engine.executeScript(script);
            }
        }
    }

    public void toggleLayer(WebView webView, String layer, boolean visible) {
        try {
            if (webView.getEngine().getLoadWorker().getState() == Worker.State.SUCCEEDED) {
                webView.getEngine().executeScript(
                        String.format("if (window.toggleVenueLayer) { window.toggleVenueLayer(%s, %s); }",
                                jsString(layer), visible)
                );
            }
        } catch (Exception ignored) {
        }
    }

    private String toHotspotsJson(List<VenueHotspot> hotspots) {
        if (hotspots == null || hotspots.isEmpty()) {
            return "[]";
        }
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < hotspots.size(); i++) {
            VenueHotspot h = hotspots.get(i);
            if (i > 0) sb.append(",");
            sb.append("{")
                    .append("\"label\":").append(jsString(h.getLabel())).append(",")
                    .append("\"layer\":").append(jsString(h.getLayer())).append(",")
                    .append("\"x\":").append(h.getPosX()).append(",")
                    .append("\"y\":").append(h.getPosY()).append(",")
                    .append("\"z\":").append(h.getPosZ()).append(",")
                    .append("\"description\":").append(jsString(h.getDescription()))
                    .append("}");
        }
        sb.append("]");
        return sb.toString();
    }

    private String jsString(String s) {
        if (s == null) return "\"\"";
        return "\"" + s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "") + "\"";
    }
}

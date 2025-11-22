package com.om.assignmentapp.model;

import com.google.gson.annotations.SerializedName;
import java.util.UUID;

/**
 * Stop model: tolerant to lat/lng being either number or string in the JSON.
 * Keeps raw API id intact, but provides a uniqueId combining type + id for internal maps.
 */
public class Stop {
    @SerializedName("id")
    private String id;

    @SerializedName("name")
    private String name;

    // Use String to accept both numeric and string lat/lng from JSON
    @SerializedName("lat")
    private String lat;

    @SerializedName("lng")
    private String lng;

    @SerializedName("next_stop")
    private String nextStop;

    @SerializedName("type")
    private String type;

    // UI-only: human-readable distance text
    private String distanceText;

    // UI-only: raw meters (useful for sorting)
    private transient float distanceMeters = Float.MAX_VALUE;

    // --- Getters ---
    public String getId() { return id; }
    public String getName() { return name; }

    // Return parsed double value; 0.0 if parsing fails
    public double getLat() {
        if (lat == null) return 0.0;
        try {
            return Double.parseDouble(lat.trim());
        } catch (Exception e) {
            return 0.0;
        }
    }

    public double getLng() {
        if (lng == null) return 0.0;
        try {
            return Double.parseDouble(lng.trim());
        } catch (Exception e) {
            return 0.0;
        }
    }

    public String getType() { return type; }
    public String getNextStop() { return nextStop; }
    public String getDistanceText() { return distanceText; }
    public float getDistanceMeters() { return distanceMeters; }

    // --- Setters ---
    public void setId(String id) { this.id = id; }
    public void setDistanceText(String distanceText) { this.distanceText = distanceText; }
    public void setType(String type) { this.type = type; }
    public void setDistanceMeters(float meters) { this.distanceMeters = meters; }

    /**
     * Internal unique id used as markerMap key.
     * We keep original API id intact and only prefix here for internal use.
     */
    public String getUniqueId() {
        String t = (type == null) ? "unknown" : type.toLowerCase().trim();
        String baseId = (id == null || id.trim().isEmpty()) ? UUID.randomUUID().toString() : id.trim();
        return t + "_" + baseId;
    }
}

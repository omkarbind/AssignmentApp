# Android Hiring Assignment - Bus & Metro Stops App

## Description
This is a simple Android app that fetches bus and metro stops from public APIs and displays them on Google Maps and a bottom sheet list. The app dynamically updates visible stops based on map camera position and zoom level, showing the distance from the device location.

## Features
1. Fetches bus and metro stops from:
    - Bus stops: `https://chartr-in.github.io/test-api/bus_stops.json`
    - Metro stops: `https://chartr-in.github.io/test-api/metro_stops.json`
2. Displays stops on Google Map with distinct markers:
    - Bus stops → bus icon
    - Metro stops → metro icon
3. Bottom sheet shows a RecyclerView listing currently visible stops.
4. Dynamically filters stops based on:
    - Camera position
    - Zoom level
5. Calculates distance from the device to each stop (or camera center if location not available).
6. Handles runtime location permission.
7. Robust JSON parsing: skips malformed stops to prevent crashes.

## Libraries Used
- [Retrofit 2](https://square.github.io/retrofit/) for network calls
- [OkHttp](https://square.github.io/okhttp/) as HTTP client
- [Gson](https://github.com/google/gson) for JSON parsing
- Google Maps SDK for Android
- Material Components for BottomSheetBehavior

## How it works

### Vicinity & Zoom Logic
- The app listens to `GoogleMap.OnCameraIdleListener`.
- Filters stops based on map visible bounds.
- Zoom-based filtering:
    - **Zoom ≥ 15:** Show stops within 1–2 km radius
    - **Zoom 12–14:** Show stops within 5 km radius
    - **Zoom < 12:** Show only N closest stops to avoid clutter
- Updates markers and bottom sheet list in real-time.

### Distance Calculation
- Uses `Location.distanceBetween()` method to compute approximate distance in meters from the user’s current location to each stop.

## How to Build & Run
1. Clone or download the project.
2. Open in Android Studio.
3. Add your **Google Maps API key** in `AndroidManifest.xml`:
```xml
<meta-data
    android:name="com.google.android.geo.API_KEY"
    android:value="YOUR_API_KEY"/>

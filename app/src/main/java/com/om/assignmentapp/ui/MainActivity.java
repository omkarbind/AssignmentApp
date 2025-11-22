package com.om.assignmentapp.ui;

import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.util.Log;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.*;
import com.google.android.gms.maps.model.*;

import com.om.assignmentapp.R;
import com.om.assignmentapp.model.Stop;
import com.om.assignmentapp.repository.StopRepository;

import java.util.*;

public class MainActivity extends AppCompatActivity implements OnMapReadyCallback, GoogleMap.OnCameraIdleListener {

    private static final String TAG = "MainActivity";

    private GoogleMap mMap;
    private ProgressBar progress;
    private TextView tvCount;
    private RecyclerView rvStops;
    private StopsAdapter adapter;

    private StopRepository repository;

    private List<Stop> allStops = new ArrayList<>();
    private List<Stop> visibleStops = new ArrayList<>();
    private final Map<String, Marker> markerMap = new HashMap<>();

    private FusedLocationProviderClient fusedLocationClient;
    private Location lastKnownLocation;

    private ActivityResultLauncher<String> permissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvCount = findViewById(R.id.tv_count);
        progress = findViewById(R.id.progress);
        rvStops = findViewById(R.id.rv_stops);

        rvStops.setLayoutManager(new LinearLayoutManager(this));
        adapter = new StopsAdapter(visibleStops, stop -> {
            Marker m = markerMap.get(stop.getUniqueId());
            if (m != null) {
                mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(m.getPosition(), 17f));
                m.showInfoWindow();
            }
        });
        rvStops.setAdapter(adapter);

        repository = new StopRepository();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        permissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                granted -> { if (granted) enableMyLocation(); else
                    Toast.makeText(this, "Location permission needed for distance.", Toast.LENGTH_LONG).show(); }
        );

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.map);
        if (mapFragment != null) mapFragment.getMapAsync(this);

        fetchStops();
    }

    private void fetchStops() {
        progress.setVisibility(android.view.View.VISIBLE);
        repository.fetchStops(new StopRepository.CallbackListener() {
            @Override
            public void onSuccess(List<Stop> stops) {
                progress.setVisibility(android.view.View.GONE);
                allStops = stops != null ? stops : new ArrayList<>();
                Log.i(TAG, "Fetched stops total: " + allStops.size());
                if (mMap != null) filterAndShow();
            }

            @Override
            public void onError(Throwable t) {
                progress.setVisibility(android.view.View.GONE);
                Toast.makeText(MainActivity.this, "Data Fetch Failed: " + t.getMessage(), Toast.LENGTH_LONG).show();
                Log.e(TAG, "fetch error", t);
            }
        });
    }

    @Override
    public void onMapReady(GoogleMap googleMap) {
        mMap = googleMap;
        mMap.setOnCameraIdleListener(this);
        mMap.getUiSettings().setZoomControlsEnabled(true);

        LatLng initialBusLocation = new LatLng(28.717916, 77.06395);
        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(initialBusLocation, 14f));

        checkPermission();

        if (!allStops.isEmpty()) filterAndShow();
    }

    private void checkPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) enableMyLocation();
        else permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION);
    }

    private void enableMyLocation() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {

            mMap.setMyLocationEnabled(true);
            fusedLocationClient.getLastLocation().addOnSuccessListener(loc -> {
                if (loc != null) {
                    lastKnownLocation = loc;
                    computeDistances(visibleStops, new LatLng(loc.getLatitude(), loc.getLongitude()));
                    adapter.notifyDataSetChanged();
                }
            });
        }
    }

    @Override
    public void onCameraIdle() {
        filterAndShow();
    }

    private void filterAndShow() {
        if (mMap == null || allStops.isEmpty()) return;

        CameraPosition cp = mMap.getCameraPosition();
        LatLng center = cp.target;
        float zoom = cp.zoom;

        List<Stop> filtered = new ArrayList<>();

        if (zoom >= 15f) applyRadiusFilter(center, 2000, filtered, allStops);
        else if (zoom >= 12f) applyRadiusFilter(center, 5000, filtered, allStops);
        else applyBoundsFilter(filtered, allStops);

        computeDistances(filtered, center);

        if (zoom < 12f && filtered.size() > 200) {
            filtered.sort(Comparator.comparingDouble(Stop::getDistanceMeters));
            filtered = new ArrayList<>(filtered.subList(0, 200));
        }

        visibleStops = filtered;
        updateMarkers(filtered);
        adapter.updateList(visibleStops);
        tvCount.setText("Showing " + filtered.size() + " stops");
    }

    private void applyBoundsFilter(List<Stop> out, List<Stop> sourceList) {
        LatLngBounds bounds = mMap.getProjection().getVisibleRegion().latLngBounds;
        for (Stop s : sourceList) {
            LatLng p = new LatLng(s.getLat(), s.getLng());
            if (bounds.contains(p)) out.add(s);
        }
    }

    private void applyRadiusFilter(LatLng center, double radius, List<Stop> out, List<Stop> sourceList) {
        for (Stop s : sourceList) {
            float[] r = new float[1];
            Location.distanceBetween(center.latitude, center.longitude, s.getLat(), s.getLng(), r);
            if (r[0] <= radius) out.add(s);
        }
    }

    private void updateMarkers(List<Stop> filtered) {
        Set<String> newKeys = new HashSet<>();
        for (Stop s : filtered) newKeys.add(s.getUniqueId());

        // remove old
        markerMap.entrySet().removeIf(entry -> {
            if (!newKeys.contains(entry.getKey())) {
                entry.getValue().remove();
                return true;
            }
            return false;
        });

        // add new
        for (Stop s : filtered) {
            String key = s.getUniqueId();
            Marker existing = markerMap.get(key);
            LatLng pos = new LatLng(s.getLat(), s.getLng());

            if (existing == null) {
                MarkerOptions mo = new MarkerOptions().position(pos).title(s.getName());
                if ("metro".equalsIgnoreCase(s.getType()))
                    mo.icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE));
                else mo.icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_ORANGE));

                Marker m = mMap.addMarker(mo);
                if (m != null) {
                    m.setSnippet(s.getDistanceText() + " • " + s.getType().toUpperCase());
                    markerMap.put(key, m);
                }
            } else {
                existing.setSnippet(s.getDistanceText() + " • " + s.getType().toUpperCase());
            }
        }
    }

    private void computeDistances(List<Stop> filtered, LatLng center) {
        double lat = (lastKnownLocation != null) ? lastKnownLocation.getLatitude() : center.latitude;
        double lng = (lastKnownLocation != null) ? lastKnownLocation.getLongitude() : center.longitude;

        for (Stop s : filtered) {
            float[] r = new float[1];
            Location.distanceBetween(lat, lng, s.getLat(), s.getLng(), r);
            s.setDistanceMeters(r[0]);
            s.setDistanceText(formatDistance(r[0]));
        }
    }

    private String formatDistance(float m) {
        if (m < 1000) return Math.round(m) + " m";
        return String.format(Locale.getDefault(), "%.1f km", m / 1000f);
    }
}

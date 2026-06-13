package com.example.laporwarga2;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MapFragment extends Fragment {

    private static final double DEFAULT_LATITUDE = -6.914744;
    private static final double DEFAULT_LONGITUDE = 107.609810;

    private static final double RADIUS_ALL = -1;
    private static final double RADIUS_500_METERS = 500;
    private static final double RADIUS_1_KM = 1000;
    private static final double RADIUS_3_KM = 3000;
    private static final double RADIUS_5_KM = 5000;

    private View rootView;

    private MapView mapView;

    private MaterialCardView mapHeaderCard;
    private MaterialCardView searchCard;
    private MaterialCardView summaryCard;

    private TextView txtGreeting;
    private TextView txtMapSubtitle;
    private TextView txtSummaryTotal;
    private TextView txtSummaryNearby;
    private TextView txtSummaryDone;
    private TextView txtNoMapResults;

    private TextInputEditText inputMapSearch;

    private MaterialButton btnSearchLocation;
    private MaterialButton btnMyLocation;
    private MaterialButton btnCreateReport;
    private ImageButton btnLegend;

    private ChipGroup chipGroupCategory;
    private ChipGroup chipGroupRadius;

    private Chip chipCategoryAll;
    private Chip chipCategoryRoad;
    private Chip chipCategoryLamp;
    private Chip chipCategoryTrash;
    private Chip chipCategoryDrain;
    private Chip chipCategoryFacility;

    private Chip chipRadiusAll;
    private Chip chipRadius500m;
    private Chip chipRadius1km;
    private Chip chipRadius3km;
    private Chip chipRadius5km;

    private LaporWargaDatabase database;
    private FusedLocationProviderClient fusedLocationClient;

    private final List<ReportModel> allReports = new ArrayList<>();
    private final List<ReportModel> visibleReports = new ArrayList<>();
    private final List<Marker> reportMarkers = new ArrayList<>();

    private Marker currentLocationMarker;
    private Marker searchLocationMarker;

    private GeoPoint currentUserPoint;

    private String selectedCategory = "SEMUA";
    private double selectedRadiusMeters = RADIUS_ALL;

    private ExecutorService geocoderExecutor;

    private ActivityResultLauncher<String> locationPermissionLauncher;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        geocoderExecutor = Executors.newSingleThreadExecutor();

        locationPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (isGranted) {
                        moveToMyLocation();
                    } else {
                        Toast.makeText(
                                requireContext(),
                                "Izin lokasi diperlukan untuk filter radius.",
                                Toast.LENGTH_LONG
                        ).show();
                    }
                }
        );
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        Configuration.getInstance().load(
                requireContext(),
                PreferenceManager.getDefaultSharedPreferences(requireContext())
        );

        Configuration.getInstance().setUserAgentValue(
                requireContext().getPackageName()
        );

        return inflater.inflate(R.layout.fragment_map, container, false);
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState
    ) {
        super.onViewCreated(view, savedInstanceState);

        rootView = view;

        database = LaporWargaDatabase.getInstance(requireContext());
        fusedLocationClient =
                LocationServices.getFusedLocationProviderClient(requireActivity());

        bindViews(view);

        setupGreeting();
        setupMap();
        setupSearch();
        setupCategoryFilters();
        setupRadiusFilters();
        setupButtons();

        loadSavedUserLocation();
        loadReports();
        applyMapTheme();
    }

    private void bindViews(View view) {
        mapView = view.findViewById(R.id.mapView);

        mapHeaderCard = view.findViewById(R.id.mapHeaderCard);
        searchCard = view.findViewById(R.id.searchCard);
        summaryCard = view.findViewById(R.id.summaryCard);

        txtGreeting = view.findViewById(R.id.txtGreeting);
        txtMapSubtitle = view.findViewById(R.id.txtMapSubtitle);
        txtSummaryTotal = view.findViewById(R.id.txtSummaryTotal);
        txtSummaryNearby = view.findViewById(R.id.txtSummaryNearby);
        txtSummaryDone = view.findViewById(R.id.txtSummaryDone);
        txtNoMapResults = view.findViewById(R.id.txtNoMapResults);

        inputMapSearch = view.findViewById(R.id.inputMapSearch);

        btnSearchLocation = view.findViewById(R.id.btnSearchLocation);
        btnMyLocation = view.findViewById(R.id.btnMyLocation);
        btnCreateReport = view.findViewById(R.id.btnCreateReport);
        btnLegend = view.findViewById(R.id.btnLegend);

        chipGroupCategory = view.findViewById(R.id.chipGroupCategory);
        chipGroupRadius = view.findViewById(R.id.chipGroupRadius);

        chipCategoryAll = view.findViewById(R.id.chipCategoryAll);
        chipCategoryRoad = view.findViewById(R.id.chipCategoryRoad);
        chipCategoryLamp = view.findViewById(R.id.chipCategoryLamp);
        chipCategoryTrash = view.findViewById(R.id.chipCategoryTrash);
        chipCategoryDrain = view.findViewById(R.id.chipCategoryDrain);
        chipCategoryFacility = view.findViewById(R.id.chipCategoryFacility);

        chipRadiusAll = view.findViewById(R.id.chipRadiusAll);
        chipRadius500m = view.findViewById(R.id.chipRadius500m);
        chipRadius1km = view.findViewById(R.id.chipRadius1km);
        chipRadius3km = view.findViewById(R.id.chipRadius3km);
        chipRadius5km = view.findViewById(R.id.chipRadius5km);
    }

    private void setupGreeting() {
        SharedPreferences prefs = requireContext().getSharedPreferences(
                AppSession.PREF_NAME,
                Context.MODE_PRIVATE
        );

        String name = prefs.getString(AppSession.KEY_USERNAME, "Warga");

        if (name == null || name.trim().isEmpty()) {
            name = "Warga";
        }

        txtGreeting.setText("Halo, " + name);
    }

    private void setupMap() {
        mapView.setTileSource(TileSourceFactory.MAPNIK);
        mapView.setMultiTouchControls(true);
        mapView.setBuiltInZoomControls(true);

        mapView.getController().setZoom(15.5);
        mapView.getController().setCenter(
                new GeoPoint(DEFAULT_LATITUDE, DEFAULT_LONGITUDE)
        );
    }

    private void setupSearch() {
        btnSearchLocation.setOnClickListener(v -> executeSearch());

        inputMapSearch.setOnEditorActionListener((textView, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                executeSearch();
                return true;
            }

            return false;
        });

        inputMapSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(
                    CharSequence s,
                    int start,
                    int count,
                    int after
            ) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s,
                    int start,
                    int before,
                    int count
            ) {
                applyAllFilters(false);

                if (s == null || s.toString().trim().isEmpty()) {
                    removeSearchMarker();
                }
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void executeSearch() {
        String query = getSearchQuery();

        if (query.isEmpty()) {
            inputMapSearch.setError("Masukkan alamat atau lokasi");
            inputMapSearch.requestFocus();
            return;
        }

        hideKeyboard();
        applyAllFilters(true);

        if (!visibleReports.isEmpty()) {
            Toast.makeText(
                    requireContext(),
                    visibleReports.size() + " laporan ditemukan.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        searchAddressUsingGeocoder(query);
    }

    private void setupCategoryFilters() {
        chipCategoryAll.setChecked(true);

        chipGroupCategory.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                return;
            }

            int checkedId = checkedIds.get(0);

            if (checkedId == R.id.chipCategoryRoad) {
                selectedCategory = "JALAN";
            } else if (checkedId == R.id.chipCategoryLamp) {
                selectedCategory = "LAMPU";
            } else if (checkedId == R.id.chipCategoryTrash) {
                selectedCategory = "SAMPAH";
            } else if (checkedId == R.id.chipCategoryDrain) {
                selectedCategory = "DRAINASE";
            } else if (checkedId == R.id.chipCategoryFacility) {
                selectedCategory = "FASILITAS";
            } else {
                selectedCategory = "SEMUA";
            }

            applyAllFilters(false);
        });
    }

    private void setupRadiusFilters() {
        chipRadiusAll.setChecked(true);

        chipGroupRadius.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                return;
            }

            int checkedId = checkedIds.get(0);

            if (checkedId == R.id.chipRadius500m) {
                selectedRadiusMeters = RADIUS_500_METERS;
            } else if (checkedId == R.id.chipRadius1km) {
                selectedRadiusMeters = RADIUS_1_KM;
            } else if (checkedId == R.id.chipRadius3km) {
                selectedRadiusMeters = RADIUS_3_KM;
            } else if (checkedId == R.id.chipRadius5km) {
                selectedRadiusMeters = RADIUS_5_KM;
            } else {
                selectedRadiusMeters = RADIUS_ALL;
            }

            if (selectedRadiusMeters != RADIUS_ALL
                    && currentUserPoint == null) {

                Toast.makeText(
                        requireContext(),
                        "Aktifkan lokasi untuk menggunakan filter radius.",
                        Toast.LENGTH_LONG
                ).show();

                checkLocationPermission();
            }

            applyAllFilters(false);
        });
    }

    private void setupButtons() {
        btnMyLocation.setOnClickListener(v -> checkLocationPermission());

        btnCreateReport.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openReportPage();
            }
        });

        btnLegend.setOnClickListener(v -> showLegendDialog());
    }

    private int getLoggedUserId() {
        SharedPreferences prefs = requireContext().getSharedPreferences(
                AppSession.PREF_NAME,
                Context.MODE_PRIVATE
        );

        return prefs.getInt(
                AppSession.KEY_LOGGED_ACCOUNT_ID,
                -1
        );
    }

    private void loadReports() {
        allReports.clear();

        int userId = getLoggedUserId();

        if (userId != -1) {
            List<ReportModel> reports =
                    database.reportDao().getReportsByUserId(userId);

            if (reports != null) {
                allReports.addAll(reports);
            }
        }

        applyAllFilters(false);
    }

    private void applyAllFilters(boolean centerFirstResult) {
        visibleReports.clear();

        String query = getSearchQuery().toLowerCase(Locale.ROOT);

        for (ReportModel report : allReports) {
            if (!matchesCategory(report)) {
                continue;
            }

            if (!matchesSearch(report, query)) {
                continue;
            }

            if (!matchesRadius(report)) {
                continue;
            }

            visibleReports.add(report);
        }

        renderReportMarkers();
        updateSummary();

        boolean isSearchActive = !query.isEmpty();
        boolean filtersActive =
                !"SEMUA".equals(selectedCategory)
                        || selectedRadiusMeters != RADIUS_ALL;

        if (visibleReports.isEmpty()
                && !allReports.isEmpty()
                && (isSearchActive || filtersActive)) {

            txtNoMapResults.setVisibility(View.VISIBLE);
        } else {
            txtNoMapResults.setVisibility(View.GONE);
        }

        if (centerFirstResult && !visibleReports.isEmpty()) {
            centerMapOnReport(visibleReports.get(0));
        }
    }

    private boolean matchesCategory(ReportModel report) {
        if ("SEMUA".equals(selectedCategory)) {
            return true;
        }

        String category = safeLower(report.getCategory());

        switch (selectedCategory) {
            case "JALAN":
                return category.contains("jalan");

            case "LAMPU":
                return category.contains("lampu");

            case "SAMPAH":
                return category.contains("sampah");

            case "DRAINASE":
                return category.contains("drainase");

            case "FASILITAS":
                return category.contains("fasilitas");

            default:
                return true;
        }
    }

    private boolean matchesSearch(
            ReportModel report,
            String query
    ) {
        if (query == null || query.trim().isEmpty()) {
            return true;
        }

        return safeLower(report.getCategory()).contains(query)
                || safeLower(report.getAddress()).contains(query)
                || safeLower(report.getDescription()).contains(query)
                || safeLower(report.getStatus()).contains(query);
    }

    private boolean matchesRadius(ReportModel report) {
        if (selectedRadiusMeters == RADIUS_ALL) {
            return true;
        }

        if (currentUserPoint == null) {
            return false;
        }

        double distance = getDistanceToReport(report);

        return distance >= 0 && distance <= selectedRadiusMeters;
    }

    private String getSearchQuery() {
        if (inputMapSearch == null
                || inputMapSearch.getText() == null) {
            return "";
        }

        return inputMapSearch.getText().toString().trim();
    }

    private String safeLower(String value) {
        if (value == null) {
            return "";
        }

        return value.toLowerCase(Locale.ROOT);
    }

    private void renderReportMarkers() {
        for (Marker marker : reportMarkers) {
            mapView.getOverlays().remove(marker);
        }

        reportMarkers.clear();

        for (ReportModel report : visibleReports) {
            addReportMarker(report);
        }

        mapView.invalidate();
    }

    private void addReportMarker(ReportModel report) {
        GeoPoint point = getReportPoint(report);

        if (point == null) {
            return;
        }

        Marker marker = new Marker(mapView);

        marker.setPosition(point);
        marker.setAnchor(
                Marker.ANCHOR_CENTER,
                Marker.ANCHOR_BOTTOM
        );

        marker.setTitle(report.getCategory());
        marker.setSubDescription(
                report.getStatus() + " - " + report.getAddress()
        );

        Drawable icon = ContextCompat.getDrawable(
                requireContext(),
                getMarkerDrawable(report)
        );

        if (icon != null) {
            marker.setIcon(icon);
        }

        marker.setOnMarkerClickListener((clickedMarker, currentMap) -> {
            showReportBottomSheet(report);
            return true;
        });

        reportMarkers.add(marker);
        mapView.getOverlays().add(marker);
    }

    private int getMarkerDrawable(ReportModel report) {
        if (isReportDone(report)) {
            return R.drawable.ic_marker_report_done;
        }

        if (isReportInProcess(report)) {
            return R.drawable.ic_marker_report_process;
        }

        return R.drawable.ic_marker_report_new;
    }

    private boolean isReportDone(ReportModel report) {
        String status = safeLower(report.getStatus());

        return status.contains("selesai")
                || status.contains("resolved")
                || status.contains("ditangani selesai");
    }

    private boolean isReportInProcess(ReportModel report) {
        String status = safeLower(report.getStatus());

        return status.contains("proses")
                || status.contains("diproses")
                || status.contains("ditangani");
    }

    private GeoPoint getReportPoint(ReportModel report) {
        try {
            if (report.getLatitude() == null
                    || report.getLongitude() == null
                    || report.getLatitude().trim().isEmpty()
                    || report.getLongitude().trim().isEmpty()) {
                return null;
            }

            double latitude =
                    Double.parseDouble(report.getLatitude());

            double longitude =
                    Double.parseDouble(report.getLongitude());

            return new GeoPoint(latitude, longitude);

        } catch (Exception e) {
            return null;
        }
    }

    private void updateSummary() {
        int totalReports = allReports.size();
        int completedReports = 0;
        int nearbyReports = 0;

        double nearbyRadius =
                selectedRadiusMeters == RADIUS_ALL
                        ? RADIUS_1_KM
                        : selectedRadiusMeters;

        for (ReportModel report : allReports) {
            if (isReportDone(report)) {
                completedReports++;
            }

            if (currentUserPoint != null) {
                double distance = getDistanceToReport(report);

                if (distance >= 0 && distance <= nearbyRadius) {
                    nearbyReports++;
                }
            }
        }

        txtSummaryTotal.setText(String.valueOf(totalReports));
        txtSummaryNearby.setText(String.valueOf(nearbyReports));
        txtSummaryDone.setText(String.valueOf(completedReports));
    }

    private double getDistanceToReport(ReportModel report) {
        if (currentUserPoint == null) {
            return -1;
        }

        GeoPoint reportPoint = getReportPoint(report);

        if (reportPoint == null) {
            return -1;
        }

        float[] results = new float[1];

        Location.distanceBetween(
                currentUserPoint.getLatitude(),
                currentUserPoint.getLongitude(),
                reportPoint.getLatitude(),
                reportPoint.getLongitude(),
                results
        );

        return results[0];
    }

    private void centerMapOnReport(ReportModel report) {
        GeoPoint point = getReportPoint(report);

        if (point == null) {
            return;
        }

        mapView.getController().animateTo(point);
        mapView.getController().setZoom(17.5);
    }

    private void checkLocationPermission() {
        boolean finePermission =
                ContextCompat.checkSelfPermission(
                        requireContext(),
                        Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

        boolean coarsePermission =
                ContextCompat.checkSelfPermission(
                        requireContext(),
                        Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

        if (finePermission || coarsePermission) {
            moveToMyLocation();
        } else {
            locationPermissionLauncher.launch(
                    Manifest.permission.ACCESS_FINE_LOCATION
            );
        }
    }

    private void moveToMyLocation() {
        boolean finePermission =
                ContextCompat.checkSelfPermission(
                        requireContext(),
                        Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

        boolean coarsePermission =
                ContextCompat.checkSelfPermission(
                        requireContext(),
                        Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

        if (!finePermission && !coarsePermission) {
            locationPermissionLauncher.launch(
                    Manifest.permission.ACCESS_FINE_LOCATION
            );

            return;
        }

        btnMyLocation.setEnabled(false);
        btnMyLocation.setText("Mencari Lokasi...");

        CancellationTokenSource cancellationTokenSource =
                new CancellationTokenSource();

        fusedLocationClient.getCurrentLocation(
                        Priority.PRIORITY_HIGH_ACCURACY,
                        cancellationTokenSource.getToken()
                )
                .addOnSuccessListener(location -> {
                    btnMyLocation.setEnabled(true);
                    btnMyLocation.setText("Gunakan Lokasi Saya");

                    if (location == null) {
                        Toast.makeText(
                                requireContext(),
                                "Lokasi belum ditemukan. Pastikan GPS aktif.",
                                Toast.LENGTH_LONG
                        ).show();

                        return;
                    }

                    setCurrentUserLocation(
                            location.getLatitude(),
                            location.getLongitude(),
                            true
                    );
                })
                .addOnFailureListener(e -> {
                    btnMyLocation.setEnabled(true);
                    btnMyLocation.setText("Gunakan Lokasi Saya");

                    Toast.makeText(
                            requireContext(),
                            "Gagal mengambil lokasi: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    private void setCurrentUserLocation(
            double latitude,
            double longitude,
            boolean animateMap
    ) {
        currentUserPoint = new GeoPoint(
                latitude,
                longitude
        );

        SharedPreferences prefs =
                requireContext().getSharedPreferences(
                        AppSession.PREF_NAME,
                        Context.MODE_PRIVATE
                );

        prefs.edit()
                .putString(
                        AppSession.KEY_LAST_LAT,
                        String.valueOf(latitude)
                )
                .putString(
                        AppSession.KEY_LAST_LON,
                        String.valueOf(longitude)
                )
                .apply();

        if (currentLocationMarker != null) {
            mapView.getOverlays().remove(currentLocationMarker);
        }

        currentLocationMarker = new Marker(mapView);

        currentLocationMarker.setPosition(currentUserPoint);
        currentLocationMarker.setAnchor(
                Marker.ANCHOR_CENTER,
                Marker.ANCHOR_CENTER
        );

        currentLocationMarker.setTitle("Lokasi Saya");

        Drawable icon = ContextCompat.getDrawable(
                requireContext(),
                R.drawable.ic_marker_current_location
        );

        if (icon != null) {
            currentLocationMarker.setIcon(icon);
        }

        mapView.getOverlays().add(currentLocationMarker);

        if (animateMap) {
            mapView.getController().animateTo(currentUserPoint);
            mapView.getController().setZoom(17.5);

            Toast.makeText(
                    requireContext(),
                    "Lokasi berhasil ditemukan.",
                    Toast.LENGTH_SHORT
            ).show();
        }

        applyAllFilters(false);
        mapView.invalidate();
    }

    private void loadSavedUserLocation() {
        SharedPreferences prefs =
                requireContext().getSharedPreferences(
                        AppSession.PREF_NAME,
                        Context.MODE_PRIVATE
                );

        String latitude = prefs.getString(
                AppSession.KEY_LAST_LAT,
                ""
        );

        String longitude = prefs.getString(
                AppSession.KEY_LAST_LON,
                ""
        );

        if (latitude == null
                || longitude == null
                || latitude.trim().isEmpty()
                || longitude.trim().isEmpty()) {
            return;
        }

        try {
            setCurrentUserLocation(
                    Double.parseDouble(latitude),
                    Double.parseDouble(longitude),
                    false
            );

            mapView.getController().setCenter(currentUserPoint);

        } catch (Exception ignored) {
        }
    }

    private void searchAddressUsingGeocoder(String query) {
        if (!NetworkUtils.isInternetAvailable(requireContext())) {
            Toast.makeText(
                    requireContext(),
                    "Pencarian alamat membutuhkan koneksi internet.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        if (!Geocoder.isPresent()) {
            Toast.makeText(
                    requireContext(),
                    "Layanan pencarian alamat tidak tersedia.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        btnSearchLocation.setEnabled(false);

        Geocoder geocoder = new Geocoder(
                requireContext(),
                new Locale("id", "ID")
        );

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            geocoder.getFromLocationName(
                    query,
                    1,
                    new Geocoder.GeocodeListener() {
                        @Override
                        public void onGeocode(
                                @NonNull List<Address> addresses
                        ) {
                            if (!isAdded()) {
                                return;
                            }

                            requireActivity().runOnUiThread(() -> {
                                btnSearchLocation.setEnabled(true);
                                handleSearchAddresses(addresses);
                            });
                        }

                        @Override
                        public void onError(@Nullable String errorMessage) {
                            if (!isAdded()) {
                                return;
                            }

                            requireActivity().runOnUiThread(() -> {
                                btnSearchLocation.setEnabled(true);

                                Toast.makeText(
                                        requireContext(),
                                        "Lokasi tidak ditemukan.",
                                        Toast.LENGTH_LONG
                                ).show();
                            });
                        }
                    }
            );

        } else {
            geocoderExecutor.execute(() -> {
                try {
                    List<Address> addresses =
                            geocoder.getFromLocationName(query, 1);

                    if (!isAdded()) {
                        return;
                    }

                    requireActivity().runOnUiThread(() -> {
                        btnSearchLocation.setEnabled(true);
                        handleSearchAddresses(addresses);
                    });

                } catch (IOException e) {
                    if (!isAdded()) {
                        return;
                    }

                    requireActivity().runOnUiThread(() -> {
                        btnSearchLocation.setEnabled(true);

                        Toast.makeText(
                                requireContext(),
                                "Gagal mencari lokasi.",
                                Toast.LENGTH_LONG
                        ).show();
                    });
                }
            });
        }
    }

    private void handleSearchAddresses(List<Address> addresses) {
        if (addresses == null || addresses.isEmpty()) {
            Toast.makeText(
                    requireContext(),
                    "Alamat atau lokasi tidak ditemukan.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        Address address = addresses.get(0);

        GeoPoint searchPoint = new GeoPoint(
                address.getLatitude(),
                address.getLongitude()
        );

        addSearchMarker(searchPoint, address.getAddressLine(0));

        mapView.getController().animateTo(searchPoint);
        mapView.getController().setZoom(17.0);

        Toast.makeText(
                requireContext(),
                "Lokasi pencarian ditemukan.",
                Toast.LENGTH_SHORT
        ).show();
    }

    private void addSearchMarker(
            GeoPoint point,
            String title
    ) {
        removeSearchMarker();

        searchLocationMarker = new Marker(mapView);

        searchLocationMarker.setPosition(point);
        searchLocationMarker.setAnchor(
                Marker.ANCHOR_CENTER,
                Marker.ANCHOR_BOTTOM
        );

        searchLocationMarker.setTitle(
                title == null
                        ? "Hasil Pencarian"
                        : title
        );

        Drawable icon = ContextCompat.getDrawable(
                requireContext(),
                R.drawable.ic_marker_search
        );

        if (icon != null) {
            searchLocationMarker.setIcon(icon);
        }

        mapView.getOverlays().add(searchLocationMarker);
        searchLocationMarker.showInfoWindow();
        mapView.invalidate();
    }

    private void removeSearchMarker() {
        if (searchLocationMarker != null && mapView != null) {
            mapView.getOverlays().remove(searchLocationMarker);
            searchLocationMarker = null;
            mapView.invalidate();
        }
    }

    private void showReportBottomSheet(ReportModel report) {
        BottomSheetDialog dialog =
                new BottomSheetDialog(requireContext());

        View sheetView = LayoutInflater.from(requireContext())
                .inflate(
                        R.layout.bottom_sheet_report,
                        null,
                        false
                );

        dialog.setContentView(sheetView);

        ImageView imgSheetReport =
                sheetView.findViewById(R.id.imgSheetReport);

        TextView txtSheetCategory =
                sheetView.findViewById(R.id.txtSheetCategory);

        TextView txtSheetStatus =
                sheetView.findViewById(R.id.txtSheetStatus);

        TextView txtSheetAddress =
                sheetView.findViewById(R.id.txtSheetAddress);

        TextView txtSheetDescription =
                sheetView.findViewById(R.id.txtSheetDescription);

        TextView txtSheetDate =
                sheetView.findViewById(R.id.txtSheetDate);

        TextView txtSheetDistance =
                sheetView.findViewById(R.id.txtSheetDistance);

        ImageButton btnCloseSheet =
                sheetView.findViewById(R.id.btnCloseSheet);

        MaterialButton btnSheetRoute =
                sheetView.findViewById(R.id.btnSheetRoute);

        MaterialButton btnSheetDetail =
                sheetView.findViewById(R.id.btnSheetDetail);

        txtSheetCategory.setText(report.getCategory());
        txtSheetStatus.setText(report.getStatus());
        txtSheetAddress.setText(report.getAddress());
        txtSheetDescription.setText(report.getDescription());
        txtSheetDate.setText(report.getDate());

        setStatusAppearance(
                txtSheetStatus,
                report
        );

        double distance = getDistanceToReport(report);

        if (distance >= 0) {
            txtSheetDistance.setText(
                    "Jarak dari Anda: " + formatDistance(distance)
            );
        } else {
            txtSheetDistance.setText(
                    "Jarak belum tersedia. Aktifkan lokasi."
            );
        }

        if (report.getImageUri() != null
                && !report.getImageUri().trim().isEmpty()) {
            try {
                imgSheetReport.setImageURI(
                        Uri.parse(report.getImageUri())
                );
            } catch (Exception e) {
                imgSheetReport.setImageResource(
                        android.R.drawable.ic_menu_report_image
                );
            }
        } else {
            imgSheetReport.setImageResource(
                    android.R.drawable.ic_menu_report_image
            );
        }

        btnCloseSheet.setOnClickListener(v -> dialog.dismiss());

        btnSheetDetail.setOnClickListener(v -> {
            Intent intent = new Intent(
                    requireContext(),
                    DetailReportActivity.class
            );

            intent.putExtra("report", report);

            startActivity(intent);
            dialog.dismiss();
        });

        btnSheetRoute.setOnClickListener(v -> {
            openReportRoute(report);
            dialog.dismiss();
        });

        dialog.show();
    }

    private void setStatusAppearance(
            TextView statusView,
            ReportModel report
    ) {
        int backgroundColor;
        int textColor = Color.WHITE;

        if (isReportDone(report)) {
            backgroundColor = Color.parseColor("#16A34A");
        } else if (isReportInProcess(report)) {
            backgroundColor = Color.parseColor("#F59E0B");
        } else {
            backgroundColor = Color.parseColor("#EF4444");
        }

        GradientDrawable background =
                new GradientDrawable();

        background.setShape(
                GradientDrawable.RECTANGLE
        );

        background.setColor(backgroundColor);
        background.setCornerRadius(dpToPx(50));

        statusView.setBackground(background);
        statusView.setTextColor(textColor);
    }

    private String formatDistance(double distanceMeters) {
        if (distanceMeters < 1000) {
            return String.format(
                    Locale.getDefault(),
                    "%.0f m",
                    distanceMeters
            );
        }

        return String.format(
                Locale.getDefault(),
                "%.1f km",
                distanceMeters / 1000
        );
    }

    private void openReportRoute(ReportModel report) {
        GeoPoint point = getReportPoint(report);

        if (point == null) {
            Toast.makeText(
                    requireContext(),
                    "Koordinat laporan tidak tersedia.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        String label =
                report.getCategory() == null
                        ? "Lokasi Laporan"
                        : report.getCategory();

        Uri geoUri = Uri.parse(
                "geo:0,0?q="
                        + point.getLatitude()
                        + ","
                        + point.getLongitude()
                        + "("
                        + Uri.encode(label)
                        + ")"
        );

        Intent mapIntent = new Intent(
                Intent.ACTION_VIEW,
                geoUri
        );

        mapIntent.setPackage(
                "com.google.android.apps.maps"
        );

        if (mapIntent.resolveActivity(
                requireActivity().getPackageManager()
        ) != null) {
            startActivity(mapIntent);
        } else {
            Uri browserUri = Uri.parse(
                    "https://www.google.com/maps/search/?api=1&query="
                            + point.getLatitude()
                            + ","
                            + point.getLongitude()
            );

            startActivity(
                    new Intent(
                            Intent.ACTION_VIEW,
                            browserUri
                    )
            );
        }
    }

    private void showLegendDialog() {
        View legendView = LayoutInflater.from(requireContext())
                .inflate(
                        R.layout.dialog_map_legend,
                        null,
                        false
                );

        AlertDialog dialog =
                new AlertDialog.Builder(requireContext())
                        .setView(legendView)
                        .create();

        ImageButton btnCloseLegend =
                legendView.findViewById(R.id.btnCloseLegend);

        btnCloseLegend.setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }

    private float dpToPx(float dp) {
        return dp * getResources().getDisplayMetrics().density;
    }

    private void hideKeyboard() {
        if (getActivity() == null
                || inputMapSearch == null) {
            return;
        }

        InputMethodManager inputMethodManager =
                (InputMethodManager) requireContext()
                        .getSystemService(Context.INPUT_METHOD_SERVICE);

        if (inputMethodManager != null) {
            inputMethodManager.hideSoftInputFromWindow(
                    inputMapSearch.getWindowToken(),
                    0
            );
        }

        inputMapSearch.clearFocus();
    }

    private void applyMapTheme() {
        if (rootView == null || getContext() == null) {
            return;
        }

        ThemeHelper.applyThemeToView(
                requireContext(),
                rootView
        );

        boolean isDark =
                ThemeHelper.isDarkMode(requireContext());

        int accentColor = ContextCompat.getColor(
                requireContext(),
                isDark
                        ? R.color.theme_dark_accent
                        : R.color.theme_light_accent
        );

        int surfaceColor = ContextCompat.getColor(
                requireContext(),
                isDark
                        ? R.color.theme_dark_surface
                        : R.color.theme_light_surface
        );

        int textColor = ContextCompat.getColor(
                requireContext(),
                isDark
                        ? R.color.theme_dark_text_main
                        : R.color.theme_light_text_main
        );

        int borderColor = ContextCompat.getColor(
                requireContext(),
                isDark
                        ? R.color.theme_dark_border
                        : R.color.theme_light_border
        );

        styleChip(
                chipCategoryAll,
                accentColor,
                surfaceColor,
                textColor,
                borderColor
        );

        styleChip(
                chipCategoryRoad,
                accentColor,
                surfaceColor,
                textColor,
                borderColor
        );

        styleChip(
                chipCategoryLamp,
                accentColor,
                surfaceColor,
                textColor,
                borderColor
        );

        styleChip(
                chipCategoryTrash,
                accentColor,
                surfaceColor,
                textColor,
                borderColor
        );

        styleChip(
                chipCategoryDrain,
                accentColor,
                surfaceColor,
                textColor,
                borderColor
        );

        styleChip(
                chipCategoryFacility,
                accentColor,
                surfaceColor,
                textColor,
                borderColor
        );

        styleChip(
                chipRadiusAll,
                accentColor,
                surfaceColor,
                textColor,
                borderColor
        );

        styleChip(
                chipRadius500m,
                accentColor,
                surfaceColor,
                textColor,
                borderColor
        );

        styleChip(
                chipRadius1km,
                accentColor,
                surfaceColor,
                textColor,
                borderColor
        );

        styleChip(
                chipRadius3km,
                accentColor,
                surfaceColor,
                textColor,
                borderColor
        );

        styleChip(
                chipRadius5km,
                accentColor,
                surfaceColor,
                textColor,
                borderColor
        );

        btnLegend.setBackgroundTintList(
                ColorStateList.valueOf(surfaceColor)
        );

        btnLegend.setColorFilter(accentColor);
    }

    private void styleChip(
            Chip chip,
            int accentColor,
            int surfaceColor,
            int textColor,
            int borderColor
    ) {
        int[][] states = new int[][]{
                new int[]{
                        android.R.attr.state_checked
                },
                new int[]{}
        };

        int[] backgroundColors = new int[]{
                accentColor,
                surfaceColor
        };

        int[] textColors = new int[]{
                Color.WHITE,
                textColor
        };

        chip.setChipBackgroundColor(
                new ColorStateList(
                        states,
                        backgroundColors
                )
        );

        chip.setTextColor(
                new ColorStateList(
                        states,
                        textColors
                )
        );

        chip.setChipStrokeColor(
                ColorStateList.valueOf(borderColor)
        );

        chip.setChipStrokeWidth(dpToPx(1));
    }

    @Override
    public void onResume() {
        super.onResume();

        if (mapView != null) {
            mapView.onResume();
        }

        setupGreeting();
        loadReports();
        applyMapTheme();
    }

    @Override
    public void onPause() {
        super.onPause();

        if (mapView != null) {
            mapView.onPause();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();

        if (geocoderExecutor != null) {
            geocoderExecutor.shutdownNow();
        }

        rootView = null;
        mapView = null;
    }
}
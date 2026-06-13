package com.example.laporwarga2;

import android.Manifest;
import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.location.Address;
import android.location.Geocoder;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ReportFragment extends Fragment {

    private View rootView;
    private View photoBottomOverlay;
    private View dividerRoad;
    private View dividerCategory;

    private ImageButton btnBackReport;
    private ImageView imgPreview;

    private TextView btnCamera;
    private TextView txtGpsIcon;
    private TextView txtGpsLabel;
    private TextView txtGpsLocation;
    private TextView txtGpsHint;
    private TextView txtReportTitle;
    private TextView txtReportSubtitle;
    private TextView txtRoadLabel;
    private TextView txtCategoryLabel;
    private TextView txtDescriptionLabel;

    private MaterialCardView photoCard;
    private MaterialCardView gpsCard;
    private MaterialCardView formCard;

    private MaterialButton btnSendReport;

    private Spinner spinnerCategory;
    private EditText inputRoadName;
    private EditText inputDescription;

    private Uri currentPhotoUri;

    private FusedLocationProviderClient fusedLocationClient;
    private ExecutorService geocoderExecutor;

    private String lastAutoFilledAddress = "";
    private boolean saveResultReceiverRegistered = false;

    private ActivityResultLauncher<Intent> cameraLauncher;
    private ActivityResultLauncher<String> cameraPermissionLauncher;
    private ActivityResultLauncher<String> locationPermissionLauncher;

    private final BroadcastReceiver saveResultReceiver =
            new BroadcastReceiver() {
                @Override
                public void onReceive(
                        Context context,
                        Intent intent
                ) {
                    if (intent == null
                            || !ReportSaveService
                            .ACTION_REPORT_SAVE_RESULT
                            .equals(intent.getAction())) {
                        return;
                    }

                    boolean success =
                            intent.getBooleanExtra(
                                    ReportSaveService.EXTRA_SUCCESS,
                                    false
                            );

                    if (success) {
                        int reportId =
                                intent.getIntExtra(
                                        ReportSaveService.EXTRA_REPORT_ID,
                                        -1
                                );

                        Toast.makeText(
                                context,
                                "Laporan berhasil disimpan ke RoomDB. ID: "
                                        + reportId,
                                Toast.LENGTH_LONG
                        ).show();

                        resetFormAndOpenHistory();

                    } else {
                        String errorMessage =
                                intent.getStringExtra(
                                        ReportSaveService.EXTRA_ERROR_MESSAGE
                                );

                        setSendButtonLoading(false);

                        Toast.makeText(
                                context,
                                "Gagal menyimpan laporan: "
                                        + safeValue(errorMessage),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                }
            };

    @Override
    public void onCreate(
            @Nullable Bundle savedInstanceState
    ) {
        super.onCreate(savedInstanceState);

        geocoderExecutor =
                Executors.newSingleThreadExecutor();

        cameraLauncher =
                registerForActivityResult(
                        new ActivityResultContracts.StartActivityForResult(),
                        result -> {
                            if (result.getResultCode() == Activity.RESULT_OK
                                    && currentPhotoUri != null) {

                                if (imgPreview != null) {
                                    imgPreview.setImageTintList(null);
                                    imgPreview.setImageURI(currentPhotoUri);
                                }

                                if (btnCamera != null) {
                                    btnCamera.setText("Ganti Foto");
                                }

                            } else if (isAdded()) {
                                Toast.makeText(
                                        requireContext(),
                                        "Foto tidak berhasil diambil.",
                                        Toast.LENGTH_SHORT
                                ).show();
                            }
                        }
                );

        cameraPermissionLauncher =
                registerForActivityResult(
                        new ActivityResultContracts.RequestPermission(),
                        granted -> {
                            if (granted) {
                                openCameraIntent();
                            } else if (isAdded()) {
                                Toast.makeText(
                                        requireContext(),
                                        "Izin kamera ditolak.",
                                        Toast.LENGTH_SHORT
                                ).show();
                            }
                        }
                );

        locationPermissionLauncher =
                registerForActivityResult(
                        new ActivityResultContracts.RequestPermission(),
                        granted -> {
                            if (granted) {
                                getCurrentLocationAndFillAddress();
                            } else if (isAdded()) {
                                Toast.makeText(
                                        requireContext(),
                                        "Izin lokasi ditolak.",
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
        return inflater.inflate(
                R.layout.fragment_report,
                container,
                false
        );
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState
    ) {
        super.onViewCreated(view, savedInstanceState);

        rootView = view;

        fusedLocationClient =
                LocationServices
                        .getFusedLocationProviderClient(
                                requireActivity()
                        );

        bindViews(view);
        setupCategorySpinner();
        setupClickListeners();

        updateGpsTextFromSavedLocation();
        requestLocationForAutoAddressIfNeeded();
        applyReportTheme();
    }

    private void bindViews(View view) {
        btnBackReport =
                view.findViewById(R.id.btnBackReport);

        imgPreview =
                view.findViewById(R.id.imgPreview);

        btnCamera =
                view.findViewById(R.id.btnCamera);

        txtGpsIcon =
                view.findViewById(R.id.txtGpsIcon);

        txtGpsLabel =
                view.findViewById(R.id.txtGpsLabel);

        txtGpsLocation =
                view.findViewById(R.id.txtGpsLocation);

        txtGpsHint =
                view.findViewById(R.id.txtGpsHint);

        txtReportTitle =
                view.findViewById(R.id.txtReportTitle);

        txtReportSubtitle =
                view.findViewById(R.id.txtReportSubtitle);

        txtRoadLabel =
                view.findViewById(R.id.txtRoadLabel);

        txtCategoryLabel =
                view.findViewById(R.id.txtCategoryLabel);

        txtDescriptionLabel =
                view.findViewById(R.id.txtDescriptionLabel);

        photoCard =
                view.findViewById(R.id.photoCard);

        gpsCard =
                view.findViewById(R.id.gpsCard);

        formCard =
                view.findViewById(R.id.formCard);

        photoBottomOverlay =
                view.findViewById(R.id.photoBottomOverlay);

        dividerRoad =
                view.findViewById(R.id.dividerRoad);

        dividerCategory =
                view.findViewById(R.id.dividerCategory);

        btnSendReport =
                view.findViewById(R.id.btnSendReport);

        spinnerCategory =
                view.findViewById(R.id.spinnerCategory);

        inputRoadName =
                view.findViewById(R.id.inputRoadName);

        inputDescription =
                view.findViewById(R.id.inputDescription);
    }

    private void setupClickListeners() {
        btnBackReport.setOnClickListener(v ->
                requireActivity()
                        .getOnBackPressedDispatcher()
                        .onBackPressed()
        );

        btnCamera.setOnClickListener(v ->
                checkCameraPermission()
        );

        imgPreview.setOnClickListener(v ->
                checkCameraPermission()
        );

        gpsCard.setOnClickListener(v -> {
            if (hasLocationPermission()) {
                getCurrentLocationAndFillAddress();
            } else {
                locationPermissionLauncher.launch(
                        Manifest.permission.ACCESS_FINE_LOCATION
                );
            }
        });

        txtGpsLocation.setOnClickListener(v ->
                showOpenGoogleMapsConfirmation()
        );

        btnSendReport.setOnClickListener(v ->
                validateThenShowConfirmation()
        );
    }

    private void setupCategorySpinner() {
        String[] categories = {
                "Jalan Rusak",
                "Lampu Jalan Mati",
                "Sampah Menumpuk",
                "Drainase Tersumbat",
                "Fasilitas Umum Rusak"
        };

        ArrayAdapter<String> adapter =
                new ArrayAdapter<String>(
                        requireContext(),
                        android.R.layout.simple_spinner_item,
                        categories
                ) {
                    @Override
                    public View getView(
                            int position,
                            View convertView,
                            ViewGroup parent
                    ) {
                        TextView textView =
                                (TextView) super.getView(
                                        position,
                                        convertView,
                                        parent
                                );

                        applySpinnerStyle(textView);
                        return textView;
                    }

                    @Override
                    public View getDropDownView(
                            int position,
                            View convertView,
                            ViewGroup parent
                    ) {
                        TextView textView =
                                (TextView) super.getDropDownView(
                                        position,
                                        convertView,
                                        parent
                                );

                        applySpinnerStyle(textView);
                        return textView;
                    }
                };

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinnerCategory.setAdapter(adapter);
    }

    private void applySpinnerStyle(TextView textView) {
        boolean darkMode =
                ThemeHelper.isDarkMode(requireContext());

        textView.setTextColor(
                getColorValue(
                        darkMode
                                ? R.color.theme_dark_text_main
                                : R.color.theme_light_text_main
                )
        );

        textView.setBackgroundColor(
                getColorValue(
                        darkMode
                                ? R.color.theme_dark_surface
                                : R.color.theme_light_surface
                )
        );

        textView.setTextSize(15);
        textView.setPadding(0, 12, 0, 12);
    }

    private int getLoggedUserId() {
        SharedPreferences preferences =
                requireContext().getSharedPreferences(
                        AppSession.PREF_NAME,
                        Context.MODE_PRIVATE
                );

        return preferences.getInt(
                AppSession.KEY_LOGGED_ACCOUNT_ID,
                -1
        );
    }

    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestLocationForAutoAddressIfNeeded() {
        SharedPreferences preferences =
                requireContext().getSharedPreferences(
                        AppSession.PREF_NAME,
                        Context.MODE_PRIVATE
                );

        String latitude =
                preferences.getString(
                        AppSession.KEY_LAST_LAT,
                        ""
                );

        String longitude =
                preferences.getString(
                        AppSession.KEY_LAST_LON,
                        ""
                );

        if (latitude == null
                || latitude.trim().isEmpty()
                || longitude == null
                || longitude.trim().isEmpty()) {

            if (hasLocationPermission()) {
                getCurrentLocationAndFillAddress();
            } else {
                locationPermissionLauncher.launch(
                        Manifest.permission.ACCESS_FINE_LOCATION
                );
            }

            return;
        }

        fillAddressFromCoordinates(
                latitude,
                longitude
        );
    }

    private void getCurrentLocationAndFillAddress() {
        if (!hasLocationPermission()) {
            locationPermissionLauncher.launch(
                    Manifest.permission.ACCESS_FINE_LOCATION
            );

            return;
        }

        txtGpsLocation.setText("Mencari lokasi...");

        CancellationTokenSource tokenSource =
                new CancellationTokenSource();

        fusedLocationClient
                .getCurrentLocation(
                        Priority.PRIORITY_HIGH_ACCURACY,
                        tokenSource.getToken()
                )
                .addOnSuccessListener(location -> {
                    if (!isAdded()) {
                        return;
                    }

                    if (location == null) {
                        txtGpsLocation.setText(
                                "GPS belum tersedia"
                        );

                        Toast.makeText(
                                requireContext(),
                                "Pastikan GPS emulator atau perangkat aktif.",
                                Toast.LENGTH_LONG
                        ).show();

                        return;
                    }

                    String latitude =
                            String.valueOf(
                                    location.getLatitude()
                            );

                    String longitude =
                            String.valueOf(
                                    location.getLongitude()
                            );

                    saveCurrentLocation(
                            latitude,
                            longitude
                    );

                    txtGpsLocation.setText(
                            latitude + ", " + longitude
                    );

                    fillAddressFromCoordinates(
                            latitude,
                            longitude
                    );
                })
                .addOnFailureListener(exception -> {
                    if (!isAdded()) {
                        return;
                    }

                    txtGpsLocation.setText(
                            "GPS belum tersedia"
                    );

                    Toast.makeText(
                            requireContext(),
                            "Gagal mengambil lokasi: "
                                    + exception.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    private void saveCurrentLocation(
            String latitude,
            String longitude
    ) {
        SharedPreferences preferences =
                requireContext().getSharedPreferences(
                        AppSession.PREF_NAME,
                        Context.MODE_PRIVATE
                );

        preferences.edit()
                .putString(
                        AppSession.KEY_LAST_LAT,
                        latitude
                )
                .putString(
                        AppSession.KEY_LAST_LON,
                        longitude
                )
                .apply();
    }

    private void updateGpsTextFromSavedLocation() {
        if (txtGpsLocation == null) {
            return;
        }

        SharedPreferences preferences =
                requireContext().getSharedPreferences(
                        AppSession.PREF_NAME,
                        Context.MODE_PRIVATE
                );

        String latitude =
                preferences.getString(
                        AppSession.KEY_LAST_LAT,
                        ""
                );

        String longitude =
                preferences.getString(
                        AppSession.KEY_LAST_LON,
                        ""
                );

        if (latitude == null
                || latitude.trim().isEmpty()
                || longitude == null
                || longitude.trim().isEmpty()) {

            txtGpsLocation.setText(
                    "GPS belum tersedia"
            );

            return;
        }

        txtGpsLocation.setText(
                latitude + ", " + longitude
        );
    }

    private void fillAddressFromCoordinates(
            String latitude,
            String longitude
    ) {
        geocoderExecutor.execute(() -> {
            String address =
                    getAddressFromCoordinate(
                            latitude,
                            longitude
                    );

            if (!isAdded()) {
                return;
            }

            requireActivity().runOnUiThread(() -> {
                if (inputRoadName == null
                        || "Alamat belum tersedia".equals(address)) {
                    return;
                }

                String currentValue =
                        inputRoadName
                                .getText()
                                .toString()
                                .trim();

                if (currentValue.isEmpty()
                        || currentValue.equals(
                        lastAutoFilledAddress
                )) {
                    inputRoadName.setText(address);
                    inputRoadName.setSelection(
                            inputRoadName.length()
                    );

                    lastAutoFilledAddress = address;
                }
            });
        });
    }

    private String getAddressFromCoordinate(
            String latitude,
            String longitude
    ) {
        try {
            Geocoder geocoder =
                    new Geocoder(
                            requireContext(),
                            new Locale("id", "ID")
                    );

            List<Address> addresses =
                    geocoder.getFromLocation(
                            Double.parseDouble(latitude),
                            Double.parseDouble(longitude),
                            1
                    );

            if (addresses != null
                    && !addresses.isEmpty()
                    && addresses.get(0).getAddressLine(0) != null) {

                return addresses
                        .get(0)
                        .getAddressLine(0);
            }

        } catch (Exception ignored) {
        }

        return "Alamat belum tersedia";
    }

    private void showOpenGoogleMapsConfirmation() {
        SharedPreferences preferences =
                requireContext().getSharedPreferences(
                        AppSession.PREF_NAME,
                        Context.MODE_PRIVATE
                );

        String latitude =
                preferences.getString(
                        AppSession.KEY_LAST_LAT,
                        ""
                );

        String longitude =
                preferences.getString(
                        AppSession.KEY_LAST_LON,
                        ""
                );

        if (latitude == null
                || latitude.trim().isEmpty()
                || longitude == null
                || longitude.trim().isEmpty()) {

            Toast.makeText(
                    requireContext(),
                    "Lokasi GPS belum tersedia.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        new AlertDialog.Builder(requireContext())
                .setTitle("Buka Google Maps")
                .setMessage(
                        "Apakah Anda ingin beralih ke Google Maps untuk melihat lokasi GPS saat ini?"
                )
                .setPositiveButton(
                        "Buka Google Maps",
                        (dialog, which) ->
                                openLocationInGoogleMaps(
                                        latitude,
                                        longitude
                                )
                )
                .setNegativeButton("Batal", null)
                .show();
    }

    private void openLocationInGoogleMaps(
            String latitude,
            String longitude
    ) {
        try {
            Uri geoUri =
                    Uri.parse(
                            "geo:"
                                    + latitude
                                    + ","
                                    + longitude
                                    + "?q="
                                    + latitude
                                    + ","
                                    + longitude
                                    + "("
                                    + Uri.encode(
                                    "Lokasi GPS Saat Ini"
                            )
                                    + ")"
                    );

            Intent mapIntent =
                    new Intent(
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
                return;
            }

            Uri browserUri =
                    Uri.parse(
                            "https://www.google.com/maps/search/?api=1&query="
                                    + latitude
                                    + ","
                                    + longitude
                    );

            startActivity(
                    new Intent(
                            Intent.ACTION_VIEW,
                            browserUri
                    )
            );

        } catch (Exception exception) {
            Toast.makeText(
                    requireContext(),
                    "Gagal membuka lokasi.",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private void validateThenShowConfirmation() {
        String category =
                spinnerCategory
                        .getSelectedItem()
                        .toString();

        String address =
                inputRoadName
                        .getText()
                        .toString()
                        .trim();

        String description =
                inputDescription
                        .getText()
                        .toString()
                        .trim();

        if (currentPhotoUri == null) {
            Toast.makeText(
                    requireContext(),
                    "Ambil foto kerusakan terlebih dahulu.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        if (address.isEmpty()) {
            inputRoadName.setError(
                    "Alamat atau patokan wajib diisi"
            );

            inputRoadName.requestFocus();
            return;
        }

        if (description.isEmpty()) {
            inputDescription.setError(
                    "Keterangan wajib diisi"
            );

            inputDescription.requestFocus();
            return;
        }

        SharedPreferences preferences =
                requireContext().getSharedPreferences(
                        AppSession.PREF_NAME,
                        Context.MODE_PRIVATE
                );

        String latitude =
                safeValue(
                        preferences.getString(
                                AppSession.KEY_LAST_LAT,
                                ""
                        )
                );

        String longitude =
                safeValue(
                        preferences.getString(
                                AppSession.KEY_LAST_LON,
                                ""
                        )
                );

        String confirmation =
                "Kategori:\n"
                        + category
                        + "\n\nAlamat / Patokan:\n"
                        + address
                        + "\n\nKoordinat:\n"
                        + (
                        latitude.isEmpty()
                                ? "GPS belum tersedia"
                                : latitude + ", " + longitude
                )
                        + "\n\nKeterangan:\n"
                        + description
                        + "\n\nLaporan akan diproses oleh Android Service dan disimpan ke RoomDB.";

        new AlertDialog.Builder(requireContext())
                .setTitle("Konfirmasi Laporan")
                .setMessage(confirmation)
                .setPositiveButton(
                        "Simpan Laporan",
                        (dialog, which) ->
                                startReportSaveService(
                                        category,
                                        address,
                                        description,
                                        latitude,
                                        longitude
                                )
                )
                .setNegativeButton(
                        "Periksa Lagi",
                        null
                )
                .show();
    }

    private void startReportSaveService(
            String category,
            String address,
            String description,
            String latitude,
            String longitude
    ) {
        int userId =
                getLoggedUserId();

        if (userId <= 0) {
            Toast.makeText(
                    requireContext(),
                    "Session pengguna tidak ditemukan.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        if (currentPhotoUri == null) {
            Toast.makeText(
                    requireContext(),
                    "Foto laporan tidak ditemukan.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        hideKeyboard();
        setSendButtonLoading(true);

        String date =
                new SimpleDateFormat(
                        "dd MMM yyyy, HH:mm",
                        new Locale("id", "ID")
                ).format(new Date());

        Intent serviceIntent =
                ReportSaveService.createIntent(
                        requireContext(),
                        userId,
                        category,
                        description,
                        currentPhotoUri.toString(),
                        latitude,
                        longitude,
                        address,
                        date
                );

        try {
            /*
             * Dipanggil ketika Fragment terlihat sehingga aplikasi
             * sedang berada pada foreground.
             */
            requireContext().startService(
                    serviceIntent
            );

        } catch (Exception exception) {
            setSendButtonLoading(false);

            Toast.makeText(
                    requireContext(),
                    "Service gagal dijalankan: "
                            + exception.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    private void setSendButtonLoading(boolean loading) {
        if (btnSendReport == null) {
            return;
        }

        btnSendReport.setEnabled(!loading);

        btnSendReport.setText(
                loading
                        ? "Menyimpan via Service..."
                        : "Kirim Laporan"
        );
    }

    private void registerSaveResultReceiver() {
        if (saveResultReceiverRegistered) {
            return;
        }

        IntentFilter filter =
                new IntentFilter(
                        ReportSaveService
                                .ACTION_REPORT_SAVE_RESULT
                );

        ContextCompat.registerReceiver(
                requireContext(),
                saveResultReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
        );

        saveResultReceiverRegistered = true;
    }

    private void unregisterSaveResultReceiver() {
        if (!saveResultReceiverRegistered) {
            return;
        }

        try {
            requireContext().unregisterReceiver(
                    saveResultReceiver
            );
        } catch (Exception ignored) {
        }

        saveResultReceiverRegistered = false;
    }

    private void resetFormAndOpenHistory() {
        currentPhotoUri = null;
        lastAutoFilledAddress = "";

        inputRoadName.setText("");
        inputDescription.setText("");
        spinnerCategory.setSelection(0);

        imgPreview.setImageResource(
                android.R.drawable.ic_menu_camera
        );

        btnCamera.setText("Ambil Foto");

        setSendButtonLoading(false);

        updateGpsTextFromSavedLocation();
        requestLocationForAutoAddressIfNeeded();
        applyReportTheme();

        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity())
                    .openHistoryPage();
        }
    }

    private void checkCameraPermission() {
        if (ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED) {

            openCameraIntent();

        } else {
            cameraPermissionLauncher.launch(
                    Manifest.permission.CAMERA
            );
        }
    }

    private void openCameraIntent() {
        Intent cameraIntent =
                new Intent(
                        MediaStore.ACTION_IMAGE_CAPTURE
                );

        if (cameraIntent.resolveActivity(
                requireActivity().getPackageManager()
        ) == null) {
            Toast.makeText(
                    requireContext(),
                    "Aplikasi kamera tidak ditemukan.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        File photoFile =
                createImageFile();

        if (photoFile == null) {
            Toast.makeText(
                    requireContext(),
                    "Gagal membuat file foto.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        try {
            currentPhotoUri =
                    FileProvider.getUriForFile(
                            requireContext(),
                            requireContext()
                                    .getPackageName()
                                    + ".provider",
                            photoFile
                    );

        } catch (Exception exception) {
            Toast.makeText(
                    requireContext(),
                    "Konfigurasi FileProvider tidak benar.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        cameraIntent.putExtra(
                MediaStore.EXTRA_OUTPUT,
                currentPhotoUri
        );

        cameraIntent.addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION
                        | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        );

        cameraLauncher.launch(cameraIntent);
    }

    private File createImageFile() {
        File picturesDirectory =
                requireContext().getExternalFilesDir(
                        Environment.DIRECTORY_PICTURES
                );

        if (picturesDirectory == null) {
            return null;
        }

        File reportDirectory =
                new File(
                        picturesDirectory,
                        "laporan"
                );

        if (!reportDirectory.exists()
                && !reportDirectory.mkdirs()
                && !reportDirectory.exists()) {

            return null;
        }

        return new File(
                reportDirectory,
                "laporan_"
                        + System.currentTimeMillis()
                        + ".jpg"
        );
    }

    private void hideKeyboard() {
        InputMethodManager inputMethodManager =
                (InputMethodManager) requireContext()
                        .getSystemService(
                                Context.INPUT_METHOD_SERVICE
                        );

        if (inputMethodManager != null
                && inputDescription != null) {

            inputMethodManager.hideSoftInputFromWindow(
                    inputDescription.getWindowToken(),
                    0
            );
        }

        inputRoadName.clearFocus();
        inputDescription.clearFocus();
    }

    private String safeValue(String value) {
        if (value == null) {
            return "";
        }

        return value.trim();
    }

    private void applyReportTheme() {
        if (rootView == null || getContext() == null) {
            return;
        }

        boolean darkMode =
                ThemeHelper.isDarkMode(requireContext());

        int backgroundColor =
                getColorValue(
                        darkMode
                                ? R.color.theme_dark_bg
                                : R.color.theme_light_bg
                );

        int surfaceColor =
                getColorValue(
                        darkMode
                                ? R.color.theme_dark_surface
                                : R.color.theme_light_surface
                );

        int surfaceSoftColor =
                getColorValue(
                        darkMode
                                ? R.color.theme_dark_surface_soft
                                : R.color.theme_light_surface_soft
                );

        int textMainColor =
                getColorValue(
                        darkMode
                                ? R.color.theme_dark_text_main
                                : R.color.theme_light_text_main
                );

        int textSecondColor =
                getColorValue(
                        darkMode
                                ? R.color.theme_dark_text_second
                                : R.color.theme_light_text_second
                );

        int textMutedColor =
                getColorValue(
                        darkMode
                                ? R.color.theme_dark_text_muted
                                : R.color.theme_light_text_muted
                );

        int accentColor =
                getColorValue(
                        darkMode
                                ? R.color.theme_dark_accent
                                : R.color.theme_light_accent
                );

        int borderColor =
                getColorValue(
                        darkMode
                                ? R.color.theme_dark_border
                                : R.color.theme_light_border
                );

        rootView.setBackgroundColor(backgroundColor);

        photoCard.setCardBackgroundColor(surfaceSoftColor);
        photoCard.setStrokeColor(borderColor);

        gpsCard.setCardBackgroundColor(surfaceColor);
        gpsCard.setStrokeColor(borderColor);

        formCard.setCardBackgroundColor(surfaceColor);
        formCard.setStrokeColor(borderColor);

        txtReportTitle.setTextColor(textMainColor);
        txtReportSubtitle.setTextColor(textSecondColor);

        txtGpsIcon.setTextColor(accentColor);
        txtGpsIcon.setBackgroundTintList(
                ColorStateList.valueOf(
                        surfaceSoftColor
                )
        );

        txtGpsLabel.setTextColor(accentColor);
        txtGpsLocation.setTextColor(textMainColor);
        txtGpsHint.setTextColor(textSecondColor);

        txtRoadLabel.setTextColor(textSecondColor);
        txtCategoryLabel.setTextColor(textSecondColor);
        txtDescriptionLabel.setTextColor(textSecondColor);

        inputRoadName.setTextColor(textMainColor);
        inputRoadName.setHintTextColor(textMutedColor);
        inputRoadName.setBackgroundTintList(
                ColorStateList.valueOf(accentColor)
        );

        inputDescription.setTextColor(textMainColor);
        inputDescription.setHintTextColor(textMutedColor);
        inputDescription.setBackgroundTintList(
                ColorStateList.valueOf(accentColor)
        );

        spinnerCategory.setBackgroundTintList(
                ColorStateList.valueOf(borderColor)
        );

        dividerRoad.setBackgroundColor(borderColor);
        dividerCategory.setBackgroundColor(borderColor);

        btnBackReport.setColorFilter(accentColor);
        btnBackReport.setBackgroundTintList(
                ColorStateList.valueOf(
                        Color.TRANSPARENT
                )
        );

        btnCamera.setTextColor(Color.WHITE);

        btnSendReport.setTextColor(Color.WHITE);
        btnSendReport.setIconTint(
                ColorStateList.valueOf(Color.WHITE)
        );
        btnSendReport.setBackgroundTintList(
                ColorStateList.valueOf(accentColor)
        );

        photoBottomOverlay.setBackgroundColor(
                Color.parseColor(
                        darkMode
                                ? "#66000000"
                                : "#33000000"
                )
        );

        if (currentPhotoUri == null) {
            imgPreview.setBackgroundColor(
                    surfaceSoftColor
            );

            imgPreview.setImageTintList(
                    ColorStateList.valueOf(
                            accentColor
                    )
            );
        }
    }

    private int getColorValue(int colorResource) {
        return ContextCompat.getColor(
                requireContext(),
                colorResource
        );
    }

    @Override
    public void onStart() {
        super.onStart();
        registerSaveResultReceiver();
    }

    @Override
    public void onResume() {
        super.onResume();

        updateGpsTextFromSavedLocation();
        applyReportTheme();
    }

    @Override
    public void onStop() {
        unregisterSaveResultReceiver();
        super.onStop();
    }

    @Override
    public void onDestroy() {
        if (geocoderExecutor != null) {
            geocoderExecutor.shutdownNow();
        }

        super.onDestroy();
    }
}
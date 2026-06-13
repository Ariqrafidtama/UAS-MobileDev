package com.example.laporwarga2;

import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

public class DetailReportActivity extends AppCompatActivity {

    private ImageButton btnBackDetail;
    private ImageView imgDetailReport;

    private TextView txtDetailCategory;
    private TextView txtDetailStatus;
    private TextView txtDetailDescription;
    private TextView txtDetailAddress;
    private TextView txtDetailCoordinate;
    private TextView txtDetailDate;

    private MapView detailMapView;
    private ReportModel report;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Configuration.getInstance().load(
                this,
                PreferenceManager.getDefaultSharedPreferences(this)
        );

        Configuration.getInstance().setUserAgentValue(
                getPackageName()
        );

        setContentView(R.layout.activity_detail_report);

        bindViews();

        btnBackDetail.setOnClickListener(v -> finish());

        report = getReportFromIntent();

        if (report == null) {
            Toast.makeText(
                    this,
                    "Data laporan tidak ditemukan.",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }

        showReportDetail();
        setupDetailMap();

        ThemeHelper.applyThemeToActivity(this);
    }

    private void bindViews() {
        btnBackDetail = findViewById(R.id.btnBackDetail);
        imgDetailReport = findViewById(R.id.imgDetailReport);

        txtDetailCategory = findViewById(R.id.txtDetailCategory);
        txtDetailStatus = findViewById(R.id.txtDetailStatus);
        txtDetailDescription = findViewById(R.id.txtDetailDescription);
        txtDetailAddress = findViewById(R.id.txtDetailAddress);
        txtDetailCoordinate = findViewById(R.id.txtDetailCoordinate);
        txtDetailDate = findViewById(R.id.txtDetailDate);

        detailMapView = findViewById(R.id.detailMapView);
    }

    private ReportModel getReportFromIntent() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return getIntent().getParcelableExtra(
                    "report",
                    ReportModel.class
            );
        }

        return getIntent().getParcelableExtra("report");
    }

    private void showReportDetail() {
        txtDetailCategory.setText(getSafeText(
                report.getCategory(),
                "Kategori tidak tersedia"
        ));

        txtDetailStatus.setText(getSafeText(
                report.getStatus(),
                "Diterima"
        ));

        txtDetailDescription.setText(getSafeText(
                report.getDescription(),
                "Keterangan tidak tersedia"
        ));

        txtDetailAddress.setText(getSafeText(
                report.getAddress(),
                "Alamat tidak tersedia"
        ));

        txtDetailDate.setText(getSafeText(
                report.getDate(),
                "Tanggal tidak tersedia"
        ));

        String latitude = getSafeText(
                report.getLatitude(),
                "-"
        );

        String longitude = getSafeText(
                report.getLongitude(),
                "-"
        );

        txtDetailCoordinate.setText(
                latitude + ", " + longitude
        );

        showReportImage();
    }

    private void showReportImage() {
        String localImageUri = report.getImageUri();

        if (localImageUri == null || localImageUri.trim().isEmpty()) {
            imgDetailReport.setImageResource(
                    android.R.drawable.ic_menu_report_image
            );

            return;
        }

        try {
            imgDetailReport.setImageURI(
                    Uri.parse(localImageUri)
            );
        } catch (Exception e) {
            imgDetailReport.setImageResource(
                    android.R.drawable.ic_menu_report_image
            );
        }
    }

    private void setupDetailMap() {
        detailMapView.setTileSource(
                TileSourceFactory.MAPNIK
        );

        detailMapView.setMultiTouchControls(true);
        detailMapView.getOverlays().clear();

        try {
            String latitude = report.getLatitude();
            String longitude = report.getLongitude();

            if (latitude == null
                    || latitude.trim().isEmpty()
                    || longitude == null
                    || longitude.trim().isEmpty()) {

                showDefaultMap();
                return;
            }

            double lat = Double.parseDouble(latitude);
            double lon = Double.parseDouble(longitude);

            GeoPoint reportPoint = new GeoPoint(lat, lon);

            detailMapView.getController().setZoom(18.0);
            detailMapView.getController().setCenter(reportPoint);

            Marker damageMarker = new Marker(detailMapView);

            damageMarker.setPosition(reportPoint);

            damageMarker.setAnchor(
                    Marker.ANCHOR_CENTER,
                    Marker.ANCHOR_CENTER
            );

            damageMarker.setTitle("Titik Kerusakan");

            damageMarker.setSubDescription(
                    getSafeText(report.getCategory(), "Laporan")
                            + " - "
                            + getSafeText(report.getAddress(), "Alamat tidak tersedia")
            );

            Drawable markerIcon = ContextCompat.getDrawable(
                    this,
                    R.drawable.ic_marker_damage
            );

            if (markerIcon != null) {
                damageMarker.setIcon(markerIcon);
            }

            detailMapView.getOverlays().add(damageMarker);

            damageMarker.showInfoWindow();

            detailMapView.invalidate();

        } catch (Exception e) {
            showDefaultMap();
        }
    }

    private void showDefaultMap() {
        GeoPoint defaultPoint = new GeoPoint(
                -6.914744,
                107.609810
        );

        detailMapView.getController().setZoom(15.0);
        detailMapView.getController().setCenter(defaultPoint);
        detailMapView.invalidate();

        Toast.makeText(
                this,
                "Koordinat laporan belum tersedia.",
                Toast.LENGTH_SHORT
        ).show();
    }

    private String getSafeText(
            String value,
            String defaultValue
    ) {
        if (value == null || value.trim().isEmpty()) {
            return defaultValue;
        }

        return value;
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (detailMapView != null) {
            detailMapView.onResume();
        }

        ThemeHelper.applyThemeToActivity(this);
    }

    @Override
    protected void onPause() {
        super.onPause();

        if (detailMapView != null) {
            detailMapView.onPause();
        }
    }

    @Override
    protected void onDestroy() {
        if (detailMapView != null) {
            detailMapView.onDetach();
        }

        super.onDestroy();
    }
}
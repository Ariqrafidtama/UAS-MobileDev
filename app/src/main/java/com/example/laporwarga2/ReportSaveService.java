package com.example.laporwarga2;

import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.IBinder;

import androidx.annotation.Nullable;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ReportSaveService extends Service {

    public static final String ACTION_REPORT_SAVE_RESULT =
            "com.example.laporwarga2.ACTION_REPORT_SAVE_RESULT";

    public static final String EXTRA_SUCCESS =
            "extra_success";

    public static final String EXTRA_REPORT_ID =
            "extra_report_id";

    public static final String EXTRA_ERROR_MESSAGE =
            "extra_error_message";

    public static final String EXTRA_USER_ID =
            "extra_user_id";

    public static final String EXTRA_CATEGORY =
            "extra_category";

    public static final String EXTRA_DESCRIPTION =
            "extra_description";

    public static final String EXTRA_IMAGE_URI =
            "extra_image_uri";

    public static final String EXTRA_LATITUDE =
            "extra_latitude";

    public static final String EXTRA_LONGITUDE =
            "extra_longitude";

    public static final String EXTRA_ADDRESS =
            "extra_address";

    public static final String EXTRA_DATE =
            "extra_date";

    private ExecutorService executorService;

    public static Intent createIntent(
            Context context,
            int userId,
            String category,
            String description,
            String imageUri,
            String latitude,
            String longitude,
            String address,
            String date
    ) {
        Intent intent =
                new Intent(
                        context,
                        ReportSaveService.class
                );

        intent.putExtra(EXTRA_USER_ID, userId);
        intent.putExtra(EXTRA_CATEGORY, category);
        intent.putExtra(EXTRA_DESCRIPTION, description);
        intent.putExtra(EXTRA_IMAGE_URI, imageUri);
        intent.putExtra(EXTRA_LATITUDE, latitude);
        intent.putExtra(EXTRA_LONGITUDE, longitude);
        intent.putExtra(EXTRA_ADDRESS, address);
        intent.putExtra(EXTRA_DATE, date);

        return intent;
    }

    @Override
    public void onCreate() {
        super.onCreate();

        executorService =
                Executors.newSingleThreadExecutor();

        NotificationHelper.createNotificationChannels(this);
    }

    @Override
    public int onStartCommand(
            Intent intent,
            int flags,
            int startId
    ) {
        if (intent == null) {
            stopSelf(startId);
            return START_NOT_STICKY;
        }

        int userId =
                intent.getIntExtra(
                        EXTRA_USER_ID,
                        -1
                );

        String category =
                safeValue(
                        intent.getStringExtra(
                                EXTRA_CATEGORY
                        )
                );

        String description =
                safeValue(
                        intent.getStringExtra(
                                EXTRA_DESCRIPTION
                        )
                );

        String imageUri =
                safeValue(
                        intent.getStringExtra(
                                EXTRA_IMAGE_URI
                        )
                );

        String latitude =
                safeValue(
                        intent.getStringExtra(
                                EXTRA_LATITUDE
                        )
                );

        String longitude =
                safeValue(
                        intent.getStringExtra(
                                EXTRA_LONGITUDE
                        )
                );

        String address =
                safeValue(
                        intent.getStringExtra(
                                EXTRA_ADDRESS
                        )
                );

        String date =
                safeValue(
                        intent.getStringExtra(
                                EXTRA_DATE
                        )
                );

        NotificationHelper.showSavingNotification(
                this,
                category
        );

        executorService.execute(() ->
                saveReport(
                        startId,
                        userId,
                        category,
                        description,
                        imageUri,
                        latitude,
                        longitude,
                        address,
                        date
                )
        );

        return START_NOT_STICKY;
    }

    private void saveReport(
            int startId,
            int userId,
            String category,
            String description,
            String imageUri,
            String latitude,
            String longitude,
            String address,
            String date
    ) {
        try {
            validateReport(
                    userId,
                    category,
                    description,
                    imageUri,
                    address,
                    date
            );

            LaporWargaDatabase database =
                    LaporWargaDatabase.getInstance(
                            getApplicationContext()
                    );

            ReportModel report =
                    new ReportModel(
                            0,
                            userId,
                            category,
                            description,
                            imageUri,
                            "",
                            latitude,
                            longitude,
                            address,
                            date,
                            "Tersimpan Lokal"
                    );

            long insertedId =
                    database
                            .reportDao()
                            .insertReport(report);

            if (insertedId <= 0) {
                throw new Exception(
                        "RoomDB tidak mengembalikan ID laporan."
                );
            }

            NotificationHelper.showReportSavedNotification(
                    this,
                    category
            );

            sendResultBroadcast(
                    true,
                    (int) insertedId,
                    ""
            );

        } catch (Exception exception) {
            String errorMessage =
                    getErrorMessage(exception);

            NotificationHelper.showReportSaveFailedNotification(
                    this,
                    errorMessage
            );

            sendResultBroadcast(
                    false,
                    -1,
                    errorMessage
            );

        } finally {
            stopSelf(startId);
        }
    }

    private void validateReport(
            int userId,
            String category,
            String description,
            String imageUri,
            String address,
            String date
    ) throws Exception {
        if (userId <= 0) {
            throw new Exception(
                    "Session akun pengguna tidak ditemukan."
            );
        }

        if (category.isEmpty()) {
            throw new Exception(
                    "Kategori laporan belum dipilih."
            );
        }

        if (description.isEmpty()) {
            throw new Exception(
                    "Keterangan laporan belum diisi."
            );
        }

        if (imageUri.isEmpty()) {
            throw new Exception(
                    "Foto laporan belum tersedia."
            );
        }

        if (address.isEmpty()) {
            throw new Exception(
                    "Alamat laporan belum diisi."
            );
        }

        if (date.isEmpty()) {
            throw new Exception(
                    "Tanggal laporan belum tersedia."
            );
        }
    }

    private void sendResultBroadcast(
            boolean success,
            int reportId,
            String errorMessage
    ) {
        Intent resultIntent =
                new Intent(
                        ACTION_REPORT_SAVE_RESULT
                );

        /*
         * Membatasi broadcast agar hanya diterima aplikasi ini.
         */
        resultIntent.setPackage(
                getPackageName()
        );

        resultIntent.putExtra(
                EXTRA_SUCCESS,
                success
        );

        resultIntent.putExtra(
                EXTRA_REPORT_ID,
                reportId
        );

        resultIntent.putExtra(
                EXTRA_ERROR_MESSAGE,
                errorMessage
        );

        sendBroadcast(resultIntent);
    }

    private String safeValue(String value) {
        if (value == null) {
            return "";
        }

        return value.trim();
    }

    private String getErrorMessage(Exception exception) {
        if (exception == null
                || exception.getMessage() == null
                || exception.getMessage().trim().isEmpty()) {

            return "Terjadi kesalahan yang tidak diketahui.";
        }

        return exception.getMessage();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        /*
         * Service ini adalah started service, bukan bound service.
         */
        return null;
    }

    @Override
    public void onDestroy() {
        if (executorService != null) {
            executorService.shutdown();
        }

        super.onDestroy();
    }
}
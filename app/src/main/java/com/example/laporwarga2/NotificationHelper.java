package com.example.laporwarga2;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

public final class NotificationHelper {

    public static final String CHANNEL_REPORT_STATUS =
            "laporwarga_report_status";

    public static final String CHANNEL_PUSH_MESSAGE =
            "laporwarga_push_channel";

    private static final int NOTIFICATION_SAVING_ID = 2101;
    private static final int NOTIFICATION_SAVED_ID = 2102;
    private static final int NOTIFICATION_FAILED_ID = 2103;

    private NotificationHelper() {
        // Utility class tidak perlu dibuat objeknya.
    }

    public static void createNotificationChannels(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }

        NotificationManager notificationManager =
                (NotificationManager) context.getSystemService(
                        Context.NOTIFICATION_SERVICE
                );

        if (notificationManager == null) {
            return;
        }

        NotificationChannel reportChannel =
                new NotificationChannel(
                        CHANNEL_REPORT_STATUS,
                        "Status Laporan",
                        NotificationManager.IMPORTANCE_DEFAULT
                );

        reportChannel.setDescription(
                "Menampilkan status penyimpanan laporan warga."
        );

        NotificationChannel pushChannel =
                new NotificationChannel(
                        CHANNEL_PUSH_MESSAGE,
                        "Pesan LaporWarga",
                        NotificationManager.IMPORTANCE_HIGH
                );

        pushChannel.setDescription(
                "Menampilkan pemberitahuan yang dikirim melalui Firebase Cloud Messaging."
        );

        notificationManager.createNotificationChannel(reportChannel);
        notificationManager.createNotificationChannel(pushChannel);
    }

    public static void showSavingNotification(
            Context context,
            String category
    ) {
        if (!canPostNotifications(context)) {
            return;
        }

        Notification notification =
                new NotificationCompat.Builder(
                        context,
                        CHANNEL_REPORT_STATUS
                )
                        .setSmallIcon(R.drawable.ic_notification_lapor)
                        .setContentTitle("Menyimpan Laporan")
                        .setContentText(
                                safeText(
                                        category,
                                        "Laporan"
                                ) + " sedang disimpan ke RoomDB."
                        )
                        .setPriority(NotificationCompat.PRIORITY_LOW)
                        .setOngoing(true)
                        .setOnlyAlertOnce(true)
                        .setContentIntent(createMainPendingIntent(context))
                        .build();

        NotificationManagerCompat
                .from(context)
                .notify(
                        NOTIFICATION_SAVING_ID,
                        notification
                );
    }

    public static void showReportSavedNotification(
            Context context,
            String category
    ) {
        cancelSavingNotification(context);

        if (!canPostNotifications(context)) {
            return;
        }

        String safeCategory =
                safeText(category, "Laporan");

        Notification notification =
                new NotificationCompat.Builder(
                        context,
                        CHANNEL_REPORT_STATUS
                )
                        .setSmallIcon(R.drawable.ic_notification_lapor)
                        .setContentTitle("Laporan Berhasil Disimpan")
                        .setContentText(
                                safeCategory
                                        + " berhasil disimpan ke RoomDB."
                        )
                        .setStyle(
                                new NotificationCompat.BigTextStyle()
                                        .bigText(
                                                safeCategory
                                                        + " berhasil disimpan ke RoomDB dan dapat dilihat pada menu Riwayat."
                                        )
                        )
                        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                        .setAutoCancel(true)
                        .setContentIntent(createMainPendingIntent(context))
                        .build();

        NotificationManagerCompat
                .from(context)
                .notify(
                        NOTIFICATION_SAVED_ID,
                        notification
                );
    }

    public static void showReportSaveFailedNotification(
            Context context,
            String errorMessage
    ) {
        cancelSavingNotification(context);

        if (!canPostNotifications(context)) {
            return;
        }

        Notification notification =
                new NotificationCompat.Builder(
                        context,
                        CHANNEL_REPORT_STATUS
                )
                        .setSmallIcon(R.drawable.ic_notification_lapor)
                        .setContentTitle("Laporan Gagal Disimpan")
                        .setContentText(
                                safeText(
                                        errorMessage,
                                        "Terjadi kesalahan saat menyimpan laporan."
                                )
                        )
                        .setStyle(
                                new NotificationCompat.BigTextStyle()
                                        .bigText(
                                                safeText(
                                                        errorMessage,
                                                        "Terjadi kesalahan saat menyimpan laporan."
                                                )
                                        )
                        )
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setAutoCancel(true)
                        .setContentIntent(createMainPendingIntent(context))
                        .build();

        NotificationManagerCompat
                .from(context)
                .notify(
                        NOTIFICATION_FAILED_ID,
                        notification
                );
    }

    public static void showPushNotification(
            Context context,
            String title,
            String body
    ) {
        if (!canPostNotifications(context)) {
            return;
        }

        Notification notification =
                new NotificationCompat.Builder(
                        context,
                        CHANNEL_PUSH_MESSAGE
                )
                        .setSmallIcon(R.drawable.ic_notification_lapor)
                        .setContentTitle(
                                safeText(
                                        title,
                                        "LaporWarga"
                                )
                        )
                        .setContentText(
                                safeText(
                                        body,
                                        "Ada pemberitahuan baru."
                                )
                        )
                        .setStyle(
                                new NotificationCompat.BigTextStyle()
                                        .bigText(
                                                safeText(
                                                        body,
                                                        "Ada pemberitahuan baru."
                                                )
                                        )
                        )
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setAutoCancel(true)
                        .setContentIntent(createMainPendingIntent(context))
                        .build();

        int notificationId =
                (int) (System.currentTimeMillis() % Integer.MAX_VALUE);

        NotificationManagerCompat
                .from(context)
                .notify(
                        notificationId,
                        notification
                );
    }

    public static void cancelSavingNotification(Context context) {
        NotificationManagerCompat
                .from(context)
                .cancel(NOTIFICATION_SAVING_ID);
    }

    private static PendingIntent createMainPendingIntent(
            Context context
    ) {
        Intent intent =
                new Intent(
                        context,
                        MainActivity.class
                );

        intent.addFlags(
                Intent.FLAG_ACTIVITY_CLEAR_TOP
                        | Intent.FLAG_ACTIVITY_SINGLE_TOP
        );

        int flags =
                PendingIntent.FLAG_UPDATE_CURRENT;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }

        return PendingIntent.getActivity(
                context,
                1001,
                intent,
                flags
        );
    }

    private static boolean canPostNotifications(
            Context context
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return true;
        }

        return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED;
    }

    private static String safeText(
            String value,
            String defaultValue
    ) {
        if (value == null || value.trim().isEmpty()) {
            return defaultValue;
        }

        return value.trim();
    }
}
package com.example.laporwarga2;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.annotation.NonNull;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.Map;

public class LaporWargaMessagingService
        extends FirebaseMessagingService {

    private static final String TAG =
            "LAPORWARGA_FCM";

    private static final String FCM_PREF_NAME =
            "laporwarga_fcm_preferences";

    private static final String KEY_FCM_TOKEN =
            "fcm_token";

    @Override
    public void onMessageReceived(
            @NonNull RemoteMessage remoteMessage
    ) {
        super.onMessageReceived(remoteMessage);

        String title = "";
        String body = "";

        RemoteMessage.Notification notification =
                remoteMessage.getNotification();

        if (notification != null) {
            title = safeValue(
                    notification.getTitle()
            );

            body = safeValue(
                    notification.getBody()
            );
        }

        Map<String, String> data =
                remoteMessage.getData();

        if (title.isEmpty() && data.containsKey("title")) {
            title = safeValue(
                    data.get("title")
            );
        }

        if (body.isEmpty() && data.containsKey("body")) {
            body = safeValue(
                    data.get("body")
            );
        }

        if (title.isEmpty()) {
            title = "LaporWarga";
        }

        if (body.isEmpty()) {
            body = "Ada pemberitahuan baru untuk Anda.";
        }

        NotificationHelper.showPushNotification(
                this,
                title,
                body
        );
    }

    @Override
    public void onNewToken(
            @NonNull String token
    ) {
        super.onNewToken(token);

        saveToken(token);

        Log.d(
                TAG,
                "FCM_TOKEN: " + token
        );
    }

    private void saveToken(String token) {
        SharedPreferences preferences =
                getSharedPreferences(
                        FCM_PREF_NAME,
                        Context.MODE_PRIVATE
                );

        preferences.edit()
                .putString(
                        KEY_FCM_TOKEN,
                        token
                )
                .apply();
    }

    private String safeValue(String value) {
        if (value == null) {
            return "";
        }

        return value.trim();
    }
}
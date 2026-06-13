package com.example.laporwarga2;

import android.app.Application;

public class LaporWargaApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();

        /*
         * Membuat channel notifikasi sejak aplikasi pertama kali dijalankan.
         */
        NotificationHelper.createNotificationChannels(this);
    }
}
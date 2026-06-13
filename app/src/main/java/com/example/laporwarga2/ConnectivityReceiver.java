package com.example.laporwarga2;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class ConnectivityReceiver extends BroadcastReceiver {

    public interface ConnectivityListener {
        void onConnectivityChanged(boolean hasInternet);
    }

    private final ConnectivityListener listener;

    public ConnectivityReceiver(
            ConnectivityListener listener
    ) {
        this.listener = listener;
    }

    @Override
    public void onReceive(
            Context context,
            Intent intent
    ) {
        boolean hasInternet =
                NetworkUtils.isInternetAvailable(context);

        if (listener != null) {
            listener.onConnectivityChanged(
                    hasInternet
            );
        }
    }
}
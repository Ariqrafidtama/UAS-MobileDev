package com.example.laporwarga2;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.messaging.FirebaseMessaging;

public class MainActivity extends AppCompatActivity {

    private static final int NOTIFICATION_PERMISSION_REQUEST = 3010;
    private static final String TAG_FCM = "LAPORWARGA_FCM";

    private TextView txtNetworkStatus;
    private BottomNavigationView bottomNavigation;
    private NavController navController;

    private ConnectivityReceiver connectivityReceiver;
    private boolean connectivityReceiverRegistered = false;

    private final Handler networkPopupHandler =
            new Handler(Looper.getMainLooper());

    private Boolean lastInternetState = null;

    private final Runnable hideNetworkPopupRunnable =
            this::hideNetworkPopup;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (!isUserLoggedIn()) {
            openLoginPage();
            return;
        }

        setContentView(R.layout.activity_main);

        txtNetworkStatus =
                findViewById(R.id.txtNetworkStatus);

        bottomNavigation =
                findViewById(R.id.bottomNavigation);

        setupBottomNavigation();

        NotificationHelper.createNotificationChannels(this);
        requestNotificationPermissionIfNeeded();
        fetchFirebaseToken();

        ThemeHelper.applyThemeToActivity(this);
    }

    private boolean isUserLoggedIn() {
        SharedPreferences preferences =
                getSharedPreferences(
                        AppSession.PREF_NAME,
                        Context.MODE_PRIVATE
                );

        return preferences.getBoolean(
                AppSession.KEY_IS_LOGGED_IN,
                false
        );
    }

    private void openLoginPage() {
        Intent intent =
                new Intent(
                        MainActivity.this,
                        LoginActivity.class
                );

        startActivity(intent);
        finish();
    }

    private void setupBottomNavigation() {
        if (bottomNavigation == null) {
            Toast.makeText(
                    this,
                    "Bottom navigation tidak ditemukan.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        NavHostFragment navHostFragment =
                (NavHostFragment) getSupportFragmentManager()
                        .findFragmentById(
                                R.id.navHostFragment
                        );

        if (navHostFragment == null) {
            Toast.makeText(
                    this,
                    "NavHostFragment tidak ditemukan.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        navController =
                navHostFragment.getNavController();

        /*
         * ID item pada bottom_nav_menu.xml wajib sama
         * dengan ID destination pada nav_graph.xml.
         */
        NavigationUI.setupWithNavController(
                bottomNavigation,
                navController
        );

        navController.addOnDestinationChangedListener(
                (controller, destination, arguments) ->
                        ThemeHelper.applyThemeToActivity(this)
        );
    }

    private void registerConnectivityReceiver() {
        if (connectivityReceiverRegistered) {
            return;
        }

        connectivityReceiver =
                new ConnectivityReceiver(
                        hasInternet ->
                                updateNetworkPopup(
                                        hasInternet,
                                        false
                                )
                );

        IntentFilter filter =
                new IntentFilter(
                        ConnectivityManager.CONNECTIVITY_ACTION
                );

        ContextCompat.registerReceiver(
                this,
                connectivityReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
        );

        connectivityReceiverRegistered = true;

        updateNetworkPopup(
                NetworkUtils.isInternetAvailable(this),
                true
        );
    }

    private void unregisterConnectivityReceiver() {
        if (!connectivityReceiverRegistered
                || connectivityReceiver == null) {
            return;
        }

        try {
            unregisterReceiver(
                    connectivityReceiver
            );
        } catch (Exception ignored) {
        }

        connectivityReceiverRegistered = false;
        connectivityReceiver = null;
    }

    private void updateNetworkPopup(
            boolean hasInternet,
            boolean forceShow
    ) {
        if (txtNetworkStatus == null) {
            return;
        }

        boolean stateChanged =
                lastInternetState == null
                        || lastInternetState != hasInternet;

        lastInternetState = hasInternet;

        networkPopupHandler.removeCallbacks(
                hideNetworkPopupRunnable
        );

        if (hasInternet) {
            txtNetworkStatus.setText(
                    "Jaringan internet tersedia."
            );

            txtNetworkStatus.setBackgroundResource(
                    R.drawable.bg_network_success
            );

            txtNetworkStatus.setTextColor(
                    ContextCompat.getColor(
                            this,
                            R.color.chip_success_text
                    )
            );

            if (stateChanged || forceShow) {
                showNetworkPopup();
            }

            networkPopupHandler.postDelayed(
                    hideNetworkPopupRunnable,
                    5000
            );

        } else {
            txtNetworkStatus.setText(
                    "Tidak ada koneksi internet. Data lokal dan Riwayat tetap dapat digunakan."
            );

            txtNetworkStatus.setBackgroundResource(
                    R.drawable.bg_network_error
            );

            txtNetworkStatus.setTextColor(
                    ContextCompat.getColor(
                            this,
                            R.color.white
                    )
            );

            /*
             * Popup merah tidak dihilangkan sampai jaringan kembali.
             */
            showNetworkPopup();
        }
    }

    private void showNetworkPopup() {
        if (txtNetworkStatus == null) {
            return;
        }

        txtNetworkStatus.animate().cancel();

        if (txtNetworkStatus.getVisibility() != View.VISIBLE) {
            txtNetworkStatus.setAlpha(0f);
            txtNetworkStatus.setTranslationY(-40f);
            txtNetworkStatus.setVisibility(View.VISIBLE);
        }

        txtNetworkStatus.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(300)
                .start();
    }

    private void hideNetworkPopup() {
        if (txtNetworkStatus == null
                || txtNetworkStatus.getVisibility() != View.VISIBLE) {
            return;
        }

        txtNetworkStatus.animate().cancel();

        txtNetworkStatus.animate()
                .alpha(0f)
                .translationY(-40f)
                .setDuration(300)
                .withEndAction(() ->
                        txtNetworkStatus.setVisibility(
                                View.GONE
                        )
                )
                .start();
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT
                < Build.VERSION_CODES.TIRAMISU) {
            return;
        }

        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED) {
            return;
        }

        ActivityCompat.requestPermissions(
                this,
                new String[]{
                        Manifest.permission.POST_NOTIFICATIONS
                },
                NOTIFICATION_PERMISSION_REQUEST
        );
    }

    private void fetchFirebaseToken() {
        FirebaseMessaging
                .getInstance()
                .getToken()
                .addOnCompleteListener(task -> {
                    if (!task.isSuccessful()) {
                        Log.e(
                                TAG_FCM,
                                "Gagal mengambil token FCM.",
                                task.getException()
                        );

                        return;
                    }

                    String token =
                            task.getResult();

                    Log.d(
                            TAG_FCM,
                            "FCM_TOKEN: " + token
                    );

                    getSharedPreferences(
                            "laporwarga_fcm_preferences",
                            Context.MODE_PRIVATE
                    )
                            .edit()
                            .putString(
                                    "fcm_token",
                                    token
                            )
                            .apply();
                });
    }

    public void openReportPage() {
        if (bottomNavigation != null) {
            bottomNavigation.setSelectedItemId(
                    R.id.nav_report
            );
        }
    }

    public void openHistoryPage() {
        if (bottomNavigation != null) {
            bottomNavigation.setSelectedItemId(
                    R.id.nav_history
            );
        }
    }

    public boolean isInternetReady() {
        return NetworkUtils.isInternetAvailable(this);
    }

    public void refreshNetworkBanner() {
        updateNetworkPopup(
                NetworkUtils.isInternetAvailable(this),
                true
        );
    }

    @Override
    protected void onStart() {
        super.onStart();
        registerConnectivityReceiver();
    }

    @Override
    protected void onResume() {
        super.onResume();
        ThemeHelper.applyThemeToActivity(this);
    }

    @Override
    protected void onStop() {
        unregisterConnectivityReceiver();
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        networkPopupHandler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    @Override
    public boolean onSupportNavigateUp() {
        if (navController != null) {
            return navController.navigateUp()
                    || super.onSupportNavigateUp();
        }

        return super.onSupportNavigateUp();
    }
}
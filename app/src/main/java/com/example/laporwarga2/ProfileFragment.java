package com.example.laporwarga2;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Switch;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

public class ProfileFragment extends Fragment {

    private View rootView;

    private TextView txtProfileTitle;
    private TextView txtProfileHeaderSubtitle;
    private TextView txtProfileName;
    private TextView txtProfileSubtitle;
    private TextView txtProfileNik;
    private TextView txtProfileAccountId;
    private TextView txtThemeLabel;
    private TextView txtThemeDesc;

    private MaterialCardView profileCard;
    private MaterialCardView accountCard;
    private MaterialCardView themeCard;

    private Switch switchTheme;
    private MaterialButton btnLogout;

    private LaporWargaDatabase database;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState
    ) {
        super.onViewCreated(view, savedInstanceState);

        rootView = view;
        database = LaporWargaDatabase.getInstance(requireContext());

        txtProfileTitle = view.findViewById(R.id.txtProfileTitle);
        txtProfileHeaderSubtitle = view.findViewById(R.id.txtProfileHeaderSubtitle);
        txtProfileName = view.findViewById(R.id.txtProfileName);
        txtProfileSubtitle = view.findViewById(R.id.txtProfileSubtitle);
        txtProfileNik = view.findViewById(R.id.txtProfileNik);
        txtProfileAccountId = view.findViewById(R.id.txtProfileAccountId);
        txtThemeLabel = view.findViewById(R.id.txtThemeLabel);
        txtThemeDesc = view.findViewById(R.id.txtThemeDesc);

        profileCard = view.findViewById(R.id.profileCard);
        accountCard = view.findViewById(R.id.accountCard);
        themeCard = view.findViewById(R.id.themeCard);

        switchTheme = view.findViewById(R.id.switchTheme);
        btnLogout = view.findViewById(R.id.btnLogout);

        setupProfileData();
        setupThemeSwitch();
        setupLogoutButton();
        applyProfileTheme();
    }

    @Override
    public void onResume() {
        super.onResume();
        setupProfileData();
        applyProfileTheme();
    }

    private int getLoggedUserId() {
        SharedPreferences prefs = requireContext().getSharedPreferences(AppSession.PREF_NAME, Context.MODE_PRIVATE);
        return prefs.getInt(AppSession.KEY_LOGGED_ACCOUNT_ID, -1);
    }

    private void setupProfileData() {
        if (getContext() == null) {
            return;
        }

        int userId = getLoggedUserId();

        UserEntity user = database.userDao().getUserById(userId);

        if (user == null) {
            txtProfileName.setText("Pengguna");
            txtProfileSubtitle.setText("Aplikasi pelaporan kerusakan lingkungan");
            txtProfileNik.setText("-");
            txtProfileAccountId.setText("-");
            return;
        }

        txtProfileName.setText(user.getUsername());
        txtProfileSubtitle.setText("Aplikasi pelaporan kerusakan lingkungan");
        txtProfileNik.setText(user.getNik());
        txtProfileAccountId.setText(String.valueOf(user.getId()));
    }

    private void setupThemeSwitch() {
        if (switchTheme == null || getContext() == null) {
            return;
        }

        boolean isDark = ThemeHelper.isDarkMode(requireContext());

        switchTheme.setOnCheckedChangeListener(null);
        switchTheme.setChecked(isDark);

        switchTheme.setOnCheckedChangeListener((buttonView, isChecked) -> {
            SharedPreferences prefs = requireContext().getSharedPreferences(AppSession.PREF_NAME, Context.MODE_PRIVATE);

            prefs.edit()
                    .putBoolean(AppSession.KEY_DARK_MODE, isChecked)
                    .apply();

            applyProfileTheme();

            if (getActivity() instanceof MainActivity) {
                ThemeHelper.applyThemeToActivity((MainActivity) getActivity());
            }
        });
    }

    private void setupLogoutButton() {
        btnLogout.setOnClickListener(v -> showLogoutConfirmation());
    }

    private void showLogoutConfirmation() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Logout")
                .setMessage("Apakah kamu yakin ingin keluar dari akun ini?")
                .setPositiveButton("Logout", (dialog, which) -> logoutUser())
                .setNegativeButton("Batal", null)
                .show();
    }

    private void logoutUser() {
        SharedPreferences prefs = requireContext().getSharedPreferences(AppSession.PREF_NAME, Context.MODE_PRIVATE);

        boolean darkMode = prefs.getBoolean(AppSession.KEY_DARK_MODE, false);
        boolean rememberMe = prefs.getBoolean(AppSession.KEY_REMEMBER_ME, false);
        String rememberedLogin = prefs.getString(AppSession.KEY_REMEMBER_LOGIN, "");
        String rememberedPassword = prefs.getString(AppSession.KEY_REMEMBER_PASSWORD, "");

        SharedPreferences.Editor editor = prefs.edit();
        editor.clear();

        editor.putBoolean(AppSession.KEY_DARK_MODE, darkMode);

        if (rememberMe) {
            editor.putBoolean(AppSession.KEY_REMEMBER_ME, true);
            editor.putString(AppSession.KEY_REMEMBER_LOGIN, rememberedLogin);
            editor.putString(AppSession.KEY_REMEMBER_PASSWORD, rememberedPassword);
        } else {
            editor.putBoolean(AppSession.KEY_REMEMBER_ME, false);
            editor.remove(AppSession.KEY_REMEMBER_LOGIN);
            editor.remove(AppSession.KEY_REMEMBER_PASSWORD);
        }

        editor.apply();

        Intent intent = new Intent(requireContext(), LoginActivity.class);
        startActivity(intent);

        if (getActivity() != null) {
            getActivity().finish();
        }
    }

    private void applyProfileTheme() {
        if (getContext() == null || rootView == null) {
            return;
        }

        boolean isDark = ThemeHelper.isDarkMode(requireContext());

        int bgColor = getColorValue(isDark ? R.color.theme_dark_bg : R.color.theme_light_bg);
        int surfaceColor = getColorValue(isDark ? R.color.theme_dark_surface : R.color.theme_light_surface);
        int textMainColor = getColorValue(isDark ? R.color.theme_dark_text_main : R.color.theme_light_text_main);
        int textSecondColor = getColorValue(isDark ? R.color.theme_dark_text_second : R.color.theme_light_text_second);
        int accentColor = getColorValue(isDark ? R.color.theme_dark_accent : R.color.theme_light_accent);
        int borderColor = getColorValue(isDark ? R.color.theme_dark_border : R.color.theme_light_border);

        rootView.setBackgroundColor(bgColor);

        txtProfileTitle.setTextColor(textMainColor);
        txtProfileHeaderSubtitle.setTextColor(textSecondColor);
        txtProfileName.setTextColor(textMainColor);
        txtProfileSubtitle.setTextColor(textSecondColor);
        txtProfileNik.setTextColor(textMainColor);
        txtProfileAccountId.setTextColor(textMainColor);
        txtThemeLabel.setTextColor(textMainColor);
        txtThemeDesc.setTextColor(textSecondColor);

        profileCard.setCardBackgroundColor(surfaceColor);
        profileCard.setStrokeColor(borderColor);

        accountCard.setCardBackgroundColor(surfaceColor);
        accountCard.setStrokeColor(borderColor);

        themeCard.setCardBackgroundColor(surfaceColor);
        themeCard.setStrokeColor(borderColor);

        switchTheme.setThumbTintList(ColorStateList.valueOf(accentColor));
        btnLogout.setBackgroundTintList(ColorStateList.valueOf(getColorValue(R.color.danger)));
        btnLogout.setTextColor(getColorValue(R.color.white));
    }

    private int getColorValue(int colorRes) {
        return ContextCompat.getColor(requireContext(), colorRes);
    }
}
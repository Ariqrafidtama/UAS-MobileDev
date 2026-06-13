package com.example.laporwarga2;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

public class RegisterActivity extends AppCompatActivity {

    private EditText inputRegisterUsername;
    private EditText inputRegisterNik;
    private EditText inputRegisterPassword;
    private EditText inputRegisterConfirmPassword;
    private Switch switchRegisterTheme;
    private MaterialButton btnRegister;
    private TextView txtGoLogin;
    private TextView txtRegisterTitle;
    private TextView txtRegisterSubtitle;
    private TextView txtRegisterThemeLabel;
    private MaterialCardView registerCard;

    private LaporWargaDatabase database;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        database = LaporWargaDatabase.getInstance(this);

        inputRegisterUsername = findViewById(R.id.inputRegisterUsername);
        inputRegisterNik = findViewById(R.id.inputRegisterNik);
        inputRegisterPassword = findViewById(R.id.inputRegisterPassword);
        inputRegisterConfirmPassword = findViewById(R.id.inputRegisterConfirmPassword);
        switchRegisterTheme = findViewById(R.id.switchRegisterTheme);
        btnRegister = findViewById(R.id.btnRegister);
        txtGoLogin = findViewById(R.id.txtGoLogin);
        txtRegisterTitle = findViewById(R.id.txtRegisterTitle);
        txtRegisterSubtitle = findViewById(R.id.txtRegisterSubtitle);
        txtRegisterThemeLabel = findViewById(R.id.txtRegisterThemeLabel);
        registerCard = findViewById(R.id.registerCard);

        setupThemeSwitch();
        applyRegisterTheme();

        btnRegister.setOnClickListener(v -> registerUser());
        txtGoLogin.setOnClickListener(v -> finish());
    }

    private void registerUser() {
        String username = inputRegisterUsername.getText().toString().trim();
        String nik = inputRegisterNik.getText().toString().trim();
        String password = inputRegisterPassword.getText().toString().trim();
        String confirmPassword = inputRegisterConfirmPassword.getText().toString().trim();

        if (username.isEmpty()) {
            inputRegisterUsername.setError("Nama pengguna wajib diisi");
            inputRegisterUsername.requestFocus();
            return;
        }

        if (nik.isEmpty()) {
            inputRegisterNik.setError("NIK wajib diisi");
            inputRegisterNik.requestFocus();
            return;
        }

        if (nik.length() < 8) {
            inputRegisterNik.setError("NIK terlalu pendek");
            inputRegisterNik.requestFocus();
            return;
        }

        if (password.isEmpty()) {
            inputRegisterPassword.setError("Password wajib diisi");
            inputRegisterPassword.requestFocus();
            return;
        }

        if (password.length() < 4) {
            inputRegisterPassword.setError("Password minimal 4 karakter");
            inputRegisterPassword.requestFocus();
            return;
        }

        if (confirmPassword.isEmpty()) {
            inputRegisterConfirmPassword.setError("Konfirmasi password wajib diisi");
            inputRegisterConfirmPassword.requestFocus();
            return;
        }

        if (!password.equals(confirmPassword)) {
            inputRegisterConfirmPassword.setError("Password tidak sama");
            inputRegisterConfirmPassword.requestFocus();
            return;
        }

        UserEntity usernameCheck = database.userDao().getUserByUsername(username);
        if (usernameCheck != null) {
            inputRegisterUsername.setError("Nama pengguna sudah terdaftar");
            inputRegisterUsername.requestFocus();
            return;
        }

        UserEntity nikCheck = database.userDao().getUserByNik(nik);
        if (nikCheck != null) {
            inputRegisterNik.setError("NIK sudah terdaftar");
            inputRegisterNik.requestFocus();
            return;
        }

        UserEntity user = new UserEntity(username, nik, password);
        long result = database.userDao().insertUser(user);

        if (result <= 0) {
            Toast.makeText(this, "Register gagal. Silakan coba lagi.", Toast.LENGTH_SHORT).show();
            return;
        }

        Toast.makeText(this, "Register berhasil. Silakan login.", Toast.LENGTH_LONG).show();
        finish();
    }

    private void setupThemeSwitch() {
        SharedPreferences prefs = getSharedPreferences(AppSession.PREF_NAME, Context.MODE_PRIVATE);
        boolean isDark = prefs.getBoolean(AppSession.KEY_DARK_MODE, false);

        switchRegisterTheme.setOnCheckedChangeListener(null);
        switchRegisterTheme.setChecked(isDark);

        switchRegisterTheme.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit()
                    .putBoolean(AppSession.KEY_DARK_MODE, isChecked)
                    .apply();

            applyRegisterTheme();
        });
    }

    private void applyRegisterTheme() {
        SharedPreferences prefs = getSharedPreferences(AppSession.PREF_NAME, Context.MODE_PRIVATE);
        boolean isDark = prefs.getBoolean(AppSession.KEY_DARK_MODE, false);

        int bgColor = getColorValue(isDark ? R.color.theme_dark_bg : R.color.theme_light_bg);
        int surfaceColor = getColorValue(isDark ? R.color.theme_dark_surface : R.color.theme_light_surface);
        int textMainColor = getColorValue(isDark ? R.color.theme_dark_text_main : R.color.theme_light_text_main);
        int textSecondColor = getColorValue(isDark ? R.color.theme_dark_text_second : R.color.theme_light_text_second);
        int textMutedColor = getColorValue(isDark ? R.color.theme_dark_text_muted : R.color.theme_light_text_muted);
        int accentColor = getColorValue(isDark ? R.color.theme_dark_accent : R.color.theme_light_accent);
        int borderColor = getColorValue(isDark ? R.color.theme_dark_border : R.color.theme_light_border);

        findViewById(R.id.registerRoot).setBackgroundColor(bgColor);

        registerCard.setCardBackgroundColor(surfaceColor);
        registerCard.setStrokeColor(borderColor);

        txtRegisterTitle.setTextColor(textMainColor);
        txtRegisterSubtitle.setTextColor(textSecondColor);
        txtRegisterThemeLabel.setTextColor(textSecondColor);
        txtGoLogin.setTextColor(accentColor);

        inputRegisterUsername.setTextColor(textMainColor);
        inputRegisterUsername.setHintTextColor(textMutedColor);
        inputRegisterUsername.setBackgroundTintList(ColorStateList.valueOf(accentColor));

        inputRegisterNik.setTextColor(textMainColor);
        inputRegisterNik.setHintTextColor(textMutedColor);
        inputRegisterNik.setBackgroundTintList(ColorStateList.valueOf(accentColor));

        inputRegisterPassword.setTextColor(textMainColor);
        inputRegisterPassword.setHintTextColor(textMutedColor);
        inputRegisterPassword.setBackgroundTintList(ColorStateList.valueOf(accentColor));

        inputRegisterConfirmPassword.setTextColor(textMainColor);
        inputRegisterConfirmPassword.setHintTextColor(textMutedColor);
        inputRegisterConfirmPassword.setBackgroundTintList(ColorStateList.valueOf(accentColor));

        btnRegister.setBackgroundTintList(ColorStateList.valueOf(accentColor));
        btnRegister.setTextColor(ContextCompat.getColor(this, R.color.white));

        switchRegisterTheme.setThumbTintList(ColorStateList.valueOf(accentColor));
    }

    private int getColorValue(int colorRes) {
        return ContextCompat.getColor(this, colorRes);
    }
}
package com.example.laporwarga2;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

public class LoginActivity extends AppCompatActivity {

    private EditText inputLoginUser;
    private EditText inputLoginPassword;
    private CheckBox checkboxRememberMe;
    private Switch switchLoginTheme;
    private MaterialButton btnLogin;
    private TextView txtGoRegister;
    private TextView txtLoginTitle;
    private TextView txtLoginSubtitle;
    private TextView txtLoginThemeLabel;
    private MaterialCardView loginCard;

    private LaporWargaDatabase database;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (isUserAlreadyLoggedIn()) {
            openMainPage();
            return;
        }

        setContentView(R.layout.activity_login);

        database = LaporWargaDatabase.getInstance(this);

        inputLoginUser = findViewById(R.id.inputLoginUser);
        inputLoginPassword = findViewById(R.id.inputLoginPassword);
        checkboxRememberMe = findViewById(R.id.checkboxRememberMe);
        switchLoginTheme = findViewById(R.id.switchLoginTheme);
        btnLogin = findViewById(R.id.btnLogin);
        txtGoRegister = findViewById(R.id.txtGoRegister);
        txtLoginTitle = findViewById(R.id.txtLoginTitle);
        txtLoginSubtitle = findViewById(R.id.txtLoginSubtitle);
        txtLoginThemeLabel = findViewById(R.id.txtLoginThemeLabel);
        loginCard = findViewById(R.id.loginCard);

        loadRememberedLoginData();
        setupThemeSwitch();
        applyLoginTheme();

        btnLogin.setOnClickListener(v -> loginUser());

        txtGoRegister.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, RegisterActivity.class);
            startActivity(intent);
        });
    }

    private boolean isUserAlreadyLoggedIn() {
        SharedPreferences prefs = getSharedPreferences(AppSession.PREF_NAME, Context.MODE_PRIVATE);
        return prefs.getBoolean(AppSession.KEY_IS_LOGGED_IN, false);
    }

    private void loadRememberedLoginData() {
        SharedPreferences prefs = getSharedPreferences(AppSession.PREF_NAME, Context.MODE_PRIVATE);

        boolean rememberMe = prefs.getBoolean(AppSession.KEY_REMEMBER_ME, false);

        checkboxRememberMe.setChecked(rememberMe);

        if (rememberMe) {
            String rememberedLogin = prefs.getString(AppSession.KEY_REMEMBER_LOGIN, "");
            String rememberedPassword = prefs.getString(AppSession.KEY_REMEMBER_PASSWORD, "");

            inputLoginUser.setText(rememberedLogin);
            inputLoginPassword.setText(rememberedPassword);
        } else {
            inputLoginUser.setText("");
            inputLoginPassword.setText("");
        }
    }

    private void loginUser() {
        String usernameOrNik = inputLoginUser.getText().toString().trim();
        String password = inputLoginPassword.getText().toString().trim();

        if (usernameOrNik.isEmpty()) {
            inputLoginUser.setError("Nama pengguna atau NIK wajib diisi");
            inputLoginUser.requestFocus();
            return;
        }

        if (password.isEmpty()) {
            inputLoginPassword.setError("Password wajib diisi");
            inputLoginPassword.requestFocus();
            return;
        }

        UserEntity user = database.userDao().loginUser(usernameOrNik, password);

        if (user == null) {
            Toast.makeText(
                    this,
                    "Login gagal. Akun belum terdaftar atau password salah.",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        saveLoginSession(user, password);

        Toast.makeText(this, "Login berhasil. Selamat datang, " + user.getUsername(), Toast.LENGTH_SHORT).show();

        openMainPage();
    }

    private void saveLoginSession(UserEntity user, String password) {
        SharedPreferences prefs = getSharedPreferences(AppSession.PREF_NAME, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();

        editor.putBoolean(AppSession.KEY_IS_LOGGED_IN, true);
        editor.putInt(AppSession.KEY_LOGGED_ACCOUNT_ID, user.getId());
        editor.putString(AppSession.KEY_USERNAME, user.getUsername());
        editor.putString(AppSession.KEY_LOGGED_NIK, user.getNik());

        if (checkboxRememberMe.isChecked()) {
            editor.putBoolean(AppSession.KEY_REMEMBER_ME, true);
            editor.putString(AppSession.KEY_REMEMBER_LOGIN, user.getUsername());
            editor.putString(AppSession.KEY_REMEMBER_PASSWORD, password);
        } else {
            editor.putBoolean(AppSession.KEY_REMEMBER_ME, false);
            editor.remove(AppSession.KEY_REMEMBER_LOGIN);
            editor.remove(AppSession.KEY_REMEMBER_PASSWORD);
        }

        editor.apply();
    }

    private void openMainPage() {
        Intent intent = new Intent(LoginActivity.this, MainActivity.class);
        startActivity(intent);
        finish();
    }

    private void setupThemeSwitch() {
        SharedPreferences prefs = getSharedPreferences(AppSession.PREF_NAME, Context.MODE_PRIVATE);
        boolean isDark = prefs.getBoolean(AppSession.KEY_DARK_MODE, false);

        switchLoginTheme.setOnCheckedChangeListener(null);
        switchLoginTheme.setChecked(isDark);

        switchLoginTheme.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit()
                    .putBoolean(AppSession.KEY_DARK_MODE, isChecked)
                    .apply();

            applyLoginTheme();
        });
    }

    private void applyLoginTheme() {
        SharedPreferences prefs = getSharedPreferences(AppSession.PREF_NAME, Context.MODE_PRIVATE);
        boolean isDark = prefs.getBoolean(AppSession.KEY_DARK_MODE, false);

        int bgColor = getColorValue(isDark ? R.color.theme_dark_bg : R.color.theme_light_bg);
        int surfaceColor = getColorValue(isDark ? R.color.theme_dark_surface : R.color.theme_light_surface);
        int textMainColor = getColorValue(isDark ? R.color.theme_dark_text_main : R.color.theme_light_text_main);
        int textSecondColor = getColorValue(isDark ? R.color.theme_dark_text_second : R.color.theme_light_text_second);
        int textMutedColor = getColorValue(isDark ? R.color.theme_dark_text_muted : R.color.theme_light_text_muted);
        int accentColor = getColorValue(isDark ? R.color.theme_dark_accent : R.color.theme_light_accent);
        int borderColor = getColorValue(isDark ? R.color.theme_dark_border : R.color.theme_light_border);

        findViewById(R.id.loginRoot).setBackgroundColor(bgColor);

        loginCard.setCardBackgroundColor(surfaceColor);
        loginCard.setStrokeColor(borderColor);

        txtLoginTitle.setTextColor(textMainColor);
        txtLoginSubtitle.setTextColor(textSecondColor);
        txtLoginThemeLabel.setTextColor(textSecondColor);
        txtGoRegister.setTextColor(accentColor);

        checkboxRememberMe.setTextColor(textSecondColor);
        checkboxRememberMe.setButtonTintList(ColorStateList.valueOf(accentColor));

        inputLoginUser.setTextColor(textMainColor);
        inputLoginUser.setHintTextColor(textMutedColor);
        inputLoginUser.setBackgroundTintList(ColorStateList.valueOf(accentColor));

        inputLoginPassword.setTextColor(textMainColor);
        inputLoginPassword.setHintTextColor(textMutedColor);
        inputLoginPassword.setBackgroundTintList(ColorStateList.valueOf(accentColor));

        btnLogin.setBackgroundTintList(ColorStateList.valueOf(accentColor));
        btnLogin.setTextColor(ContextCompat.getColor(this, R.color.white));

        switchLoginTheme.setThumbTintList(ColorStateList.valueOf(accentColor));
    }

    private int getColorValue(int colorRes) {
        return ContextCompat.getColor(this, colorRes);
    }
}
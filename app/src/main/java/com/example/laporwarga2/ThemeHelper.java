package com.example.laporwarga2;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

public final class ThemeHelper {

    private ThemeHelper() {
    }

    public static boolean isDarkMode(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(AppSession.PREF_NAME, Context.MODE_PRIVATE);
        return prefs.getBoolean(AppSession.KEY_DARK_MODE, false);
    }

    public static void applyThemeToActivity(Activity activity) {
        if (activity == null) {
            return;
        }

        View root = activity.getWindow().getDecorView().getRootView();

        if (root != null) {
            applyThemeToView(activity, root);
        }
    }

    public static void applyThemeToView(Context context, View rootView) {
        if (context == null || rootView == null) {
            return;
        }

        boolean isDark = isDarkMode(context);

        int bgColor = getColor(context, isDark ? R.color.theme_dark_bg : R.color.theme_light_bg);
        int surfaceColor = getColor(context, isDark ? R.color.theme_dark_surface : R.color.theme_light_surface);
        int textMainColor = getColor(context, isDark ? R.color.theme_dark_text_main : R.color.theme_light_text_main);
        int textSecondColor = getColor(context, isDark ? R.color.theme_dark_text_second : R.color.theme_light_text_second);
        int textMutedColor = getColor(context, isDark ? R.color.theme_dark_text_muted : R.color.theme_light_text_muted);
        int accentColor = getColor(context, isDark ? R.color.theme_dark_accent : R.color.theme_light_accent);
        int borderColor = getColor(context, isDark ? R.color.theme_dark_border : R.color.theme_light_border);

        applyRecursive(
                context,
                rootView,
                bgColor,
                surfaceColor,
                textMainColor,
                textSecondColor,
                textMutedColor,
                accentColor,
                borderColor
        );
    }

    private static void applyRecursive(
            Context context,
            View view,
            int bgColor,
            int surfaceColor,
            int textMainColor,
            int textSecondColor,
            int textMutedColor,
            int accentColor,
            int borderColor
    ) {
        if (view instanceof BottomNavigationView) {
            BottomNavigationView bottomNavigationView = (BottomNavigationView) view;
            bottomNavigationView.setBackgroundColor(surfaceColor);

            ColorStateList navColor = ColorStateList.valueOf(accentColor);
            bottomNavigationView.setItemIconTintList(navColor);
            bottomNavigationView.setItemTextColor(navColor);

        } else if (view instanceof MaterialCardView) {
            MaterialCardView cardView = (MaterialCardView) view;
            cardView.setCardBackgroundColor(surfaceColor);
            cardView.setStrokeColor(borderColor);

        } else if (view instanceof MaterialButton) {
            MaterialButton button = (MaterialButton) view;

            if (button.getId() == R.id.btnLogout) {
                button.setBackgroundTintList(ColorStateList.valueOf(getColor(context, R.color.danger)));
            } else {
                button.setBackgroundTintList(ColorStateList.valueOf(accentColor));
            }

            button.setTextColor(getColor(context, R.color.white));
            button.setIconTint(ColorStateList.valueOf(getColor(context, R.color.white)));

        } else if (view instanceof EditText) {
            EditText editText = (EditText) view;
            editText.setTextColor(textMainColor);
            editText.setHintTextColor(textMutedColor);
            editText.setBackgroundTintList(ColorStateList.valueOf(accentColor));

        } else if (view instanceof TextView) {
            TextView textView = (TextView) view;

            CharSequence text = textView.getText();

            if (text != null) {
                String value = text.toString().toLowerCase();

                if (value.contains("judul") || value.contains("laporwarga")) {
                    textView.setTextColor(textMainColor);
                } else {
                    textView.setTextColor(textView.getTextSize() >= 18 ? textMainColor : textSecondColor);
                }
            } else {
                textView.setTextColor(textSecondColor);
            }
        }

        if (view.getId() == R.id.mapRoot
                || view.getId() == R.id.historyRoot
                || view.getId() == R.id.profileRoot
                || view.getId() == R.id.mainRoot) {
            view.setBackgroundColor(bgColor);
        }

        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;

            for (int i = 0; i < group.getChildCount(); i++) {
                applyRecursive(
                        context,
                        group.getChildAt(i),
                        bgColor,
                        surfaceColor,
                        textMainColor,
                        textSecondColor,
                        textMutedColor,
                        accentColor,
                        borderColor
                );
            }
        }
    }

    private static int getColor(Context context, int colorRes) {
        return ContextCompat.getColor(context, colorRes);
    }
}
package com.example.laporwarga2;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class IntroActivity extends AppCompatActivity {

    private TextView txtIntroLapor;
    private TextView txtIntroWarga;
    private TextView txtIntroDescription;

    private final Handler handler = new Handler(Looper.getMainLooper());

    private static final long INTRO_DURATION = 3200;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_intro);

        txtIntroLapor = findViewById(R.id.txtIntroLapor);
        txtIntroWarga = findViewById(R.id.txtIntroWarga);
        txtIntroDescription = findViewById(R.id.txtIntroDescription);

        startIntroAnimation();

        handler.postDelayed(this::openNextPage, INTRO_DURATION);
    }

    private void startIntroAnimation() {
        txtIntroLapor.post(() -> {
            float screenWidth = getResources().getDisplayMetrics().widthPixels;

            txtIntroLapor.setTranslationX(-screenWidth);
            txtIntroWarga.setTranslationX(screenWidth);

            txtIntroLapor.setAlpha(0f);
            txtIntroWarga.setAlpha(0f);

            txtIntroDescription.setTranslationY(140f);
            txtIntroDescription.setAlpha(0f);

            ObjectAnimator laporMove = ObjectAnimator.ofFloat(
                    txtIntroLapor,
                    "translationX",
                    -screenWidth,
                    0f
            );

            ObjectAnimator laporFade = ObjectAnimator.ofFloat(
                    txtIntroLapor,
                    "alpha",
                    0f,
                    1f
            );

            ObjectAnimator wargaMove = ObjectAnimator.ofFloat(
                    txtIntroWarga,
                    "translationX",
                    screenWidth,
                    0f
            );

            ObjectAnimator wargaFade = ObjectAnimator.ofFloat(
                    txtIntroWarga,
                    "alpha",
                    0f,
                    1f
            );

            ObjectAnimator descMove = ObjectAnimator.ofFloat(
                    txtIntroDescription,
                    "translationY",
                    140f,
                    0f
            );

            ObjectAnimator descFade = ObjectAnimator.ofFloat(
                    txtIntroDescription,
                    "alpha",
                    0f,
                    1f
            );

            AnimatorSet titleAnimation = new AnimatorSet();
            titleAnimation.playTogether(
                    laporMove,
                    laporFade,
                    wargaMove,
                    wargaFade
            );
            titleAnimation.setDuration(1200);
            titleAnimation.setInterpolator(new AccelerateDecelerateInterpolator());

            AnimatorSet descriptionAnimation = new AnimatorSet();
            descriptionAnimation.playTogether(descMove, descFade);
            descriptionAnimation.setDuration(900);
            descriptionAnimation.setStartDelay(950);
            descriptionAnimation.setInterpolator(new AccelerateDecelerateInterpolator());

            AnimatorSet allAnimation = new AnimatorSet();
            allAnimation.playTogether(titleAnimation, descriptionAnimation);
            allAnimation.start();
        });
    }

    private void openNextPage() {
        if (isUserLoggedIn()) {
            Intent intent = new Intent(IntroActivity.this, MainActivity.class);
            startActivity(intent);
            finish();
        } else {
            Intent intent = new Intent(IntroActivity.this, LoginActivity.class);
            startActivity(intent);
            finish();
        }
    }

    private boolean isUserLoggedIn() {
        SharedPreferences prefs = getSharedPreferences(AppSession.PREF_NAME, Context.MODE_PRIVATE);
        return prefs.getBoolean(AppSession.KEY_IS_LOGGED_IN, false);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
    }
}
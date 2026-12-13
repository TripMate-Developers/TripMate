package com.example.tripmate;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import androidx.appcompat.app.AppCompatActivity;

public class SplashActivity extends AppCompatActivity {

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable route = this::routeNext;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        View logo = findViewById(R.id.splashLogo);
        View name = findViewById(R.id.splashName);
        View tagline = findViewById(R.id.splashTag);

        logo.setAlpha(0f);
        logo.setScaleX(0.8f);
        logo.setScaleY(0.8f);
        name.setAlpha(0f);
        name.setTranslationY(24f);
        tagline.setAlpha(0f);

        logo.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(600)
                .setInterpolator(new DecelerateInterpolator()).start();
        name.animate().alpha(1f).translationY(0f).setStartDelay(250).setDuration(500).start();
        tagline.animate().alpha(1f).setStartDelay(550).setDuration(500).start();

        handler.postDelayed(route, 1600);
    }

    private void routeNext() {
        Intent next;
        if (SessionManager.isLoggedIn(this)) {
            next = new Intent(this, MainActivity.class);
            next.putExtra("username", SessionManager.getUser(this));
        } else {
            next = new Intent(this, LoginActivity.class);
        }
        startActivity(next);
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(route);
    }
}
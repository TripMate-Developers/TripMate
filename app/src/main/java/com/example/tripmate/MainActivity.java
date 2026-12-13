package com.example.tripmate;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.Random;

public class MainActivity extends AppCompatActivity {

    // Scenic illustrations shown on the home card (Experiment 3: changes every 30 seconds)
    static final int[] SCENES = {
            R.drawable.scene_forest,
            R.drawable.scene_mountains,
            R.drawable.scene_beach,
            R.drawable.scene_desert
    };
    static final String[] PLACES = {"COORG", "MANALI", "GOA", "JAIPUR"};
    static final String[] TITLES = {
            "Escape to Coorg",
            "Mountain calm in Manali",
            "Beach days in Goa",
            "Golden hours in Jaipur"
    };
    static final long INTERVAL_MS = 30000;   // 30 seconds

    String username;
    ImageView heroImage;
    TextView tvPlace, tvTitle, btnAuto;
    final View[] dots = new View[4];
    int current = 0;
    boolean autoOn = true;
    final Random random = new Random();
    final Handler handler = new Handler(Looper.getMainLooper());

    final Runnable rotator = new Runnable() {
        @Override
        public void run() {
            changeScene();
            scheduleNext();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!SessionManager.guard(this)) return;            // protected screen
        setContentView(R.layout.activity_main);

        // Username arrives in a Bundle from Login; fall back to the active session
        username = getIntent().getStringExtra("username");
        if (username == null) username = SessionManager.getUser(this);

        ((TextView) findViewById(R.id.tvReady)).setText("Ready to explore, " + username + "?");

        heroImage = findViewById(R.id.heroImage);
        tvPlace = findViewById(R.id.tvHeroPlace);
        tvTitle = findViewById(R.id.tvHeroTitle);
        btnAuto = findViewById(R.id.btnAuto);
        dots[0] = findViewById(R.id.dot0);
        dots[1] = findViewById(R.id.dot1);
        dots[2] = findViewById(R.id.dot2);
        dots[3] = findViewById(R.id.dot3);

        // Tap the card to change the scenery now
        findViewById(R.id.heroCard).setOnClickListener(v -> {
            changeScene();
            scheduleNext();
        });

        // Chip: pause / resume the 30 second rotation
        btnAuto.setOnClickListener(v -> {
            autoOn = !autoOn;
            updateAutoLabel();
            scheduleNext();
        });

        findViewById(R.id.btnLogout).setOnClickListener(v -> confirmLogout());
        findViewById(R.id.btnTrips).setOnClickListener(v -> openTrips(null));
        findViewById(R.id.btnExpenses).setOnClickListener(v -> openTrips("expenses"));
        findViewById(R.id.btnReminders).setOnClickListener(v -> openTrips("reminders"));
        findViewById(R.id.btnProfile).setOnClickListener(v -> {
            Intent i = new Intent(MainActivity.this, ProfileActivity.class);
            i.putExtra("username", username);
            startActivity(i);
        });

        applyScene();
        updateAutoLabel();
    }

    // "target" tells the trips screen which feature to open after a trip is picked
    private void openTrips(String target) {
        Intent i = new Intent(MainActivity.this, TripsActivity.class);
        i.putExtra("username", username);
        if (target != null) i.putExtra("target", target);
        startActivity(i);
    }

    // ---------------- scenery ----------------
    private void applyScene() {
        heroImage.setImageResource(SCENES[current]);
        tvPlace.setText(PLACES[current]);
        tvTitle.setText(TITLES[current]);
        for (int i = 0; i < dots.length; i++) {
            dots[i].setAlpha(i == current ? 1f : 0.4f);
        }
    }

    private void changeScene() {
        int next;
        do {
            next = random.nextInt(SCENES.length);
        } while (next == current);
        current = next;

        heroImage.animate().cancel();
        heroImage.animate().alpha(0f).setDuration(250).withEndAction(() -> {
            applyScene();
            heroImage.animate().alpha(1f).setDuration(250).start();
        }).start();
    }

    private void scheduleNext() {
        handler.removeCallbacks(rotator);
        if (autoOn) handler.postDelayed(rotator, INTERVAL_MS);
    }

    private void updateAutoLabel() {
        btnAuto.setText(autoOn
                ? "Scenery changes every 30 s  ·  tap to pause"
                : "Scenery paused  ·  tap to resume");
    }

    // ---------------- logout ----------------
    private void confirmLogout() {
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle("Log out")
                .setMessage("Are you sure you want to log out?")
                .setNegativeButton("Cancel", (d, which) -> d.dismiss())
                .setPositiveButton("Logout", (d, which) -> performLogout())
                .show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setTextColor(ContextCompat.getColor(this, R.color.tm_error));
    }

    private void performLogout() {
        handler.removeCallbacks(rotator);
        SessionManager.logout(this);                         // clear the session
        Toast.makeText(this, "You have been logged out", Toast.LENGTH_SHORT).show();
        startActivity(SessionManager.loginIntent(this));     // new task: back stack cleared
        finish();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (heroImage != null) scheduleNext();
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(rotator);
    }
}
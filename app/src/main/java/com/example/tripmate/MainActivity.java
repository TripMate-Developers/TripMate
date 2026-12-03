package com.example.tripmate;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Random;

public class MainActivity extends AppCompatActivity {

    // Destination themes. To use real photos later, add images to res/drawable
    // and replace the entries below.
    static final int[] BACKGROUNDS = {
            R.drawable.bg_theme_coorg,
            R.drawable.bg_theme_beach,
            R.drawable.bg_theme_desert,
            R.drawable.bg_theme_mountain
    };
    static final String[] EMOJIS = {"🌿", "🏖️", "🏰", "🏔️"};
    static final String[] TITLES = {
            "Escape to Coorg",
            "Beach days in Goa",
            "Royal Jaipur awaits",
            "Mountain calm in Manali"
    };
    static final long INTERVAL_MS = 30000;   // 30 seconds (Experiment 3)

    String username;
    View heroCard;
    TextView tvEmoji, tvTitle, btnAuto;
    int current = 0;
    boolean autoOn = true;    // set to false to start with rotation off
    final Random random = new Random();
    final Handler handler = new Handler(Looper.getMainLooper());

    final Runnable rotator = new Runnable() {
        @Override
        public void run() {
            changeBackground();
            scheduleNext();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Read the Bundle sent from LoginActivity
        username = getIntent().getStringExtra("username");
        if (username == null) username = "Traveler";

        TextView tvReady = findViewById(R.id.tvReady);
        tvReady.setText("Ready to explore, " + username + "?");

        heroCard = findViewById(R.id.heroCard);
        tvEmoji = findViewById(R.id.tvHeroEmoji);
        tvTitle = findViewById(R.id.tvHeroTitle);
        btnAuto = findViewById(R.id.btnAuto);

        // Tap the card to change the background now
        heroCard.setOnClickListener(v -> {
            changeBackground();
            scheduleNext();
        });

        // Button to start or stop the 30 second rotation
        btnAuto.setOnClickListener(v -> {
            autoOn = !autoOn;
            updateAutoLabel();
            if (autoOn) changeBackground();
            scheduleNext();
        });

        findViewById(R.id.btnTrips).setOnClickListener(v -> openTrips(null));
        findViewById(R.id.btnExpenses).setOnClickListener(v -> openTrips("expenses"));
        findViewById(R.id.btnReminders).setOnClickListener(v -> openTrips("reminders"));
        findViewById(R.id.btnProfile).setOnClickListener(v -> {
            Intent i = new Intent(MainActivity.this, ProfileActivity.class);
            i.putExtra("username", username);
            startActivity(i);
        });

        applyTheme();
        updateAutoLabel();
    }

    // "target" tells the trips screen which feature to open after a trip is picked
    private void openTrips(String target) {
        Intent i = new Intent(MainActivity.this, TripsActivity.class);
        i.putExtra("username", username);
        if (target != null) i.putExtra("target", target);
        startActivity(i);
    }

    private void applyTheme() {
        heroCard.setBackgroundResource(BACKGROUNDS[current]);
        tvEmoji.setText(EMOJIS[current]);
        tvTitle.setText(TITLES[current]);
    }

    private void changeBackground() {
        int next;
        do {
            next = random.nextInt(BACKGROUNDS.length);
        } while (next == current);
        current = next;

        heroCard.animate().alpha(0f).setDuration(250).withEndAction(() -> {
            applyTheme();
            heroCard.animate().alpha(1f).setDuration(250).start();
        }).start();
    }

    private void scheduleNext() {
        handler.removeCallbacks(rotator);
        if (autoOn) handler.postDelayed(rotator, INTERVAL_MS);
    }

    private void updateAutoLabel() {
        btnAuto.setText(autoOn
                ? "Auto-change every 30 s: ON (tap to stop)"
                : "Auto-change: OFF (tap to start)");
    }

    @Override
    protected void onResume() {
        super.onResume();
        scheduleNext();
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(rotator);
    }
}
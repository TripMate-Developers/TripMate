package com.example.tripmate;

import android.content.SharedPreferences;
import android.database.Cursor;
import android.os.Bundle;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

public class ProfileActivity extends AppCompatActivity {
    static final String[] KEYS = {"phone", "address", "email", "fax", "website"};
    static final String[] LABELS = {"Phone", "Address", "Email", "Fax", "Website"};
    static final String[] ICONS = {"📱  ", "📍  ", "📧  ", "📠  ", "🌐  "};

    String username;
    DBHelper db;
    SharedPreferences prefs;
    TextView[] views = new TextView[5];

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        db = new DBHelper(this);
        prefs = getSharedPreferences("tripmate_profile", MODE_PRIVATE);

        // Username arrives in a Bundle from the home screen
        username = getIntent().getStringExtra("username");
        if (username == null) username = "Traveler";

        views[0] = findViewById(R.id.tvPhone);
        views[1] = findViewById(R.id.tvAddress);
        views[2] = findViewById(R.id.tvEmail);
        views[3] = findViewById(R.id.tvFax);
        views[4] = findViewById(R.id.tvWebsite);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnEditProfile).setOnClickListener(v -> showEditDialog());

        TextView tvInitial = findViewById(R.id.tvInitial);
        TextView tvName = findViewById(R.id.tvName);
        tvInitial.setText(username.substring(0, 1).toUpperCase());
        tvName.setText(username.toUpperCase());

        load();
    }

    private String key(int i) {
        return username + "_" + KEYS[i];
    }

    private void load() {
        for (int i = 0; i < KEYS.length; i++) {
            String value = prefs.getString(key(i), "");
            views[i].setText(ICONS[i] + (value.isEmpty() ? "Not set" : value));
        }

        Cursor c = db.getTrips(username);
        int trips = c.getCount();
        c.close();
        TextView tvTrips = findViewById(R.id.tvTrips);
        tvTrips.setText("Trips planned: " + trips);
    }

    private void showEditDialog() {
        float d = getResources().getDisplayMetrics().density;
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding((int) (20 * d), (int) (8 * d), (int) (20 * d), 0);

        final EditText[] fields = new EditText[KEYS.length];
        for (int i = 0; i < KEYS.length; i++) {
            EditText et = new EditText(this);
            et.setHint(LABELS[i]);
            et.setText(prefs.getString(key(i), ""));
            et.setSingleLine(true);
            if (i == 0 || i == 3) et.setInputType(InputType.TYPE_CLASS_PHONE);
            if (i == 2) et.setInputType(InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
            fields[i] = et;
            box.addView(et);
        }

        new AlertDialog.Builder(this)
                .setTitle("Edit profile")
                .setView(box)
                .setPositiveButton("Save", (dialog, which) -> {
                    SharedPreferences.Editor ed = prefs.edit();
                    for (int i = 0; i < KEYS.length; i++) {
                        ed.putString(key(i), fields[i].getText().toString().trim());
                    }
                    ed.apply();
                    load();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }
}
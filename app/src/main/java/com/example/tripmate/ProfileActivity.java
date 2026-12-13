package com.example.tripmate;

import android.content.SharedPreferences;
import android.database.Cursor;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

public class ProfileActivity extends AppCompatActivity {

    static final String[] KEYS = {"phone", "address", "email", "fax", "website"};

    String username;
    DBHelper db;
    SharedPreferences prefs;
    final TextView[] values = new TextView[5];

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!SessionManager.guard(this)) return;            // protected screen
        setContentView(R.layout.activity_profile);

        db = new DBHelper(this);
        prefs = getSharedPreferences("tripmate_profile", MODE_PRIVATE);

        // Username arrives in a Bundle; fall back to the active session
        username = getIntent().getStringExtra("username");
        if (username == null) username = SessionManager.getUser(this);

        values[0] = findViewById(R.id.tvPhone);
        values[1] = findViewById(R.id.tvAddress);
        values[2] = findViewById(R.id.tvEmail);
        values[3] = findViewById(R.id.tvFax);
        values[4] = findViewById(R.id.tvWebsite);

        ((TextView) findViewById(R.id.tvInitial)).setText(username.substring(0, 1).toUpperCase());
        ((TextView) findViewById(R.id.tvName)).setText(username.toUpperCase());

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnEditProfile).setOnClickListener(v -> showEditDialog());
        findViewById(R.id.btnLogout).setOnClickListener(v -> confirmLogout());

        load();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (values[0] != null) load();
    }

    private String key(int i) {
        return username + "_" + KEYS[i];
    }

    private void load() {
        for (int i = 0; i < KEYS.length; i++) {
            String value = prefs.getString(key(i), "");
            values[i].setText(value.isEmpty() ? "Not set" : value);
            values[i].setTextColor(ContextCompat.getColor(this,
                    value.isEmpty() ? R.color.tm_text_hint : R.color.tm_text));
        }
        Cursor c = db.getTrips(username);
        int trips = c.getCount();
        c.close();
        ((TextView) findViewById(R.id.tvTrips)).setText("Trips planned: " + trips);
    }

    // ---------------- Edit profile ----------------
    private void showEditDialog() {
        View form = LayoutInflater.from(this).inflate(R.layout.dialog_edit_profile, null);
        final TextInputEditText[] fields = {
                form.findViewById(R.id.etPhone),
                form.findViewById(R.id.etAddress),
                form.findViewById(R.id.etEmail),
                form.findViewById(R.id.etFax),
                form.findViewById(R.id.etWebsite)
        };
        for (int i = 0; i < fields.length; i++) {
            fields[i].setText(prefs.getString(key(i), ""));
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle("Edit profile")
                .setView(form)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (dialog, which) -> {
                    SharedPreferences.Editor editor = prefs.edit();
                    for (int i = 0; i < fields.length; i++) {
                        String text = fields[i].getText() == null ? "" : fields[i].getText().toString().trim();
                        editor.putString(key(i), text);
                    }
                    editor.apply();
                    load();
                })
                .show();
    }

    // ---------------- Logout ----------------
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
        SessionManager.logout(this);                         // clear the session
        Toast.makeText(this, "You have been logged out", Toast.LENGTH_SHORT).show();
        startActivity(SessionManager.loginIntent(this));     // new task: back stack cleared
        finish();
    }
}
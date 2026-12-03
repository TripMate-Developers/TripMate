package com.example.tripmate;

import android.database.Cursor;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;

public class CarbonActivity extends AppCompatActivity {

    // Approximate emission factors (kg CO2e). Replace with figures from a published
    // source (for example the UK DEFRA GHG conversion factors) and cite it in the report.
    static final String[] MODES = {"Walk / Cycle", "Train", "Bus", "Two-wheeler", "Car / Taxi", "Flight"};
    static final double[] FACTOR = {0.0, 0.04, 0.10, 0.05, 0.17, 0.25};
    // Car / Taxi: factor is per vehicle-km (shared). Others: per passenger-km.
    static final boolean[] PER_VEHICLE = {false, false, false, false, true, false};

    static final double KG_PER_TREE_PER_YEAR = 21.0;   // approx. CO2 absorbed by one tree in a year

    long tripId;
    DBHelper db;
    Spinner spMode;
    EditText etKm;
    LinearLayout llList;
    TextView tvTotal, tvPerPerson, tvTrees, tvRating;
    int people = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_carbon);

        db = new DBHelper(this);
        tripId = getIntent().getLongExtra("trip_id", -1L);

        spMode = findViewById(R.id.spMode);
        etKm = findViewById(R.id.etKm);
        llList = findViewById(R.id.llList);
        tvTotal = findViewById(R.id.tvTotal);
        tvPerPerson = findViewById(R.id.tvPerPerson);
        tvTrees = findViewById(R.id.tvTrees);
        tvRating = findViewById(R.id.tvRating);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        Cursor c = db.getTrip(tripId);
        if (c.moveToFirst()) {
            TextView tvTripName = findViewById(R.id.tvTripName);
            tvTripName.setText(c.getString(c.getColumnIndexOrThrow("name")));
            people = Math.max(1, c.getInt(c.getColumnIndexOrThrow("people")));
        }
        c.close();

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, MODES);
        spMode.setAdapter(adapter);

        findViewById(R.id.btnAddLeg).setOnClickListener(v -> addLeg());

        render();
    }

    private double calcKg(int mode, double km) {
        if (PER_VEHICLE[mode]) return FACTOR[mode] * km;
        return FACTOR[mode] * km * people;
    }

    private void addLeg() {
        String kmStr = etKm.getText().toString().trim();
        if (kmStr.isEmpty()) {
            toast("Enter the distance in km");
            return;
        }
        double km;
        try {
            km = Double.parseDouble(kmStr);
        } catch (NumberFormatException e) {
            toast("Invalid distance");
            return;
        }
        if (km <= 0) {
            toast("Distance must be more than 0");
            return;
        }
        int mode = spMode.getSelectedItemPosition();
        db.addCarbon(tripId, MODES[mode], km, calcKg(mode, km));
        etKm.setText("");
        render();
    }

    private void render() {
        llList.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);

        double total = 0;
        int count = 0;
        Cursor c = db.getCarbon(tripId);
        while (c.moveToNext()) {
            final long id = c.getLong(c.getColumnIndexOrThrow("id"));
            String mode = c.getString(c.getColumnIndexOrThrow("mode"));
            double km = c.getDouble(c.getColumnIndexOrThrow("km"));
            double kg = c.getDouble(c.getColumnIndexOrThrow("kg"));
            total += kg;
            count++;

            View row = inflater.inflate(R.layout.item_expense, llList, false);
            TextView tvTitle = row.findViewById(R.id.tvExpTitle);
            TextView tvAmount = row.findViewById(R.id.tvExpAmount);
            tvTitle.setText(mode + " · " + trimNumber(km) + " km");
            tvAmount.setText(String.format(Locale.US, "%.1f kg", kg));
            row.findViewById(R.id.btnDeleteExpense).setOnClickListener(v -> {
                db.deleteCarbon(id);
                render();
            });
            llList.addView(row);
        }
        c.close();

        if (count == 0) {
            TextView empty = new TextView(this);
            empty.setText("No travel legs yet. Add how you travelled above.");
            empty.setTextColor(0xFF626B65);
            empty.setTextSize(14);
            llList.addView(empty);
        }

        double perPerson = total / people;
        tvTotal.setText(String.format(Locale.US, "%.1f kg", total));
        tvPerPerson.setText(String.format(Locale.US, "%.1f kg", perPerson));
        tvTrees.setText(String.format(Locale.US, "%.1f trees / year",
                total / KG_PER_TREE_PER_YEAR));

        // Simple indicative rating based on kg CO2 per person
        if (count == 0) {
            tvRating.setText("");
        } else if (perPerson < 25) {
            tvRating.setText("🌱 Low impact trip");
        } else if (perPerson < 75) {
            tvRating.setText("🌿 Moderate impact. Consider trains or buses.");
        } else {
            tvRating.setText("🔥 High impact. Try shared or rail travel.");
        }
    }

    private String trimNumber(double v) {
        if (v == Math.floor(v)) return String.valueOf((long) v);
        return String.format(Locale.US, "%.1f", v);
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
package com.example.tripmate;

import android.Manifest;
import android.app.AlarmManager;
import android.app.DatePickerDialog;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class RemindersActivity extends AppCompatActivity {
    long tripId;
    DBHelper db;
    EditText etTitle, etDate, etTime;
    LinearLayout llList;

    final Calendar picked = Calendar.getInstance();
    boolean dateSet = false, timeSet = false;

    // Asks for the notification permission on Android 13 and above
    ActivityResultLauncher<String> notifPermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (!granted) {
                    toast("Allow notifications, otherwise reminders will not show");
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reminders);

        db = new DBHelper(this);
        tripId = getIntent().getLongExtra("trip_id", -1L);

        etTitle = findViewById(R.id.etTitle);
        etDate = findViewById(R.id.etDate);
        etTime = findViewById(R.id.etTime);
        llList = findViewById(R.id.llList);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        Cursor c = db.getTrip(tripId);
        if (c.moveToFirst()) {
            TextView tvTripName = findViewById(R.id.tvTripName);
            tvTripName.setText(c.getString(c.getColumnIndexOrThrow("name")));
        }
        c.close();

        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
        }

        etDate.setOnClickListener(v -> pickDate());
        etTime.setOnClickListener(v -> pickTime());
        findViewById(R.id.btnSetReminder).setOnClickListener(v -> saveReminder());

        render();
    }

    private void pickDate() {
        Calendar now = Calendar.getInstance();
        DatePickerDialog dialog = new DatePickerDialog(this, (view, y, m, d) -> {
            picked.set(Calendar.YEAR, y);
            picked.set(Calendar.MONTH, m);
            picked.set(Calendar.DAY_OF_MONTH, d);
            etDate.setText(String.format(Locale.US, "%02d/%02d/%04d", d, m + 1, y));
            dateSet = true;
        }, now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH));
        dialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        dialog.show();
    }

    private void pickTime() {
        Calendar now = Calendar.getInstance();
        new TimePickerDialog(this, (view, h, min) -> {
            picked.set(Calendar.HOUR_OF_DAY, h);
            picked.set(Calendar.MINUTE, min);
            etTime.setText(new SimpleDateFormat("hh:mm a", Locale.US).format(picked.getTime()));
            timeSet = true;
        }, now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), false).show();
    }

    private void saveReminder() {
        String title = etTitle.getText().toString().trim();
        if (title.isEmpty() || !dateSet || !timeSet) {
            toast("Enter a title, date and time");
            return;
        }

        Calendar cal = (Calendar) picked.clone();
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        if (cal.getTimeInMillis() <= System.currentTimeMillis()) {
            toast("Pick a time in the future");
            return;
        }

        String date = etDate.getText().toString();
        String time = etTime.getText().toString();
        long id = db.addReminder(tripId, title, date, time);
        scheduleAlarm(id, title, cal.getTimeInMillis());

        toast("Reminder set for " + date + " " + time);
        etTitle.setText("");
        etDate.setText("");
        etTime.setText("");
        dateSet = false;
        timeSet = false;
        render();
    }

    private PendingIntent pending(long id, String title) {
        Intent i = new Intent(this, AlarmReceiver.class);
        i.putExtra("id", id);
        i.putExtra("title", title);
        return PendingIntent.getBroadcast(this, (int) id, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private void scheduleAlarm(long id, String title, long whenMillis) {
        AlarmManager am = (AlarmManager) getSystemService(ALARM_SERVICE);
        PendingIntent pi = pending(id, title);
        if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenMillis, pi);   // may be a little late
        } else {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenMillis, pi);
        }
    }

    private void cancelAlarm(long id) {
        AlarmManager am = (AlarmManager) getSystemService(ALARM_SERVICE);
        am.cancel(pending(id, ""));
    }

    private void render() {
        llList.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);

        int count = 0;
        Cursor c = db.getReminders(tripId);
        while (c.moveToNext()) {
            final long id = c.getLong(c.getColumnIndexOrThrow("id"));
            String title = c.getString(c.getColumnIndexOrThrow("title"));
            String date = c.getString(c.getColumnIndexOrThrow("date"));
            String time = c.getString(c.getColumnIndexOrThrow("time"));
            count++;

            View row = inflater.inflate(R.layout.item_expense, llList, false);
            TextView tvTitle = row.findViewById(R.id.tvExpTitle);
            tvTitle.setText(title + "\n" + date + "  ·  " + time);
            row.findViewById(R.id.tvExpAmount).setVisibility(View.GONE);
            row.findViewById(R.id.btnDeleteExpense).setOnClickListener(v -> {
                cancelAlarm(id);
                db.deleteReminder(id);
                render();
            });
            llList.addView(row);
        }
        c.close();

        if (count == 0) {
            TextView empty = new TextView(this);
            empty.setText("No reminders yet. Set one above.");
            empty.setTextColor(0xFF626B65);
            empty.setTextSize(14);
            llList.addView(empty);
        }
    }

    private void toast(String m) {
        Toast.makeText(this, m, Toast.LENGTH_SHORT).show();
    }
}
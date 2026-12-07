package com.example.myapplication;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

import com.example.myapplication.utils.PreferenceManager;

import java.util.Calendar;
import java.util.Locale;

public class SettingsActivity extends AppCompatActivity {

    private Spinner spDefaultCurrency;
    private SwitchCompat swEnableNotifications;
    private Button btnPickReminderTime;

    private PreferenceManager prefManager;
    private int selectedHour;
    private int selectedMinute;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Paramètres");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        prefManager = new PreferenceManager(this);
        spDefaultCurrency = findViewById(R.id.spDefaultCurrency);
        swEnableNotifications = findViewById(R.id.swEnableNotifications);
        btnPickReminderTime = findViewById(R.id.btnPickReminderTime);
        Button btnSaveSettings = findViewById(R.id.btnSaveSettings);

        String[] currencies = {"MAD", "EUR", "USD"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, currencies);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spDefaultCurrency.setAdapter(adapter);

        String currentCurrency = prefManager.getDefaultCurrency();
        for (int i = 0; i < currencies.length; i++) {
            if (currencies[i].equals(currentCurrency)) {
                spDefaultCurrency.setSelection(i);
                break;
            }
        }

        swEnableNotifications.setChecked(prefManager.areNotificationsEnabled());
        selectedHour = prefManager.getReminderHour();
        selectedMinute = prefManager.getReminderMinute();
        updateTimeButtonText();

        btnPickReminderTime.setOnClickListener(v -> {
            new TimePickerDialog(this, (view, hourOfDay, minute) -> {
                selectedHour = hourOfDay;
                selectedMinute = minute;
                updateTimeButtonText();
            }, selectedHour, selectedMinute, true).show();
        });

        btnSaveSettings.setOnClickListener(v -> saveSettings());
    }

    private void updateTimeButtonText() {
        btnPickReminderTime.setText(String.format(Locale.getDefault(),
                "Heure du rappel : %02d:%02d", selectedHour, selectedMinute));
    }

    private void saveSettings() {
        String chosenCurrency = spDefaultCurrency.getSelectedItem().toString();
        boolean notifEnabled = swEnableNotifications.isChecked();

        prefManager.setDefaultCurrency(chosenCurrency);
        prefManager.setNotificationsEnabled(notifEnabled);
        prefManager.setReminderTime(selectedHour, selectedMinute);

        scheduleOrCancelDailyReminder(notifEnabled, selectedHour, selectedMinute);

        Toast.makeText(this, "Paramètres enregistrés", Toast.LENGTH_SHORT).show();
        finish();
    }

    private void scheduleOrCancelDailyReminder(boolean enabled, int hour, int minute) {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        Intent intent = new Intent(this, DailyReminderReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                this, 9001, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        if (!enabled) {
            alarmManager.cancel(pendingIntent);
            return;
        }

        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, hour);
        calendar.set(Calendar.MINUTE, minute);
        calendar.set(Calendar.SECOND, 0);

        if (calendar.getTimeInMillis() <= System.currentTimeMillis()) {
            calendar.add(Calendar.DAY_OF_YEAR, 1);
        }

        alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                calendar.getTimeInMillis(),
                pendingIntent
        );
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
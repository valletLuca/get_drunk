/*
© 2025 Barathoniens. Tous droits réservés.
Ce fichier fait partie d'un projet académique et ne peut être utilisé, modifié ou diffusé sans autorisation.
*/
package fr.barathon.getdrunk;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;


import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.snackbar.Snackbar;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;
import android.Manifest;
import fr.barathon.getdrunk.databinding.ActivityMainBinding;
import fr.barathon.getdrunk.notifications.NotificationReceiver;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private final String CHANNEL_ID = "my_channel_id";
    private static final int NOTIFICATION_PERMISSION_REQUEST_CODE = 1001;
    private static final String PREFS_NAME = "app_prefs";
    private static final String KEY_ALREADY_ASKED_NOTIFICATION = "already_asked_notification";
    private static final String PREF_NOTIFICATION_SCHEDULED = "notification_scheduled";
    private boolean firstLaunch = true;

    private boolean alreadyAsked;
    private Handler notificationHandler = new Handler();


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getSharedPreferences("app_preferences", MODE_PRIVATE)
                .edit()
                .clear()
                .apply();

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        createNotificationChannel();

        // No need to hide the ActionBar since we're using NoActionBar theme
        // If we still have an ActionBar for some reason, hide it
        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        BottomNavigationView navView = findViewById(R.id.nav_view);
        NavController navController = Navigation.findNavController(this, R.id.nav_host_fragment_activity_main);
        navView.setOnItemSelectedListener(item -> {
            triggerHapticFeedback(binding.getRoot());
            NavigationUI.onNavDestinationSelected(item, navController);
            return true;
        });
    }


    @Override
    protected void onResume() {
        super.onResume();
        checkAndRequestNotificationPermission();
        checkNotificationEnabled();
        if (notificationsEnabledByUser()) {
            NotificationSchedule();
            startPeriodicNotifications();
        }
        else {
            stopPeriodicNotifications();
        }
    }

    public void refreshAfterParams() {
        checkAndRequestNotificationPermission();
        checkNotificationEnabled();
        if (notificationsEnabledByUser()) {
            NotificationSchedule();
            startPeriodicNotifications();
        }
        else {
            stopPeriodicNotifications();
        }
    }


    private void checkAndRequestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
            alreadyAsked = prefs.getBoolean(KEY_ALREADY_ASKED_NOTIFICATION, false);
            boolean permissionGranted = ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED;
            if (!permissionGranted && !alreadyAsked) {
                ActivityCompat.requestPermissions(
                        this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS},
                        NOTIFICATION_PERMISSION_REQUEST_CODE
                );
                prefs.edit().putBoolean(KEY_ALREADY_ASKED_NOTIFICATION, true).apply();
            }
        }
    }


    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            @NonNull String[] permissions,
            @NonNull int[] grantResults
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == NOTIFICATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Notifications activées ✅", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Notifications désactivées ❌", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Canal de notification",
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Notifications après 30 minutes");
            NotificationManager manager = getSystemService(NotificationManager.class);
            manager.createNotificationChannel(channel);
        }
    }

    private void NotificationSchedule() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        boolean alreadyScheduled = prefs.getBoolean(PREF_NOTIFICATION_SCHEDULED, false);

        if (!alreadyScheduled) {
            new Handler().postDelayed(() -> {
                Intent intent = new Intent(this, NotificationReceiver.class);
                intent.setAction("com.example.timerapp.NOTIFY");
                sendBroadcast(intent);

                // (Re)set flag after scheduling
                prefs.edit().putBoolean(PREF_NOTIFICATION_SCHEDULED, true).apply();

            }, 30* 60 * 1000);
        }
    }

    private boolean notificationsEnabledByUser() {
        SharedPreferences prefs = getSharedPreferences("user_settings", MODE_PRIVATE);
        return prefs.getBoolean("notif_enabled", true); // true par défaut
    }


    private void checkNotificationEnabled() {
        if (!NotificationManagerCompat.from(this).areNotificationsEnabled()) {
            View bottomSheetView = getLayoutInflater().inflate(R.layout.enable_notifications, null);
            BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(this);
            bottomSheetDialog.setContentView(bottomSheetView);

            // Configurer le bouton dans votre layout
            Button activerButton = bottomSheetView.findViewById(R.id.btnAcceptWarning);
            activerButton.setOnClickListener(view -> {
                triggerHapticFeedback(view);
                Intent intent = new Intent();
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    intent.setAction(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
                    intent.putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
                } else {
                    intent.setAction(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                    intent.setData(Uri.parse("package:" + getPackageName()));
                }
                startActivity(intent);
                bottomSheetDialog.dismiss();
            });

            bottomSheetDialog.show();
        }
    }

    private Runnable notificationRunnable = new Runnable() {
        @Override
        public void run() {
            Intent intent = new Intent(MainActivity.this, NotificationReceiver.class);
            intent.setAction("com.example.timerapp.NOTIFY");
            if (notificationsEnabledByUser()) {
                sendBroadcast(intent);
                notificationHandler.postDelayed(this, 30 * 60 * 1000);
            }
        }
    };


    public void triggerHapticFeedback(View view) {
        SharedPreferences prefs = getSharedPreferences("user_settings", MODE_PRIVATE);
        boolean haptiqueEnabled = prefs.getBoolean("haptique_enabled", true);
        if (haptiqueEnabled) {
            Log.d("Haptic", "Retour haptique activé.");
            view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
        } else {
            Log.d("Haptic", "Retour haptique désactivé.");
        }
    }



    private void startPeriodicNotifications() {
        notificationHandler.post(notificationRunnable);
    }

    private void stopPeriodicNotifications() {
        notificationHandler.removeCallbacks(notificationRunnable);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopPeriodicNotifications();
    }


}
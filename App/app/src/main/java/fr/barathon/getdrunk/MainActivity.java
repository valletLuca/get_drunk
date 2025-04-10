package fr.barathon.getdrunk;


import android.app.NotificationChannel;
import android.app.NotificationManager;

import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.bottomsheet.BottomSheetDialog;


import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;
import androidx.navigation.ui.NavigationUI;
import android.Manifest;
import fr.barathon.getdrunk.databinding.ActivityMainBinding;
import fr.barathon.getdrunk.notifications.NotificationReceiver;

import java.util.Timer;
import java.util.TimerTask;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private final String CHANNEL_ID = "my_channel_id";
    private static final int NOTIFICATION_PERMISSION_REQUEST_CODE = 1001;
    private static final String PREFS_NAME = "app_prefs";
    private static final String KEY_ALREADY_ASKED_NOTIFICATION = "already_asked_notification";
    private static final String PREF_NOTIFICATION_SCHEDULED = "notification_scheduled";
    private static final String PREF_TIMER_RUNNING = "timer_running";  // Ajout de la clé pour vérifier l'état du timer
    private Timer notificationTimer; // Déclaration du Timer
    private boolean alreadyAsked;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        createNotificationChannel(); // Ajout de la méthode pour créer le canal de notifications

        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        BottomNavigationView navView = findViewById(R.id.nav_view);
        NavController navController = Navigation.findNavController(this, R.id.nav_host_fragment_activity_main);
        NavigationUI.setupWithNavController(binding.navView, navController);

        // Vérifier si un timer est déjà en cours en utilisant SharedPreferences
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        boolean timerRunning = prefs.getBoolean(PREF_TIMER_RUNNING, false);

        // Si un timer est déjà en cours, ne pas en redémarrer un nouveau
        if (!timerRunning) {
            startPeriodicNotifications();
            prefs.edit().putBoolean(PREF_TIMER_RUNNING, true).apply(); // Marque que le timer est en cours
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        checkAndRequestNotificationPermission();
        checkNotificationEnabled();
        if (notificationsEnabledByUser()) {
            NotificationSchedule();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Enregistrer l'état du timer si nécessaire, pour pouvoir vérifier à la relance
        if (notificationTimer != null) {
            notificationTimer.cancel(); // Annuler le timer si l'activité est mise en pause
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
            prefs.edit().putBoolean(PREF_TIMER_RUNNING, false).apply();  // Marquer le timer comme arrêté
        }
    }

    private void startPeriodicNotifications() {
        // Démarre un nouveau timer pour envoyer des notifications périodiques
        notificationTimer = new Timer("Notification Timer");
        TimerTask task = new TimerTask() {
            public void run() {
                // Logique pour envoyer des notifications après 30 minutes
                if (notificationsEnabledByUser()) {
                    sendNotification();
                }
            }
        };

        // Planifier la tâche de notification toutes les 30 minutes (1800000 ms)
        notificationTimer.scheduleAtFixedRate(task, 1800000L, 1800000L); // 5 secondes initialement, puis 30 minutes
    }

    private void sendNotification() {
        Intent intent = new Intent(MainActivity.this, NotificationReceiver.class);
        intent.setAction("com.example.timerapp.NOTIFY");
        sendBroadcast(intent);
    }

    private boolean notificationsEnabledByUser() {
        SharedPreferences prefs = getSharedPreferences("user_settings", MODE_PRIVATE);
        return prefs.getBoolean("notif_enabled", true); // true par défaut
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

    private void checkNotificationEnabled() {
        if (!NotificationManagerCompat.from(this).areNotificationsEnabled()) {
            View bottomSheetView = getLayoutInflater().inflate(R.layout.enable_notifications, null);
            BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(this);
            bottomSheetDialog.setContentView(bottomSheetView);

            Button activerButton = bottomSheetView.findViewById(R.id.btnAcceptWarning);
            activerButton.setOnClickListener(view -> {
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

    public void refreshAfterParams() {
        checkAndRequestNotificationPermission();
        checkNotificationEnabled();
        if (notificationsEnabledByUser()) {
            NotificationSchedule();
            startPeriodicNotifications();
        } else {
            stopPeriodicNotifications();
        }
    }


    private void stopPeriodicNotifications() {
        if (notificationTimer != null) {
            notificationTimer.cancel();  // Annule le Timer en cours
            notificationTimer = null;  // Réinitialise l'objet Timer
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

                prefs.edit().putBoolean(PREF_NOTIFICATION_SCHEDULED, true).apply();
            }, 30 * 60 * 1000);  // 30 minutes
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (notificationTimer != null) {
            notificationTimer.cancel();
        }
    }

    // Création du canal de notification pour les appareils sous Android Oreo et supérieur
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
}

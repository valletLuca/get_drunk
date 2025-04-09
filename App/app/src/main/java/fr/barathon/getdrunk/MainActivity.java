package fr.barathon.getdrunk;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;


import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.snackbar.Snackbar;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationManagerCompat;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;

import fr.barathon.getdrunk.databinding.ActivityMainBinding;
import fr.barathon.getdrunk.notifications.NotificationReceiver;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private final String CHANNEL_ID = "my_channel_id";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        createNotificationChannel();
        checkNotificationPermissionAndSchedule();

        getSharedPreferences("app_preferences", MODE_PRIVATE)
                .edit()
                .clear()
                .apply();

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        BottomNavigationView navView = findViewById(R.id.nav_view);
        AppBarConfiguration appBarConfiguration = new AppBarConfiguration.Builder(
                R.id.navigation_roulette, R.id.navigation_historique)
                .build();
        NavController navController = Navigation.findNavController(this, R.id.nav_host_fragment_activity_main);
        NavigationUI.setupActionBarWithNavController(this, navController, appBarConfiguration);
        NavigationUI.setupWithNavController(binding.navView, navController);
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

    private void checkNotificationPermissionAndSchedule() {
        if (!NotificationManagerCompat.from(this).areNotificationsEnabled()) {
            Snackbar.make(findViewById(android.R.id.content),
                            "Les notifications sont désactivées.",
                            Snackbar.LENGTH_INDEFINITE)
                    .setAction("Activer", v -> {
                        Intent intent = new Intent();
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            intent.setAction(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
                            intent.putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
                        } else {
                            intent.setAction(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                            intent.setData(Uri.parse("package:" + getPackageName()));
                        }
                        startActivity(intent);
                    })
                    .show();
            return;
        }

        new Handler().postDelayed(() -> {
            Intent intent = new Intent(this, NotificationReceiver.class);
            intent.setAction("com.example.timerapp.NOTIFY");
            sendBroadcast(intent);
        }, 30 * 60 * 1000);
    }

}
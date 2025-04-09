/*
© 2025 Barathoniens. Tous droits réservés.
Ce fichier fait partie d'un projet académique et ne peut être utilisé, modifié ou diffusé sans autorisation.
*/
package fr.barathon.getdrunk.notifications;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import fr.barathon.getdrunk.R;

public class NotificationReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            NotificationCompat.Builder builder = new NotificationCompat.Builder(context, "my_channel_id")
                    .setSmallIcon(R.drawable.ic_notification)
                    .setContentTitle("Boisson terminée ?")
                    .setContentText("Cela fait 30 minutes ! Pense à te réhydrater 🍻")
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setAutoCancel(true);
            NotificationManagerCompat notificationManager = NotificationManagerCompat.from(context);
            notificationManager.notify(1, builder.build());

        } catch (SecurityException e) {
            Toast.makeText(context, "Les notifications ne peuvent pas être envoyées. Acceptez la permission dans les paramètres pour les activer.", Toast.LENGTH_LONG).show();
        }
    }
}

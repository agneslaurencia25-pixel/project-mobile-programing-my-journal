package com.example.myjournal.reminder;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.core.app.NotificationCompat;

import com.example.myjournal.MainActivity;
import com.example.myjournal.R;

public class ReminderReceiver extends BroadcastReceiver {

    public static final String CHANNEL_ID = "journal_reminder_channel";
    public static final int NOTIFICATION_ID = 1001;

    @Override
    public void onReceive(Context context, Intent intent) {
        createNotificationChannel(context);
        showNotification(context);
        // Reschedule untuk besok (alarm one-shot, harus di-set ulang setiap hari)
        if (ReminderManager.isReminderEnabled(context)) {
            ReminderManager.scheduleReminder(
                    context,
                    ReminderManager.getReminderHour(context),
                    ReminderManager.getReminderMinute(context)
            );
        }
    }

    public static void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Journal Reminder",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            channel.setDescription("Daily reminder to write your journal");

            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    public static void showNotification(Context context) {
        Intent mainIntent = new Intent(context, MainActivity.class);
        mainIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                0,
                mainIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("Journal Reminder 📔")
                .setContentText("Sudah nulis jurnal hari ini? Yuk, luangkan waktu sebentar untuk refleksi.")
                .setStyle(new NotificationCompat.BigTextStyle()
                        .bigText("Sudah nulis jurnal hari ini? Yuk, luangkan waktu sebentar untuk refleksi. Setiap cerita kecil layak untuk diingat. ✨"))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.notify(NOTIFICATION_ID, builder.build());
        }
    }
}

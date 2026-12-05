package org.telegram.saragram;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.text.TextUtils;

import androidx.core.app.NotificationCompat;

import org.telegram.messenger.R;
import org.telegram.ui.LaunchActivity;

/**
 * Fires local Saragram message reminder notifications and opens the target chat/message on tap.
 */
public class SaragramReminderReceiver extends BroadcastReceiver {

    private static final String CHANNEL_ID = "saragram_reminders_channel";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null) {
            return;
        }
        int id = intent.getIntExtra(SaragramReminderManager.EXTRA_REMINDER_ID, (int) (System.currentTimeMillis() & 0x7FFF));
        int account = intent.getIntExtra(SaragramReminderManager.EXTRA_ACCOUNT, 0);
        long dialogId = intent.getLongExtra(SaragramReminderManager.EXTRA_DIALOG_ID, 0L);
        int msgId = intent.getIntExtra(SaragramReminderManager.EXTRA_MSG_ID, 0);
        String chatTitle = intent.getStringExtra(SaragramReminderManager.EXTRA_CHAT_TITLE);
        String snippet = intent.getStringExtra(SaragramReminderManager.EXTRA_SNIPPET);

        SaragramReminderManager.removeFired(id);

        try {
            NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) {
                return;
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                NotificationChannel ch = new NotificationChannel(
                        CHANNEL_ID,
                        SaragramStrings.get("reminders_title"),
                        NotificationManager.IMPORTANCE_HIGH
                );
                ch.enableVibration(true);
                nm.createNotificationChannel(ch);
            }

            Intent open = new Intent(context, LaunchActivity.class);
            open.setAction("ir.avanet.saragram.OPEN_REMINDER_" + id);
            open.putExtra(SaragramReminderManager.EXTRA_DIALOG_ID, dialogId);
            open.putExtra(SaragramReminderManager.EXTRA_MSG_ID, msgId);
            open.putExtra(SaragramReminderManager.EXTRA_ACCOUNT, account);
            open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

            PendingIntent pi = PendingIntent.getActivity(
                    context, id, open,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            String title = TextUtils.isEmpty(chatTitle)
                    ? SaragramStrings.get("reminder_notif_title")
                    : (SaragramStrings.get("reminder_notif_title") + " — " + chatTitle);
            String body = TextUtils.isEmpty(snippet) ? ("#" + msgId) : snippet;

            NotificationCompat.Builder b = new NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(R.drawable.notification)
                    .setContentTitle(title)
                    .setContentText(body)
                    .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                    .setAutoCancel(true)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setDefaults(NotificationCompat.DEFAULT_ALL)
                    .setColor(0xFFC81D4E)
                    .setContentIntent(pi);

            nm.notify(id, b.build());
        } catch (Throwable ignore) {
        }
    }
}

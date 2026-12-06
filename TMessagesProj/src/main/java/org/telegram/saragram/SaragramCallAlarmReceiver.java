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
 * Fires high-priority call reminder notification at the scheduled time with a 1-tap Start Call button.
 */
public class SaragramCallAlarmReceiver extends BroadcastReceiver {

    private static final String CHANNEL_ID = "saragram_scheduled_calls_channel";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null) {
            return;
        }
        int id = intent.getIntExtra(SaragramCallScheduler.EXTRA_CALL_ID, (int) (System.currentTimeMillis() & 0x7FFF));
        int account = intent.getIntExtra(SaragramCallScheduler.EXTRA_CALL_ACCOUNT, 0);
        long userId = intent.getLongExtra(SaragramCallScheduler.EXTRA_CALL_USER_ID, 0L);
        String userName = intent.getStringExtra(SaragramCallScheduler.EXTRA_CALL_USER_NAME);
        boolean video = intent.getBooleanExtra(SaragramCallScheduler.EXTRA_CALL_VIDEO, false);

        SaragramCallScheduler.removeFired(id);

        try {
            NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) {
                return;
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                NotificationChannel ch = new NotificationChannel(
                        CHANNEL_ID,
                        SaragramStrings.get("call_schedule_manager_title"),
                        NotificationManager.IMPORTANCE_HIGH
                );
                ch.enableVibration(true);
                nm.createNotificationChannel(ch);
            }

            Intent startCallIntent = new Intent(context, LaunchActivity.class);
            startCallIntent.setAction("ir.avanet.saragram.START_SCHEDULED_CALL_" + id);
            startCallIntent.putExtra(SaragramCallScheduler.EXTRA_CALL_ACCOUNT, account);
            startCallIntent.putExtra(SaragramCallScheduler.EXTRA_CALL_USER_ID, userId);
            startCallIntent.putExtra(SaragramCallScheduler.EXTRA_CALL_VIDEO, video);
            startCallIntent.putExtra(SaragramCallScheduler.EXTRA_CALL_OPEN_CHAT_ONLY, false);
            startCallIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

            PendingIntent startCallPi = PendingIntent.getActivity(
                    context, id, startCallIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            Intent openChatIntent = new Intent(context, LaunchActivity.class);
            openChatIntent.setAction("ir.avanet.saragram.OPEN_SCHEDULED_CALL_CHAT_" + id);
            openChatIntent.putExtra(SaragramCallScheduler.EXTRA_CALL_ACCOUNT, account);
            openChatIntent.putExtra(SaragramCallScheduler.EXTRA_CALL_USER_ID, userId);
            openChatIntent.putExtra(SaragramCallScheduler.EXTRA_CALL_VIDEO, video);
            openChatIntent.putExtra(SaragramCallScheduler.EXTRA_CALL_OPEN_CHAT_ONLY, true);
            openChatIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

            PendingIntent openChatPi = PendingIntent.getActivity(
                    context, id ^ 0x5A5A, openChatIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            String title = TextUtils.isEmpty(userName)
                    ? SaragramStrings.get("call_schedule_notif_title")
                    : (SaragramStrings.get("call_schedule_notif_title") + " — " + userName);
            String body = SaragramStrings.get(video ? "call_schedule_notif_video" : "call_schedule_notif_voice");

            NotificationCompat.Builder b = new NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(R.drawable.notification)
                    .setContentTitle(title)
                    .setContentText(body)
                    .setCategory(NotificationCompat.CATEGORY_CALL)
                    .setAutoCancel(true)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setDefaults(NotificationCompat.DEFAULT_ALL)
                    .setColor(0xFFC81D4E)
                    .setContentIntent(startCallPi)
                    .addAction(R.drawable.msg_callback, SaragramStrings.get("call_schedule_start_now"), startCallPi)
                    .addAction(R.drawable.msg_discussion, SaragramStrings.get("call_schedule_open_chat"), openChatPi);

            nm.notify(id, b.build());
        } catch (Throwable ignore) {
        }
    }
}

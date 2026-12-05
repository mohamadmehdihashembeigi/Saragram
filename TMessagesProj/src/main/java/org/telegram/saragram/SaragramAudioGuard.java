package org.telegram.saragram;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.AudioManager;
import android.os.Build;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.MessageObject;

/**
 * Immediately pauses voice/audio playback when headphones or Bluetooth audio disconnect.
 */
public final class SaragramAudioGuard {

    private static volatile boolean registered = false;

    private static final BroadcastReceiver NOISY_RECEIVER = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null || !AudioManager.ACTION_AUDIO_BECOMING_NOISY.equals(intent.getAction())) {
                return;
            }
            if (!SaragramConfig.isHeadsetAutoPauseEnabled()) {
                return;
            }
            AndroidUtilities.runOnUIThread(() -> {
                try {
                    MediaController mc = MediaController.getInstance();
                    MessageObject playing = mc.getPlayingMessageObject();
                    if (playing != null && !mc.isMessagePaused()) {
                        mc.pauseMessage(playing);
                        SaragramAccessibility.announce(SaragramStrings.get("acc_headset_disconnected_paused"));
                    }
                } catch (Throwable ignore) {
                }
            });
        }
    };

    private SaragramAudioGuard() {
    }

    public static synchronized void ensureRegistered(Context context) {
        if (registered || context == null) {
            return;
        }
        try {
            Context app = context.getApplicationContext();
            IntentFilter filter = new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                app.registerReceiver(NOISY_RECEIVER, filter, Context.RECEIVER_NOT_EXPORTED);
            } else {
                app.registerReceiver(NOISY_RECEIVER, filter);
            }
            registered = true;
        } catch (Throwable ignore) {
        }
    }
}

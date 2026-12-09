package org.telegram.saragram;

import android.content.Context;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Build;
import android.os.PowerManager;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.accessibility.AccessibilityManager;

import org.telegram.messenger.ApplicationLoader;

/**
 * Provides distinct audio/haptic feedback cues for blind voice recording, auto-silencing of
 * screen readers when voice plays/records, queue separator beeps, and screen-off recording wakelock.
 */
public final class SaragramVoiceCueHelper {

    private static PowerManager.WakeLock recordWakeLock;

    private SaragramVoiceCueHelper() {
    }

    public static void silenceScreenReaderIfEnabled(Context context) {
        if (!SaragramConfig.isA11ySilenceOnVoice()) {
            return;
        }
        try {
            Context ctx = context != null ? context : ApplicationLoader.applicationContext;
            if (ctx == null) return;
            AccessibilityManager am = (AccessibilityManager) ctx.getSystemService(Context.ACCESSIBILITY_SERVICE);
            if (am != null && am.isEnabled()) {
                am.interrupt();
            }
        } catch (Throwable ignore) {
        }
    }

    public static void playRecordStart(Context context) {
        silenceScreenReaderIfEnabled(context);
        acquireScreenOffWakeLock(context);
        if (!SaragramConfig.isA11yVoiceRecorderCues()) {
            return;
        }
        playTone(ToneGenerator.TONE_PROP_BEEP, 85, 70);
        vibrate(context, 35);
    }

    public static void playRecordLock(Context context) {
        if (!SaragramConfig.isA11yVoiceRecorderCues()) {
            return;
        }
        playTone(ToneGenerator.TONE_PROP_ACK, 100, 75);
        vibratePattern(context, new long[]{0, 30, 50, 35});
    }

    public static void playRecordPause(Context context) {
        if (!SaragramConfig.isA11yVoiceRecorderCues()) {
            return;
        }
        playTone(ToneGenerator.TONE_PROP_NACK, 90, 65);
        vibrate(context, 25);
    }

    public static void playRecordSend(Context context) {
        releaseScreenOffWakeLock();
        if (!SaragramConfig.isA11yVoiceRecorderCues()) {
            return;
        }
        playTone(ToneGenerator.TONE_PROP_BEEP2, 110, 75);
        vibrate(context, 45);
    }

    public static void playRecordCancel(Context context) {
        releaseScreenOffWakeLock();
        if (!SaragramConfig.isA11yVoiceRecorderCues()) {
            return;
        }
        playTone(ToneGenerator.TONE_SUP_PIP, 75, 60);
        vibrate(context, 20);
    }

    public static void playQueueBeep() {
        if (!SaragramConfig.isVoiceQueueBeepsEnabled()) {
            return;
        }
        playTone(ToneGenerator.TONE_PROP_BEEP, 60, 55);
    }

    public static synchronized void acquireScreenOffWakeLock(Context context) {
        if (!SaragramConfig.isScreenOffVoiceRecording()) {
            return;
        }
        try {
            Context ctx = context != null ? context : ApplicationLoader.applicationContext;
            if (ctx == null) return;
            if (recordWakeLock == null) {
                PowerManager pm = (PowerManager) ctx.getSystemService(Context.POWER_SERVICE);
                if (pm != null) {
                    recordWakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Saragram:VoiceRecording");
                    recordWakeLock.setReferenceCounted(false);
                }
            }
            if (recordWakeLock != null && !recordWakeLock.isHeld()) {
                recordWakeLock.acquire(30 * 60 * 1000L);
            }
        } catch (Throwable ignore) {
        }
    }

    public static synchronized void releaseScreenOffWakeLock() {
        try {
            if (recordWakeLock != null && recordWakeLock.isHeld()) {
                recordWakeLock.release();
            }
        } catch (Throwable ignore) {
        }
    }

    private static void playTone(int toneType, int durationMs, int volume) {
        new Thread(() -> {
            ToneGenerator tg = null;
            try {
                tg = new ToneGenerator(AudioManager.STREAM_NOTIFICATION, volume);
                tg.startTone(toneType, durationMs);
                Thread.sleep(durationMs + 40L);
            } catch (Throwable ignore) {
            } finally {
                if (tg != null) {
                    try {
                        tg.release();
                    } catch (Throwable ignore) {
                    }
                }
            }
        }, "SaragramVoiceCue").start();
    }

    private static void vibrate(Context context, long ms) {
        if (SaragramConfig.isDisableHapticFeedback()) return;
        try {
            Context ctx = context != null ? context : ApplicationLoader.applicationContext;
            if (ctx == null) return;
            Vibrator v = (Vibrator) ctx.getSystemService(Context.VIBRATOR_SERVICE);
            if (v == null || !v.hasVibrator()) return;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                v.vibrate(ms);
            }
        } catch (Throwable ignore) {
        }
    }

    private static void vibratePattern(Context context, long[] pattern) {
        if (SaragramConfig.isDisableHapticFeedback()) return;
        try {
            Context ctx = context != null ? context : ApplicationLoader.applicationContext;
            if (ctx == null) return;
            Vibrator v = (Vibrator) ctx.getSystemService(Context.VIBRATOR_SERVICE);
            if (v == null || !v.hasVibrator()) return;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createWaveform(pattern, -1));
            } else {
                v.vibrate(pattern, -1);
            }
        } catch (Throwable ignore) {
        }
    }
}

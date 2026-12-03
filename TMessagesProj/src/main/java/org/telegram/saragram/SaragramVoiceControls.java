package org.telegram.saragram;

import androidx.media3.common.C;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.MessageObject;

import java.util.Locale;

public final class SaragramVoiceControls {

    public static final float[] STANDARD_SPEEDS = new float[]{0.5f, 1f, 1.2f, 1.5f, 1.7f, 2f};
    public static final float[] EXTENDED_SPEEDS = new float[]{0.5f, 1f, 1.2f, 1.5f, 1.7f, 2f, 2.5f};

    public static final float[] STANDARD_TOGGLE_SPEEDS = new float[]{1f, 1.5f, 2f};
    public static final float[] EXTENDED_TOGGLE_SPEEDS = new float[]{1f, 1.5f, 2f, 2.5f};

    private SaragramVoiceControls() {
    }

    public static float[] getToggleSpeeds() {
        return SaragramConfig.isExtendedVoiceSpeedsEnabled() ? EXTENDED_TOGGLE_SPEEDS : STANDARD_TOGGLE_SPEEDS;
    }

    public static boolean seekRelative(MessageObject target, int deltaSeconds) {
        MediaController mc = MediaController.getInstance();
        MessageObject playing = mc.getPlayingMessageObject();
        if (playing == null) {
            return false;
        }
        if (target != null && !mc.isPlayingMessage(target)) {
            mc.playMessage(target);
            playing = mc.getPlayingMessageObject();
            if (playing == null) {
                return false;
            }
        }

        long durationMs = mc.getDuration();
        if (durationMs <= 0 || durationMs == C.TIME_UNSET) {
            double sec = playing.getDuration();
            if (sec > 0) {
                durationMs = (long) (sec * 1000.0);
            }
        }
        if (durationMs <= 0) {
            return false;
        }

        long currentMs = mc.getProgressMs(playing);
        if (currentMs < 0) {
            currentMs = (long) (playing.audioProgress * durationMs);
        }

        long targetMs = currentMs + deltaSeconds * 1000L;
        if (targetMs < 0) {
            targetMs = 0;
        } else if (targetMs > durationMs - 400) {
            targetMs = Math.max(0, durationMs - 400);
        }

        boolean ok = mc.seekToProgressMs(playing, targetMs);
        if (!ok) {
            ok = mc.seekToProgress(playing, (float) targetMs / (float) durationMs);
        }

        if (ok && SaragramConfig.isAnnouncePlaybackChangesEnabled()) {
            if (targetMs == 0) {
                AndroidUtilities.makeAccessibilityAnnouncement(SaragramStrings.get("acc_seek_start"));
            } else {
                String pos = formatTimeSec((int) (targetMs / 1000L));
                String total = formatTimeSec((int) (durationMs / 1000L));
                AndroidUtilities.makeAccessibilityAnnouncement(SaragramStrings.format("acc_position_fmt", pos, total));
            }
        }
        return ok;
    }

    public static float cyclePlaybackSpeed(boolean isMusic) {
        MediaController mc = MediaController.getInstance();
        float current = mc.getPlaybackSpeed(isMusic);
        float[] cycle = getToggleSpeeds();
        int idx = -1;
        for (int i = 0; i < cycle.length; i++) {
            if (current - 0.1f <= cycle[i]) {
                idx = i;
                break;
            }
        }
        idx = (idx + 1) % cycle.length;
        float next = cycle[idx];
        mc.setPlaybackSpeed(isMusic, next);
        if (SaragramConfig.isAnnouncePlaybackChangesEnabled()) {
            AndroidUtilities.makeAccessibilityAnnouncement(
                    SaragramStrings.format("acc_speed_changed_fmt", formatSpeedNumber(next))
            );
        }
        return next;
    }

    public static String formatSpeedNumber(float speed) {
        if (Math.abs(speed - Math.round(speed)) < 0.05f) {
            return Integer.toString(Math.round(speed));
        }
        return String.format(Locale.US, "%.1f", speed);
    }

    public static String formatSpeedLabel(float speed) {
        return formatSpeedNumber(speed) + "x";
    }

    public static String formatTimeSec(int totalSeconds) {
        if (totalSeconds < 0) {
            totalSeconds = 0;
        }
        return LocaleController.formatDuration(totalSeconds);
    }
}

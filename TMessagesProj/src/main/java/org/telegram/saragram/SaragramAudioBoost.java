package org.telegram.saragram;

import android.media.audiofx.LoudnessEnhancer;

public final class SaragramAudioBoost {

    private static LoudnessEnhancer enhancer;
    private static int attachedSessionId = 0;

    private SaragramAudioBoost() {
    }

    public static synchronized void attach(int audioSessionId, boolean isVoiceOrRound) {
        if (!SaragramConfig.isVoiceVolumeBoost() || !isVoiceOrRound || audioSessionId <= 0) {
            release();
            return;
        }
        if (enhancer != null && attachedSessionId == audioSessionId) {
            try {
                enhancer.setTargetGain(650);
                enhancer.setEnabled(true);
                return;
            } catch (Throwable ignore) {
            }
        }
        release();
        try {
            enhancer = new LoudnessEnhancer(audioSessionId);
            enhancer.setTargetGain(650); // ~200% perceived loudness without harsh digital clipping
            enhancer.setEnabled(true);
            attachedSessionId = audioSessionId;
        } catch (Throwable ignore) {
            enhancer = null;
            attachedSessionId = 0;
        }
    }

    public static synchronized void release() {
        if (enhancer != null) {
            try {
                enhancer.setEnabled(false);
            } catch (Throwable ignore) {
            }
            try {
                enhancer.release();
            } catch (Throwable ignore) {
            }
            enhancer = null;
        }
        attachedSessionId = 0;
    }
}

package org.telegram.saragram;

public final class SaragramVoiceQuality {

    public static final int QUALITY_STANDARD = 0; // 30 kbps
    public static final int QUALITY_HD = 1;       // 64 kbps
    public static final int QUALITY_STUDIO = 2;   // 96 kbps (default)
    public static final int QUALITY_ULTRA = 3;    // 128 kbps
    public static final int QUALITY_MASTER = 4;   // 192 kbps
    public static final int QUALITY_MAX = 5;      // 256 kbps

    private SaragramVoiceQuality() {
    }

    public static int getBitrateBps() {
        switch (SaragramConfig.getVoiceQualityMode()) {
            case QUALITY_STANDARD:
                return 30 * 1024;
            case QUALITY_HD:
                return 64 * 1024;
            case QUALITY_ULTRA:
                return 128 * 1024;
            case QUALITY_MASTER:
                return 192 * 1024;
            case QUALITY_MAX:
                return 256 * 1024;
            case QUALITY_STUDIO:
            default:
                return 96 * 1024;
        }
    }

    public static int getOpusComplexity() {
        return SaragramConfig.getVoiceQualityMode() == QUALITY_STANDARD ? 0 : 10;
    }

    public static int getSampleRate() {
        return SaragramConfig.getVoiceSampleRate();
    }

    public static boolean shouldTryStereo() {
        int mode = SaragramConfig.getVoiceChannelMode();
        return mode == SaragramConfig.VOICE_CH_AUTO || mode == SaragramConfig.VOICE_CH_STEREO;
    }

    public static String getCurrentLabel() {
        switch (SaragramConfig.getVoiceQualityMode()) {
            case QUALITY_STANDARD:
                return SaragramStrings.get("vq_standard");
            case QUALITY_HD:
                return SaragramStrings.get("vq_hd");
            case QUALITY_ULTRA:
                return SaragramStrings.get("vq_ultra");
            case QUALITY_MASTER:
                return SaragramStrings.get("vq_master");
            case QUALITY_MAX:
                return SaragramStrings.get("vq_max");
            case QUALITY_STUDIO:
            default:
                return SaragramStrings.get("vq_studio");
        }
    }

    public static String getChannelModeLabel() {
        switch (SaragramConfig.getVoiceChannelMode()) {
            case SaragramConfig.VOICE_CH_STEREO:
                return SaragramStrings.get("vch_stereo");
            case SaragramConfig.VOICE_CH_MONO:
                return SaragramStrings.get("vch_mono");
            case SaragramConfig.VOICE_CH_AUTO:
            default:
                return SaragramStrings.get("vch_auto");
        }
    }

    public static String getSampleRateLabel() {
        return (getSampleRate() / 1000) + " kHz";
    }

    public static void syncNative() {
        syncNative(1);
    }

    public static void syncNative(int activeChannels) {
        try {
            nSetOpusConfig(getBitrateBps(), getOpusComplexity(), activeChannels == 2 ? 2 : 1);
        } catch (Throwable ignore) {
        }
    }

    private static native void nSetOpusConfig(int bitrate, int complexity, int channels);
}

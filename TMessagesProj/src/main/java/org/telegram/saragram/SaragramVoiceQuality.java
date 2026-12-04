package org.telegram.saragram;

public final class SaragramVoiceQuality {

    public static final int QUALITY_STANDARD = 0;
    public static final int QUALITY_HD = 1;
    public static final int QUALITY_STUDIO = 2;

    private SaragramVoiceQuality() {
    }

    public static int getBitrateBps() {
        switch (SaragramConfig.getVoiceQualityMode()) {
            case QUALITY_STANDARD:
                return 30 * 1024;
            case QUALITY_HD:
                return 64 * 1024;
            case QUALITY_STUDIO:
            default:
                return 96 * 1024;
        }
    }

    public static int getOpusComplexity() {
        return SaragramConfig.getVoiceQualityMode() == QUALITY_STANDARD ? 0 : 10;
    }

    public static String getCurrentLabel() {
        switch (SaragramConfig.getVoiceQualityMode()) {
            case QUALITY_STANDARD:
                return SaragramStrings.get("vq_standard");
            case QUALITY_HD:
                return SaragramStrings.get("vq_hd");
            case QUALITY_STUDIO:
            default:
                return SaragramStrings.get("vq_studio");
        }
    }

    public static void syncNative() {
        try {
            nSetOpusConfig(getBitrateBps(), getOpusComplexity());
        } catch (Throwable ignore) {
        }
    }

    private static native void nSetOpusConfig(int bitrate, int complexity);
}

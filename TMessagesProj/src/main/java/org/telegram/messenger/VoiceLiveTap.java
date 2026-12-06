// [VOICE-LIVE] A read-only tap on the voice recorder's PCM (both recorder paths: MediaController's AudioRecord loop and
// AudioRecorderV2's AudioCapture). The live transcript (org.telegram.ui.VoiceLive) listens here instead of opening a second
// microphone. No sink = one volatile read per chunk, nothing else.
package org.telegram.messenger;

import java.nio.ByteBuffer;

public final class VoiceLiveTap {

    public static final int SOURCE_LEGACY = 1;
    public static final int SOURCE_V2 = 2;

    public interface Sink {
        /** Recorder thread. {@code buf} holds {@code len} bytes of mono PCM16 (little-endian) from index 0; read it with
         *  absolute gets only — the recorder keeps using the buffer's position / limit. */
        void onPcm(ByteBuffer buf, int len, int sampleRate, int source);
    }

    private static volatile Sink sink;
    private static ByteBuffer stereoDownmixBuf;

    private VoiceLiveTap() {}

    public static void setSink(Sink s) {
        sink = s;
    }

    public static void clearSink(Sink s) {
        if (sink == s) sink = null;
    }

    public static boolean hasSink() {
        return sink != null;
    }

    public static void feed(ByteBuffer buf, int len, int sampleRate, int source) {
        final Sink s = sink;
        if (s == null || buf == null || len <= 0) return;
        try {
            s.onPcm(buf, len, sampleRate, source);
        } catch (Throwable e) {
            FileLog.e(e);
        }
    }

    public static void feedStereoAsMono(ByteBuffer stereoBuf, int len, int sampleRate, int source) {
        final Sink s = sink;
        if (s == null || stereoBuf == null || len < 4) return;
        final int frames = len / 4;
        final int monoLen = frames * 2;
        try {
            ByteBuffer mono = stereoDownmixBuf;
            if (mono == null || mono.capacity() < monoLen) {
                mono = ByteBuffer.allocateDirect(monoLen).order(java.nio.ByteOrder.LITTLE_ENDIAN);
                stereoDownmixBuf = mono;
            }
            for (int i = 0; i < frames; i++) {
                int srcOff = i * 4;
                short left = (short) ((stereoBuf.get(srcOff) & 0xFF) | (stereoBuf.get(srcOff + 1) << 8));
                short right = (short) ((stereoBuf.get(srcOff + 2) & 0xFF) | (stereoBuf.get(srcOff + 3) << 8));
                int avg = ((int) left + (int) right) >> 1;
                int dstOff = i * 2;
                mono.put(dstOff, (byte) (avg & 0xFF));
                mono.put(dstOff + 1, (byte) ((avg >> 8) & 0xFF));
            }
            s.onPcm(mono, monoLen, sampleRate, source);
        } catch (Throwable e) {
            FileLog.e(e);
        }
    }
}

package org.telegram.saragram;

import android.os.SystemClock;
import android.text.TextUtils;

import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Computes real-time EMA download/upload speed (KB/s, MB/s) for active file transfers.
 */
public final class SaragramSpeedTracker {

    private static final class Sample {
        long lastBytes;
        long lastTimeMs;
        double emaBytesPerSec;
    }

    private static final ConcurrentHashMap<String, Sample> SAMPLES = new ConcurrentHashMap<>();
    private static volatile long lastGlobalBytesPerSec = 0L;
    private static volatile long lastGlobalUpdateMs = 0L;

    private SaragramSpeedTracker() {
    }

    public static void recordProgress(String key, long transferredBytes) {
        if (!SaragramConfig.isShowTransferSpeed() || TextUtils.isEmpty(key) || transferredBytes < 0) {
            return;
        }
        long now = SystemClock.elapsedRealtime();
        if (SAMPLES.size() > 64) {
            pruneStale(now);
        }
        Sample s = SAMPLES.get(key);
        if (s == null) {
            s = new Sample();
            s.lastBytes = transferredBytes;
            s.lastTimeMs = now;
            s.emaBytesPerSec = 0;
            SAMPLES.put(key, s);
            return;
        }
        long dt = now - s.lastTimeMs;
        if (dt < 250) {
            return;
        }
        long db = transferredBytes - s.lastBytes;
        if (db >= 0) {
            double instant = (db * 1000.0) / dt;
            s.emaBytesPerSec = s.emaBytesPerSec <= 0.1 ? instant : (s.emaBytesPerSec * 0.65 + instant * 0.35);
            if (s.emaBytesPerSec > 0) {
                lastGlobalBytesPerSec = Math.round(s.emaBytesPerSec);
                lastGlobalUpdateMs = now;
            }
        }
        s.lastBytes = transferredBytes;
        s.lastTimeMs = now;
    }

    public static String getSpeedLabel(String key) {
        if (!SaragramConfig.isShowTransferSpeed()) {
            return null;
        }
        long now = SystemClock.elapsedRealtime();
        if (!TextUtils.isEmpty(key)) {
            Sample s = SAMPLES.get(key);
            if (s != null && (now - s.lastTimeMs) <= 4500 && s.emaBytesPerSec >= 1024) {
                return formatRate(Math.round(s.emaBytesPerSec), false);
            }
        }
        return null;
    }

    public static String getCompactGlobalSpeedLabel() {
        if (!SaragramConfig.isShowTransferSpeed()) {
            return null;
        }
        long now = SystemClock.elapsedRealtime();
        if ((now - lastGlobalUpdateMs) > 3500 || lastGlobalBytesPerSec < 1024) {
            return null;
        }
        return formatRate(lastGlobalBytesPerSec, true);
    }

    public static String formatRate(long bytesPerSec, boolean compact) {
        if (bytesPerSec < 1024) {
            return bytesPerSec + (compact ? "B/s" : " B/s");
        }
        double kb = bytesPerSec / 1024.0;
        if (kb < 1024.0) {
            String raw = String.format(Locale.US, compact ? "%.0fK/s" : "%.0f KB/s", kb);
            return SaragramStrings.isPersian() ? SaragramStrings.toPersianDigits(raw) : raw;
        }
        double mb = kb / 1024.0;
        String raw = String.format(Locale.US, compact ? "%.1fM/s" : "%.1f MB/s", mb);
        return SaragramStrings.isPersian() ? SaragramStrings.toPersianDigits(raw) : raw;
    }

    private static void pruneStale(long now) {
        for (String k : SAMPLES.keySet()) {
            Sample s = SAMPLES.get(k);
            if (s == null || (now - s.lastTimeMs) > 15000) {
                SAMPLES.remove(k);
            }
        }
    }
}

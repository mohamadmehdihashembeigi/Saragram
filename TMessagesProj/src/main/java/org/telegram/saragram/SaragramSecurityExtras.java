package org.telegram.saragram;

import android.app.Activity;
import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.net.Uri;
import android.text.TextUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.LaunchActivity;

import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Security & Privacy v2.0.0 extensions:
 * - Feature #24: Tap-to-reveal Sensitive Media Blur tracker
 * - Feature #28: URL Unshortener & Real Destination Preview
 * - Feature #29: Shake-to-Lock Panic Detector with adjustable Sensitivity Slider (1..10)
 */
public final class SaragramSecurityExtras {

    private static final Set<String> revealedMediaKeys = new HashSet<>();
    private static final Set<String> SHORTENER_HOSTS = new HashSet<>(Arrays.asList(
            "bit.ly", "tinyurl.com", "t.co", "goo.gl", "ow.ly", "is.gd", "buff.ly",
            "rb.gy", "cutt.ly", "shorturl.at", "tiny.cc", "yun.ir", "b2n.ir", "zil.ink", "zaya.io"
    ));

    private static SensorManager sensorManager;
    private static SensorEventListener shakeListener;
    private static long lastShakeTimeMs = 0L;

    private SaragramSecurityExtras() {
    }

    // --- Feature #24: Blur Sensitive Media ---
    private static String mediaKey(MessageObject msg) {
        return msg == null ? "" : (msg.getDialogId() + "_" + msg.getId());
    }

    public static boolean isMediaBlurred(MessageObject msg) {
        if (!SaragramConfig.isBlurSensitiveMediaEnabled() || msg == null) return false;
        if (!(msg.isPhoto() || msg.isVideo() || msg.isRoundVideo() || msg.isGif())) return false;
        return !revealedMediaKeys.contains(mediaKey(msg));
    }

    public static void revealMedia(MessageObject msg) {
        if (msg != null) {
            revealedMediaKeys.add(mediaKey(msg));
        }
    }

    // --- Feature #28: URL Unshortener ---
    public static boolean isShortenedUrl(String url) {
        if (!SaragramConfig.isUrlUnshortenerEnabled() || TextUtils.isEmpty(url)) return false;
        try {
            Uri uri = Uri.parse(url);
            String host = uri.getHost();
            if (TextUtils.isEmpty(host)) return false;
            host = host.toLowerCase(Locale.ROOT).replaceFirst("^www\\.", "");
            return SHORTENER_HOSTS.contains(host);
        } catch (Throwable ignore) {
            return false;
        }
    }

    public static void expandAndConfirmUrl(Context context, BaseFragment fragment, String shortUrl, Runnable onOpen) {
        if (context == null || TextUtils.isEmpty(shortUrl)) {
            if (onOpen != null) onOpen.run();
            return;
        }
        boolean fa = SaragramStrings.isPersian();
        if (fragment != null) {
            BulletinFactory.of(fragment).createSimpleBulletin(R.raw.info,
                    fa ? "در حال بررسی مقصد واقعی لینک..." : "Checking real destination URL...").show();
        }
        new Thread(() -> {
            String resolved = resolveRedirects(shortUrl, 5);
            AndroidUtilities.runOnUIThread(() -> {
                String msg = (fa ? "لینک کوتاه:\n" : "Short URL:\n") + shortUrl
                        + (fa ? "\n\nمقصد واقعی:\n" : "\n\nDestination:\n") + resolved;
                AlertDialog.Builder b = new AlertDialog.Builder(context);
                b.setTitle(SaragramStrings.get("v2_url_unshortener"));
                b.setMessage(msg);
                b.setPositiveButton(fa ? "باز کردن" : "Open", (d, w) -> {
                    if (onOpen != null) onOpen.run();
                });
                b.setNeutralButton(SaragramStrings.get("copy_action"), (d, w) -> AndroidUtilities.addToClipboard(resolved));
                b.setNegativeButton(SaragramStrings.get("cancel"), null);
                if (fragment != null) fragment.showDialog(b.create()); else b.show();
            });
        }, "SaragramUnshorten").start();
    }

    private static String resolveRedirects(String startUrl, int maxHops) {
        String current = startUrl;
        for (int hop = 0; hop < maxHops; hop++) {
            HttpURLConnection conn = null;
            try {
                conn = (HttpURLConnection) new URL(current).openConnection();
                conn.setRequestMethod("HEAD");
                conn.setInstanceFollowRedirects(false);
                conn.setConnectTimeout(6000);
                conn.setReadTimeout(6000);
                conn.setRequestProperty("User-Agent", "Saragram/2.0");
                int code = conn.getResponseCode();
                if (code >= 300 && code < 400) {
                    String loc = conn.getHeaderField("Location");
                    if (TextUtils.isEmpty(loc)) break;
                    current = new URL(new URL(current), loc).toString();
                } else {
                    break;
                }
            } catch (Throwable ignore) {
                break;
            } finally {
                if (conn != null) conn.disconnect();
            }
        }
        return current;
    }

    // --- Feature #29: Shake-to-Lock Panic with Adjustable Sensitivity Slider (1..10) ---
    public static void registerShakeDetector(Activity activity) {
        unregisterShakeDetector();
        if (!SaragramConfig.isShakeToLockEnabled() || activity == null) {
            return;
        }
        try {
            sensorManager = (SensorManager) activity.getSystemService(Context.SENSOR_SERVICE);
            if (sensorManager == null) return;
            Sensor accel = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            if (accel == null) return;

            shakeListener = new SensorEventListener() {
                @Override
                public void onSensorChanged(SensorEvent event) {
                    if (!SaragramConfig.isShakeToLockEnabled() || event == null || event.values == null) return;
                    float x = event.values[0] / SensorManager.GRAVITY_EARTH;
                    float y = event.values[1] / SensorManager.GRAVITY_EARTH;
                    float z = event.values[2] / SensorManager.GRAVITY_EARTH;
                    double gForce = Math.sqrt(x * x + y * y + z * z);

                    // Sensitivity 1 (firmest: 4.1G) .. 5 (balanced: 2.8G) .. 10 (most sensitive: 1.65G)
                    int sens = SaragramConfig.getShakeSensitivity();
                    double threshold = 4.35 - (sens * 0.27);
                    if (gForce >= threshold) {
                        long now = System.currentTimeMillis();
                        if (now - lastShakeTimeMs < 2000L) return;
                        lastShakeTimeMs = now;
                        triggerPanicLock(activity);
                    }
                }

                @Override
                public void onAccuracyChanged(Sensor sensor, int accuracy) {
                }
            };
            sensorManager.registerListener(shakeListener, accel, SensorManager.SENSOR_DELAY_UI);
        } catch (Throwable ignore) {
        }
    }

    public static void unregisterShakeDetector() {
        try {
            if (sensorManager != null && shakeListener != null) {
                sensorManager.unregisterListener(shakeListener);
            }
        } catch (Throwable ignore) {
        }
        shakeListener = null;
    }

    private static void triggerPanicLock(Activity activity) {
        AndroidUtilities.runOnUIThread(() -> {
            try {
                if (SharedConfig.passcodeHash != null && !SharedConfig.passcodeHash.isEmpty()) {
                    SharedConfig.appLocked = true;
                    SharedConfig.saveConfig();
                    if (activity instanceof LaunchActivity) {
                        ((LaunchActivity) activity).showPasscodeActivity(true, false, 0, 0, null, null);
                        return;
                    }
                }
                // Fallback when no Telegram passcode is set: lock chat sessions & move app to background immediately
                SaragramChatLockManager.lockAllSessions();
                activity.moveTaskToBack(true);
            } catch (Throwable ignore) {
            }
        });
    }
}

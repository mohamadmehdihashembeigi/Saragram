package org.telegram.saragram;

import android.app.Activity;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.SystemClock;
import android.text.InputType;
import android.text.TextUtils;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.core.app.NotificationCompat;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.BuildConfig;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.R;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.lang.ref.WeakReference;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * In-app Social Media Downloader (YouTube, Instagram, TikTok, X, Aparat, SoundCloud, etc.)
 * powered by the Saragram bridge (https://oxintec.ir/sgpanel/api/v1/social/*).
 * Runs on a dedicated background pool with live Android progress notifications,
 * cancel action, completion notification with exact save path, Open/Share actions,
 * and one-tap chat sending.
 */
public final class SaragramSocialDownloader {

    private static String getSocialBaseUrl() {
        return SaragramPanelClient.getActiveBaseUrl() + "/api/v1/social";
    }
    private static final String CHANNEL_PROGRESS = "saragram_social_dl_progress";
    private static final String CHANNEL_DONE = "saragram_social_dl_done";

    private static final ExecutorService INSPECT_EXECUTOR = Executors.newCachedThreadPool();
    private static final ExecutorService DOWNLOAD_EXECUTOR = Executors.newFixedThreadPool(3);
    private static final AtomicInteger NEXT_NOTIF_ID = new AtomicInteger(92100);
    private static final ConcurrentHashMap<Integer, ActiveTask> ACTIVE_TASKS = new ConcurrentHashMap<>();

    private static final class ActiveTask {
        final AtomicBoolean cancelled = new AtomicBoolean(false);
        volatile HttpURLConnection connection;
    }

    private SaragramSocialDownloader() {
    }

    public static void cancelDownload(Context context, int downloadId) {
        ActiveTask task = ACTIVE_TASKS.remove(downloadId);
        if (task != null) {
            task.cancelled.set(true);
            HttpURLConnection c = task.connection;
            if (c != null) {
                INSPECT_EXECUTOR.execute(() -> {
                    try {
                        c.disconnect();
                    } catch (Throwable ignore) {
                    }
                });
            }
        }
        Context appCtx = context != null ? context.getApplicationContext() : ApplicationLoader.applicationContext;
        if (appCtx != null) {
            NotificationManager nm = (NotificationManager) appCtx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) {
                nm.cancel(downloadId);
            }
            boolean fa = SaragramStrings.isPersian();
            String msg = fa ? "دانلود لغو شد." : "Download cancelled.";
            AndroidUtilities.runOnUIThread(() -> {
                SaragramUi.showToastSafe(appCtx, msg, Toast.LENGTH_SHORT);
                SaragramAccessibility.announce(msg);
            });
        }
    }

    public static void showDownloaderDialog(Activity activity, BaseFragment fragment, int account, long dialogId, String prefillUrl) {
        if (!SaragramUi.isActivityUsable(activity)) return;
        boolean fa = SaragramStrings.isPersian();

        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = AndroidUtilities.dp(20);
        box.setPadding(pad, AndroidUtilities.dp(8), pad, AndroidUtilities.dp(4));

        EditText urlInput = SaragramUi.addLabeledInput(
                box,
                activity,
                fa ? "لینک یوتیوب، اسپاتیفای، ساندکلاد، اینستاگرام، تیک‌تاک، ایکس، آپارات و...:" : "YouTube, Spotify, SoundCloud, Instagram, TikTok, X, Aparat URL:",
                "https://...",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI,
                false
        );

        String initial = prefillUrl;
        if (TextUtils.isEmpty(initial)) {
            initial = readUrlFromClipboard(activity);
        }
        if (!TextUtils.isEmpty(initial)) {
            urlInput.setText(initial);
            urlInput.setSelection(initial.length());
        }

        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle(fa ? "دانلودر یوتیوب و شبکه‌های اجتماعی" : "Social Media Downloader");
        b.setView(box);
        b.setPositiveButton(fa ? "بررسی و انتخاب کیفیت" : "Inspect & Download", (d, w) -> {
            String url = urlInput.getText() != null ? urlInput.getText().toString().trim() : "";
            if (!url.startsWith("http://") && !url.startsWith("https://")) {
                SaragramUi.showErrorBulletinSafe(fragment, fa ? "لطفاً یک لینک معتبر (شروع با https://) وارد کنید." : "Please enter a valid http/https URL.");
                return;
            }
            inspectUrlAsync(activity, fragment, account, dialogId, url);
        });
        b.setNegativeButton(SaragramStrings.get("cancel"), null);
        SaragramUi.showDialogSafe(activity, fragment, b);
    }

    private static String readUrlFromClipboard(Context context) {
        try {
            android.content.ClipboardManager cm = (android.content.ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null && cm.hasPrimaryClip() && cm.getPrimaryClip() != null && cm.getPrimaryClip().getItemCount() > 0) {
                CharSequence txt = cm.getPrimaryClip().getItemAt(0).coerceToText(context);
                if (txt != null) {
                    String s = txt.toString().trim();
                    if (s.startsWith("http://") || s.startsWith("https://")) {
                        return s;
                    }
                }
            }
        } catch (Throwable ignore) {
        }
        return "";
    }

    private static void inspectUrlAsync(Activity activity, BaseFragment fragment, int account, long dialogId, String url) {
        boolean fa = SaragramStrings.isPersian();
        SaragramUi.showBulletinSafe(fragment, R.raw.info, fa ? "در حال بررسی لینک از طریق سرور..." : "Inspecting media link...");
        WeakReference<Activity> actRef = new WeakReference<>(activity);
        WeakReference<BaseFragment> fragRef = new WeakReference<>(fragment);
        INSPECT_EXECUTOR.execute(() -> {
            try {
                JSONObject reqBody = new JSONObject();
                reqBody.put("url", url);
                HttpURLConnection conn = (HttpURLConnection) new URL(getSocialBaseUrl() + "/inspect").openConnection();
                conn.setRequestMethod("POST");
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(45000);
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                conn.setRequestProperty("User-Agent", "Saragram/" + BuildConfig.SARAGRAM_VERSION);
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(reqBody.toString().getBytes(StandardCharsets.UTF_8));
                }
                int code = conn.getResponseCode();
                InputStream is = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
                String respStr = readAll(is);
                conn.disconnect();

                JSONObject json = new JSONObject(respStr);
                if (!json.optBoolean("ok", false)) {
                    String err = json.optString("error", fa ? "بررسی لینک ناموفق بود." : "Failed to inspect link.");
                    SaragramUi.showErrorBulletinSafe(fragRef.get(), err);
                    return;
                }
                String title = json.optString("title", "Saragram_Media");
                String uploader = json.optString("uploader", "");
                String extractor = json.optString("extractor", "");
                int durSec = json.optInt("duration", 0);
                JSONArray fmts = json.optJSONArray("formats");

                final String[] fmtIds;
                final CharSequence[] fmtLabels;
                if (fmts != null && fmts.length() > 0) {
                    fmtIds = new String[fmts.length()];
                    fmtLabels = new CharSequence[fmts.length()];
                    for (int i = 0; i < fmts.length(); i++) {
                        JSONObject f = fmts.optJSONObject(i);
                        fmtIds[i] = f != null ? f.optString("id", "720p") : "720p";
                        fmtLabels[i] = f != null ? f.optString(fa ? "label_fa" : "label_en", fmtIds[i]) : "720p";
                    }
                } else {
                    fmtIds = new String[]{"720p", "360p", "1080p", "mp3"};
                    fmtLabels = fa
                            ? new String[]{"ویدیو باکیفیت (720p MP4)", "ویدیو کم‌حجم (360p MP4)", "ویدیو فول‌اچ‌دی (1080p MP4)", "فقط صوت (MP3 192k)"}
                            : new String[]{"HD Video (720p MP4)", "Compact Video (360p MP4)", "Full HD Video (1080p MP4)", "Audio Only (MP3 192k)"};
                }

                String meta = title;
                if (!TextUtils.isEmpty(extractor)) meta += "\n" + extractor;
                if (!TextUtils.isEmpty(uploader)) meta += " · " + uploader;
                if (durSec > 0) meta += " · " + String.format(Locale.US, "%d:%02d", durSec / 60, durSec % 60);
                final String finalTitle = title;
                final String finalMeta = meta;

                AndroidUtilities.runOnUIThread(() -> {
                    Activity a = actRef.get();
                    BaseFragment f = fragRef.get();
                    if (!SaragramUi.isActivityUsable(a)) return;
                    AlertDialog.Builder b = new AlertDialog.Builder(a);
                    b.setTitle(finalMeta);
                    b.setItems(fmtLabels, (d, which) -> {
                        if (which >= 0 && which < fmtIds.length) {
                            downloadFormatAsync(a, f, account, dialogId, url, fmtIds[which], finalTitle);
                        }
                    });
                    b.setNegativeButton(SaragramStrings.get("cancel"), null);
                    SaragramUi.showDialogSafe(a, f, b);
                });
            } catch (Throwable e) {
                SaragramUi.showErrorBulletinSafe(fragRef.get(), fa
                        ? "اتصال به سرور دانلودر برقرار نشد. اینترنت را بررسی کنید."
                        : "Could not reach downloader server.");
            }
        });
    }

    private static void ensureChannels(NotificationManager nm, boolean fa) {
        if (nm == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }
        NotificationChannel prog = new NotificationChannel(
                CHANNEL_PROGRESS,
                fa ? "پیشرفت دانلودر ساراگرام" : "Saragram Downloader Progress",
                NotificationManager.IMPORTANCE_LOW
        );
        prog.setDescription(fa ? "نمایش زنده درصد و سرعت دانلود از شبکه‌های اجتماعی" : "Live download progress and speed");
        prog.setShowBadge(false);
        nm.createNotificationChannel(prog);

        NotificationChannel done = new NotificationChannel(
                CHANNEL_DONE,
                fa ? "اعلان اتمام دانلود ساراگرام" : "Saragram Downloads Completed",
                NotificationManager.IMPORTANCE_DEFAULT
        );
        done.setDescription(fa ? "اعلان تکمیل یا خطای دانلود و مسیر ذخیره فایل" : "Completion and error notifications for downloads");
        nm.createNotificationChannel(done);
    }

    private static PendingIntent buildCancelPendingIntent(Context appCtx, int notifId) {
        Intent cancelIntent = new Intent(appCtx, SaragramSocialDownloadReceiver.class);
        cancelIntent.setAction(SaragramSocialDownloadReceiver.ACTION_CANCEL);
        cancelIntent.putExtra(SaragramSocialDownloadReceiver.EXTRA_DOWNLOAD_ID, notifId);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        return PendingIntent.getBroadcast(appCtx, notifId, cancelIntent, flags);
    }

    private static PendingIntent buildOpenPendingIntent(Context appCtx, int reqCode, Uri uri, String mime) {
        if (uri == null) return null;
        Intent viewIntent = new Intent(Intent.ACTION_VIEW);
        viewIntent.setDataAndType(uri, TextUtils.isEmpty(mime) ? "*/*" : mime);
        viewIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        return PendingIntent.getActivity(appCtx, reqCode, viewIntent, flags);
    }

    private static PendingIntent buildSharePendingIntent(Context appCtx, int reqCode, Uri uri, String mime, String title) {
        if (uri == null) return null;
        Intent share = new Intent(Intent.ACTION_SEND);
        share.setType(TextUtils.isEmpty(mime) ? "*/*" : mime);
        share.putExtra(Intent.EXTRA_STREAM, uri);
        share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        Intent chooser = Intent.createChooser(share, title);
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        return PendingIntent.getActivity(appCtx, reqCode, chooser, flags);
    }

    private static String formatSpeed(long bytesPerSec) {
        if (bytesPerSec <= 0) return "";
        if (bytesPerSec >= 1024L * 1024L) {
            return String.format(Locale.US, "%.1f MB/s", bytesPerSec / (1024.0 * 1024.0));
        }
        return String.format(Locale.US, "%d KB/s", Math.max(1L, bytesPerSec / 1024L));
    }

    private static void postProgressNotification(NotificationManager nm, Context appCtx, int notifId, boolean fa,
                                                 String displayTitle, int percent, boolean indeterminate, String statusLine) {
        if (nm == null || appCtx == null) return;
        try {
            NotificationCompat.Builder nb = new NotificationCompat.Builder(appCtx, CHANNEL_PROGRESS)
                    .setSmallIcon(R.drawable.notification)
                    .setContentTitle(displayTitle)
                    .setContentText(statusLine)
                    .setSubText(fa ? "Downloads/Saragram/Social" : "Downloads/Saragram/Social")
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                    .setSilent(true)
                    .setPriority(NotificationCompat.PRIORITY_LOW)
                    .setCategory(NotificationCompat.CATEGORY_PROGRESS)
                    .setProgress(100, Math.max(0, Math.min(100, percent)), indeterminate)
                    .addAction(0, fa ? "لغو دانلود" : "Cancel", buildCancelPendingIntent(appCtx, notifId));
            nm.notify(notifId, nb.build());
        } catch (Throwable ignore) {
        }
    }

    private static void postErrorNotification(NotificationManager nm, Context appCtx, int notifId, boolean fa,
                                              String displayTitle, String errorMsg) {
        if (nm == null || appCtx == null) return;
        try {
            nm.cancel(notifId);
            NotificationCompat.Builder nb = new NotificationCompat.Builder(appCtx, CHANNEL_DONE)
                    .setSmallIcon(R.drawable.notification)
                    .setContentTitle(fa ? ("خطا در دانلود: " + displayTitle) : ("Download Failed: " + displayTitle))
                    .setContentText(errorMsg)
                    .setStyle(new NotificationCompat.BigTextStyle().bigText(errorMsg))
                    .setAutoCancel(true)
                    .setOngoing(false)
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT);
            nm.notify(notifId + 1, nb.build());
        } catch (Throwable ignore) {
        }
    }

    private static void postCompleteNotification(NotificationManager nm, Context appCtx, int notifId, boolean fa,
                                                 String fileName, String saveLocation, long fileSize,
                                                 Uri actionUri, String mime) {
        if (nm == null || appCtx == null) return;
        try {
            nm.cancel(notifId);
            String sizeStr = AndroidUtilities.formatFileSize(fileSize);
            String shortSummary = fa
                    ? ("ذخیره شد در " + saveLocation + " (" + sizeStr + ")")
                    : ("Saved to " + saveLocation + " (" + sizeStr + ")");
            String fullDetails = fa
                    ? (fileName + "\nمسیر ذخیره: " + saveLocation + "/" + fileName + "\nحجم فایل: " + sizeStr)
                    : (fileName + "\nSaved path: " + saveLocation + "/" + fileName + "\nFile size: " + sizeStr);

            NotificationCompat.Builder nb = new NotificationCompat.Builder(appCtx, CHANNEL_DONE)
                    .setSmallIcon(R.drawable.notification)
                    .setContentTitle(fa ? "دانلود کامل شد" : "Download Complete")
                    .setContentText(shortSummary)
                    .setStyle(new NotificationCompat.BigTextStyle().bigText(fullDetails))
                    .setAutoCancel(true)
                    .setOngoing(false)
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT);

            PendingIntent openPi = buildOpenPendingIntent(appCtx, notifId * 10 + 1, actionUri, mime);
            if (openPi != null) {
                nb.setContentIntent(openPi);
                nb.addAction(0, fa ? "باز کردن" : "Open", openPi);
            }
            PendingIntent sharePi = buildSharePendingIntent(appCtx, notifId * 10 + 2, actionUri, mime, fileName);
            if (sharePi != null) {
                nb.addAction(0, fa ? "اشتراک‌گذاری" : "Share", sharePi);
            }
            nm.notify(notifId + 1, nb.build());
        } catch (Throwable ignore) {
        }
    }

    private static void downloadFormatAsync(Activity activity, BaseFragment fragment, int account, long dialogId, String url, String fmt, String title) {
        final boolean fa = SaragramStrings.isPersian();
        final Context appCtx = activity != null ? activity.getApplicationContext() : ApplicationLoader.applicationContext;
        if (appCtx == null) return;

        final NotificationManager nm = (NotificationManager) appCtx.getSystemService(Context.NOTIFICATION_SERVICE);
        ensureChannels(nm, fa);

        final int notifId = NEXT_NOTIF_ID.getAndAdd(2);
        final ActiveTask task = new ActiveTask();
        ACTIVE_TASKS.put(notifId, task);

        final String shortTitle = !TextUtils.isEmpty(title) ? (title.length() > 48 ? title.substring(0, 48).trim() + "…" : title) : "Saragram Media";
        final String startMsg = fa
                ? ("دانلود شروع شد (" + fmt + "). پیشرفت در نوار اعلان نمایش داده می‌شود.")
                : ("Download started (" + fmt + "). Track progress in notifications.");
        SaragramUi.showBulletinSafe(fragment, R.raw.info, startMsg);
        SaragramAccessibility.announce(startMsg);

        postProgressNotification(nm, appCtx, notifId, fa,
                shortTitle + " (" + fmt + ")",
                0, true,
                fa ? "در حال اتصال و آماده‌سازی فایل روی سرور..." : "Connecting and preparing media...");

        WeakReference<Activity> actRef = new WeakReference<>(activity);
        WeakReference<BaseFragment> fragRef = new WeakReference<>(fragment);

        DOWNLOAD_EXECUTOR.execute(() -> {
            File cacheFile = null;
            HttpURLConnection conn = null;
            try {
                String dlUrl = getSocialBaseUrl() + "/download?url=" + Uri.encode(url) + "&fmt=" + Uri.encode(fmt);
                conn = (HttpURLConnection) new URL(dlUrl).openConnection();
                task.connection = conn;
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(25000);
                conn.setReadTimeout(240000);
                conn.setRequestProperty("User-Agent", "Saragram/" + BuildConfig.SARAGRAM_VERSION);

                if (task.cancelled.get()) {
                    return;
                }

                int code = conn.getResponseCode();
                if (code != 200) {
                    String errBody = readAll(conn.getErrorStream());
                    String errMsg = fa ? "دانلود ناموفق بود (کد " + code + ")." : ("Download failed (HTTP " + code + ").");
                    try {
                        JSONObject ej = new JSONObject(errBody);
                        if (!TextUtils.isEmpty(ej.optString("error"))) errMsg = ej.optString("error");
                    } catch (Throwable ignore) {
                    }
                    postErrorNotification(nm, appCtx, notifId, fa, shortTitle, errMsg);
                    SaragramUi.showErrorBulletinSafe(fragRef.get(), errMsg);
                    SaragramAccessibility.announce(errMsg);
                    return;
                }

                long totalBytes = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N
                        ? conn.getContentLengthLong()
                        : conn.getContentLength();
                if (totalBytes <= 0) {
                    String estHdr = conn.getHeaderField("X-Estimated-Size");
                    if (!TextUtils.isEmpty(estHdr)) {
                        try {
                            totalBytes = Long.parseLong(estHdr.trim());
                        } catch (Throwable ignore) {
                        }
                    }
                }

                String ext = "mp3".equals(fmt) ? "mp3" : "mp4";
                String mime = "mp3".equals(fmt) ? "audio/mpeg" : "video/mp4";
                String lyricsToken = conn.getHeaderField("X-Lyrics-Token");
                boolean hasCoverArt = "1".equals(conn.getHeaderField("X-Has-Cover"));
                boolean hasEmbeddedLyrics = "1".equals(conn.getHeaderField("X-Has-Lyrics"));

                String origFileHdr = conn.getHeaderField("X-Original-Filename");
                String cleanBase = null;
                if (!TextUtils.isEmpty(origFileHdr)) {
                    try {
                        String decoded = java.net.URLDecoder.decode(origFileHdr.trim(), "UTF-8");
                        int dot = decoded.lastIndexOf('.');
                        if (dot > 0) {
                            decoded = decoded.substring(0, dot);
                        }
                        cleanBase = SaragramMediaSaver.sanitizeFileName(decoded);
                    } catch (Throwable ignore) {
                    }
                }
                if (TextUtils.isEmpty(cleanBase)) {
                    cleanBase = SaragramMediaSaver.sanitizeFileName(title);
                }
                if (cleanBase.length() > 105) {
                    cleanBase = cleanBase.substring(0, 105).trim();
                }
                String fileName = cleanBase + "." + ext;

                File cacheDir = FileLoader.getDirectory(FileLoader.MEDIA_DIR_CACHE);
                if (cacheDir == null || !cacheDir.exists()) cacheDir = appCtx.getCacheDir();
                cacheFile = new File(cacheDir, "sg_social_" + System.currentTimeMillis() + "." + ext);

                long downloaded = 0L;
                long lastUiUpdate = 0L;
                long speedWindowStart = SystemClock.elapsedRealtime();
                long speedWindowBytes = 0L;
                long currentSpeed = 0L;
                int lastAnnouncedMilestone = 0;

                try (InputStream in = new BufferedInputStream(conn.getInputStream());
                     FileOutputStream out = new FileOutputStream(cacheFile)) {
                    byte[] buf = new byte[32768];
                    int n;
                    while ((n = in.read(buf)) != -1) {
                        if (task.cancelled.get()) {
                            return;
                        }
                        out.write(buf, 0, n);
                        downloaded += n;
                        speedWindowBytes += n;

                        long now = SystemClock.elapsedRealtime();
                        long dt = now - speedWindowStart;
                        if (dt >= 700L) {
                            currentSpeed = (speedWindowBytes * 1000L) / Math.max(1L, dt);
                            speedWindowStart = now;
                            speedWindowBytes = 0L;
                        }
                        if (now - lastUiUpdate >= 450L) {
                            lastUiUpdate = now;
                            String spd = formatSpeed(currentSpeed);
                            if (totalBytes > 0) {
                                int pct = (int) Math.max(0L, Math.min(99L, (downloaded * 100L) / totalBytes));
                                String line = pct + "% • "
                                        + AndroidUtilities.formatFileSize(downloaded) + " / " + AndroidUtilities.formatFileSize(totalBytes)
                                        + (TextUtils.isEmpty(spd) ? "" : (" • " + spd));
                                postProgressNotification(nm, appCtx, notifId, fa, shortTitle + " (" + fmt + ")", pct, false, line);
                                if (pct >= 50 && lastAnnouncedMilestone < 50) {
                                    lastAnnouncedMilestone = 50;
                                }
                            } else {
                                String line = (fa ? "دریافت‌شده: " : "Downloaded: ")
                                        + AndroidUtilities.formatFileSize(downloaded)
                                        + (TextUtils.isEmpty(spd) ? "" : (" • " + spd));
                                postProgressNotification(nm, appCtx, notifId, fa, shortTitle + " (" + fmt + ")", 0, true, line);
                            }
                        }
                    }
                    out.flush();
                }

                if (task.cancelled.get()) {
                    return;
                }

                if (!cacheFile.exists() || cacheFile.length() < 512) {
                    String emptyErr = fa ? "فایل دانلودشده ناقص یا خالی بود." : "Downloaded file is empty.";
                    postErrorNotification(nm, appCtx, notifId, fa, shortTitle, emptyErr);
                    SaragramUi.showErrorBulletinSafe(fragRef.get(), emptyErr);
                    return;
                }

                postProgressNotification(nm, appCtx, notifId, fa, shortTitle + " (" + fmt + ")", 100, false,
                        fa ? "در حال ذخیره در پوشه Downloads/Saragram/Social..." : "Saving to Downloads/Saragram/Social...");

                Uri savedUri = SaragramMediaSaver.saveFileToSaragramDownloadsUri(
                        appCtx, cacheFile, fileName, mime, "Saragram/Social");
                boolean saved = savedUri != null;

                // Report #10: Save matching synced .lrc sidecar file next to downloaded music
                boolean savedLrcSidecar = false;
                String lrcFileName = cleanBase + ".lrc";
                if ("mp3".equals(fmt) && !TextUtils.isEmpty(lyricsToken) && !task.cancelled.get()) {
                    String lrcContent = fetchSyncedLyricsText(lyricsToken);
                    if (!TextUtils.isEmpty(lrcContent)) {
                        savedLrcSidecar = SaragramMediaSaver.saveTextToSubfolder(
                                appCtx, lrcFileName, lrcContent, "Saragram/Social");
                    }
                }

                Uri actionUri = savedUri != null ? savedUri : SaragramMediaSaver.getFileProviderUri(appCtx, cacheFile);
                String saveFolderLabel = !TextUtils.isEmpty(SaragramConfig.getCustomDownloadDirUri())
                        ? (fa ? "پوشه دانلود انتخابی شما" : "Your custom downloads folder")
                        : "Downloads/Saragram/Social";

                final long finalSize = cacheFile.length();
                postCompleteNotification(nm, appCtx, notifId, fa, fileName, saveFolderLabel, finalSize, actionUri, mime);
                SaragramA11yUltraTools.onFileDownloadCompleted(fileName, finalSize);

                String extraTagInfo = "";
                if ("mp3".equals(fmt)) {
                    StringBuilder extra = new StringBuilder();
                    if (hasCoverArt) {
                        extra.append(fa ? "\nتگ و کاور آلبوم: روی فایل ثبت شد" : "\nTags & Cover Art: Embedded");
                    }
                    if (hasEmbeddedLyrics || savedLrcSidecar) {
                        extra.append(fa
                                ? (savedLrcSidecar ? ("\nمتن هماهنگ آهنگ: داخل فایل + فایل " + lrcFileName) : "\nمتن هماهنگ آهنگ: داخل فایل ثبت شد")
                                : (savedLrcSidecar ? ("\nSynced Lyrics: Embedded + " + lrcFileName) : "\nSynced Lyrics: Embedded"));
                    }
                    extraTagInfo = extra.toString();
                }

                String doneAnnouncement = fa
                        ? ("دانلود " + fileName + " کامل شد و در " + saveFolderLabel + " ذخیره شد."
                           + (savedLrcSidecar ? " فایل متن هماهنگ ال آر سی نیز ذخیره شد." : ""))
                        : (fileName + " downloaded and saved to " + saveFolderLabel
                           + (savedLrcSidecar ? ". Synced LRC lyrics saved." : ""));
                AndroidUtilities.runOnUIThread(() -> SaragramAccessibility.announce(doneAnnouncement));

                final File finalCache = cacheFile;
                final String finalFileName = fileName;
                final String finalMime = mime;
                final Uri finalSavedUri = actionUri;
                final String finalExtraInfo = extraTagInfo;

                AndroidUtilities.runOnUIThread(() -> {
                    Activity a = actRef.get();
                    BaseFragment f = fragRef.get();
                    if (!SaragramUi.isActivityUsable(a)) {
                        return;
                    }
                    String msg = saved
                            ? (fa ? ("فایل با موفقیت ذخیره شد:\n" + finalFileName + "\nمسیر: " + saveFolderLabel + "\nحجم: " + AndroidUtilities.formatFileSize(finalSize) + finalExtraInfo)
                                : ("Saved successfully:\n" + finalFileName + "\nPath: " + saveFolderLabel + "\nSize: " + AndroidUtilities.formatFileSize(finalSize) + finalExtraInfo))
                            : (fa ? "فایل دریافت شد و آماده باز کردن یا اشتراک‌گذاری است." : "File downloaded and ready to open or share.");
                    AlertDialog.Builder b = new AlertDialog.Builder(a);
                    b.setTitle(fa ? "دانلود کامل شد" : "Download Complete");
                    b.setMessage(msg);
                    if (dialogId != 0) {
                        b.setPositiveButton(fa ? "ارسال در همین چت" : "Send in This Chat", (d, w) -> {
                            SendMessagesHelper.prepareSendingDocument(
                                    org.telegram.messenger.AccountInstance.getInstance(account),
                                    finalCache.getAbsolutePath(),
                                    finalCache.getAbsolutePath(),
                                    null,
                                    null,
                                    finalMime,
                                    dialogId,
                                    null, null, null, null, null,
                                    true, 0, null, null, false);
                            SaragramUi.showBulletinSafe(f, R.raw.contact_check, fa ? "در حال ارسال در چت..." : "Sending in chat...");
                        });
                    } else {
                        b.setPositiveButton(fa ? "باز کردن فایل" : "Open File", (d, w) ->
                                SaragramMediaSaver.openFile(a, finalSavedUri, finalCache, finalMime));
                    }
                    b.setNeutralButton(fa ? "اشتراک‌گذاری" : "Share", (d, w) ->
                            SaragramMediaSaver.shareFile(a, finalCache, finalMime));
                    b.setNegativeButton(SaragramStrings.get("ok"), null);
                    SaragramUi.showDialogSafe(a, f, b);
                });
            } catch (Throwable e) {
                if (task.cancelled.get()) {
                    if (cacheFile != null && cacheFile.exists()) {
                        try {
                            cacheFile.delete();
                        } catch (Throwable ignore) {
                        }
                    }
                    return;
                }
                String errMsg = fa
                        ? "خطا در دریافت فایل از سرور دانلودر. لطفاً اتصال اینترنت را بررسی و دوباره امتحان کنید."
                        : "Error downloading media from server.";
                postErrorNotification(nm, appCtx, notifId, fa, shortTitle, errMsg);
                SaragramUi.showErrorBulletinSafe(fragRef.get(), errMsg);
                SaragramAccessibility.announce(errMsg);
            } finally {
                ACTIVE_TASKS.remove(notifId);
                if (conn != null) {
                    try {
                        conn.disconnect();
                    } catch (Throwable ignore) {
                    }
                }
                if (task.cancelled.get() && cacheFile != null && cacheFile.exists()) {
                    try {
                        cacheFile.delete();
                    } catch (Throwable ignore) {
                    }
                }
            }
        });
    }

    private static String fetchSyncedLyricsText(String token) {
        if (TextUtils.isEmpty(token)) return "";
        HttpURLConnection lrcConn = null;
        try {
            lrcConn = (HttpURLConnection) new URL(getSocialBaseUrl() + "/lyrics/" + Uri.encode(token)).openConnection();
            lrcConn.setRequestMethod("GET");
            lrcConn.setConnectTimeout(10000);
            lrcConn.setReadTimeout(15000);
            lrcConn.setRequestProperty("User-Agent", "Saragram/" + BuildConfig.SARAGRAM_VERSION);
            if (lrcConn.getResponseCode() == 200) {
                return readAll(lrcConn.getInputStream()).trim();
            }
        } catch (Throwable ignore) {
        } finally {
            if (lrcConn != null) {
                try {
                    lrcConn.disconnect();
                } catch (Throwable ignore) {
                }
            }
        }
        return "";
    }

    private static String readAll(InputStream is) {
        if (is == null) return "";
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line).append('\n');
            return sb.toString();
        } catch (Throwable ignore) {
            return "";
        }
    }
}

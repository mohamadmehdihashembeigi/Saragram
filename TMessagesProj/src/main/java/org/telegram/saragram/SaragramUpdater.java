package org.telegram.saragram;

import android.app.Activity;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.text.TextUtils;

import androidx.core.content.FileProvider;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.BuildConfig;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.AlertDialog;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

public final class SaragramUpdater {

    public static final String REPO_URL = "https://github.com/mohamadmehdihashembeigi/Saragram";
    public static final String CHANNEL_URL = "https://t.me/avanet_team";
    private static final String LATEST_RELEASE_API = "https://api.github.com/repos/mohamadmehdihashembeigi/Saragram/releases/latest";
    private static final long AUTO_CHECK_INTERVAL_MS = 12L * 60L * 60L * 1000L;
    private static final int MAX_REDIRECTS = 5;

    private static final AtomicBoolean checkInFlight = new AtomicBoolean(false);
    private static final AtomicBoolean downloadInFlight = new AtomicBoolean(false);

    private SaragramUpdater() {
    }

    public static final class ReleaseInfo {
        public final String tagName;
        public final String releaseNotes;
        public final String apkName;
        public final String apkDownloadUrl;
        public final long apkSizeBytes;

        public ReleaseInfo(String tagName, String releaseNotes, String apkName, String apkDownloadUrl, long apkSizeBytes) {
            this.tagName = tagName;
            this.releaseNotes = releaseNotes;
            this.apkName = apkName;
            this.apkDownloadUrl = apkDownloadUrl;
            this.apkSizeBytes = apkSizeBytes;
        }
    }

    public static void checkForUpdates(Activity activity, boolean manual) {
        if (activity == null || activity.isFinishing()) {
            return;
        }
        if (!manual) {
            if (!SaragramConfig.isAutoCheckUpdatesEnabled()) {
                return;
            }
            long elapsed = System.currentTimeMillis() - SaragramConfig.getLastUpdateCheckTime();
            if (elapsed >= 0 && elapsed < AUTO_CHECK_INTERVAL_MS) {
                return;
            }
        }
        if (!checkInFlight.compareAndSet(false, true)) {
            return;
        }

        final AlertDialog[] checkingDialog = new AlertDialog[1];
        if (manual) {
            AndroidUtilities.runOnUIThread(() -> {
                if (activity.isFinishing()) {
                    return;
                }
                AlertDialog progress = new AlertDialog(activity, AlertDialog.ALERT_TYPE_SPINNER);
                progress.setMessage(SaragramStrings.get("update_checking"));
                progress.setCancelable(true);
                try {
                    progress.show();
                    checkingDialog[0] = progress;
                } catch (Exception e) {
                    FileLog.e(e);
                }
            });
        }

        Utilities.globalQueue.postRunnable(() -> {
            ReleaseInfo release = null;
            boolean networkError = false;
            try {
                release = fetchLatestRelease();
                SaragramConfig.setLastUpdateCheckTime(System.currentTimeMillis());
            } catch (Exception e) {
                networkError = true;
                FileLog.e("SaragramUpdater check failed", e);
            } finally {
                checkInFlight.set(false);
            }

            final ReleaseInfo finalRelease = release;
            final boolean finalError = networkError;
            AndroidUtilities.runOnUIThread(() -> {
                dismissSafely(checkingDialog[0]);
                if (activity.isFinishing()) {
                    return;
                }
                if (finalError) {
                    if (manual) {
                        showSimpleDialog(activity, SaragramStrings.get("settings_title"), SaragramStrings.get("update_check_failed"));
                    }
                    return;
                }
                if (finalRelease == null || !isNewerVersion(finalRelease.tagName, BuildConfig.SARAGRAM_VERSION)) {
                    if (manual) {
                        showSimpleDialog(activity, SaragramStrings.get("settings_title"), SaragramStrings.get("update_up_to_date"));
                    }
                    return;
                }
                boolean mandatory = SaragramPanelClient.isForceUpdateRequiredFor(finalRelease.tagName);
                if (!manual && !mandatory && finalRelease.tagName.equalsIgnoreCase(SaragramConfig.getSkippedUpdateTag())) {
                    return;
                }
                showUpdateDialog(activity, finalRelease, manual, mandatory);
            });
        });
    }

    private static ReleaseInfo fetchLatestRelease() throws Exception {
        HttpURLConnection conn = openSafeConnection(LATEST_RELEASE_API, "application/vnd.github+json");
        try {
            int code = conn.getResponseCode();
            if (code == 404) {
                return null;
            }
            if (code < 200 || code >= 300) {
                throw new IllegalStateException("GitHub API HTTP " + code);
            }
            String body = readStreamUtf8(conn.getInputStream());
            JSONObject json = new JSONObject(body);
            if (json.optBoolean("draft", false)) {
                return null;
            }
            String tag = json.optString("tag_name", "").trim();
            if (TextUtils.isEmpty(tag)) {
                return null;
            }
            String notes = json.optString("body", "").trim();
            JSONArray assets = json.optJSONArray("assets");
            if (assets == null || assets.length() == 0) {
                return null;
            }

            JSONObject bestAsset = selectBestApkAsset(assets);
            if (bestAsset == null) {
                return null;
            }
            String apkName = bestAsset.optString("name", "Saragram.apk");
            String url = bestAsset.optString("browser_download_url", "");
            long size = bestAsset.optLong("size", 0L);
            if (!isTrustedDownloadUrl(url)) {
                return null;
            }
            return new ReleaseInfo(tag, notes, apkName, url, size);
        } finally {
            conn.disconnect();
        }
    }

    private static List<String> getPreferredAbiOrder() {
        List<String> order = new ArrayList<>();
        try {
            Context ctx = ApplicationLoader.applicationContext;
            if (ctx != null && ctx.getApplicationInfo() != null && ctx.getApplicationInfo().nativeLibraryDir != null) {
                String libDir = ctx.getApplicationInfo().nativeLibraryDir.toLowerCase(Locale.US);
                if (libDir.contains("arm64")) {
                    order.add("arm64-v8a");
                } else if (libDir.contains("arm")) {
                    order.add("armeabi-v7a");
                } else if (libDir.contains("x86_64")) {
                    order.add("x86_64");
                } else if (libDir.contains("x86")) {
                    order.add("x86");
                }
            }
        } catch (Throwable ignore) {
        }
        String[] supportedAbis = Build.SUPPORTED_ABIS;
        if (supportedAbis != null) {
            for (String rawAbi : supportedAbis) {
                if (!TextUtils.isEmpty(rawAbi)) {
                    String lower = rawAbi.toLowerCase(Locale.US);
                    if (!order.contains(lower)) {
                        order.add(lower);
                    }
                }
            }
        }
        return order;
    }

    private static JSONObject selectBestApkAsset(JSONArray assets) {
        List<String> preferredAbis = getPreferredAbiOrder();
        for (String abi : preferredAbis) {
            String dashSuffix = "-" + abi + ".apk";
            String underSuffix = "_" + abi + ".apk";
            for (int i = 0; i < assets.length(); i++) {
                JSONObject asset = assets.optJSONObject(i);
                if (asset == null) {
                    continue;
                }
                String name = asset.optString("name", "").toLowerCase(Locale.US);
                String url = asset.optString("browser_download_url", "");
                if (!name.endsWith(".apk") || !isTrustedDownloadUrl(url)) {
                    continue;
                }
                if (name.endsWith(dashSuffix) || name.endsWith(underSuffix)) {
                    return asset;
                }
            }
        }

        JSONObject universalMatch = null;
        JSONObject fallbackApk = null;
        for (int i = 0; i < assets.length(); i++) {
            JSONObject asset = assets.optJSONObject(i);
            if (asset == null) {
                continue;
            }
            String name = asset.optString("name", "").toLowerCase(Locale.US);
            String url = asset.optString("browser_download_url", "");
            if (!name.endsWith(".apk") || !isTrustedDownloadUrl(url)) {
                continue;
            }
            if (fallbackApk == null) {
                fallbackApk = asset;
            }
            if (name.contains("universal") || (!name.contains("arm64") && !name.contains("armeabi") && !name.contains("x86"))) {
                universalMatch = asset;
            }
        }
        return universalMatch != null ? universalMatch : fallbackApk;
    }

    public static boolean isNewerVersion(String remoteTag, String localVersion) {
        int[] remote = parseVersionParts(remoteTag);
        int[] local = parseVersionParts(localVersion);
        int len = Math.max(remote.length, local.length);
        for (int i = 0; i < len; i++) {
            int r = i < remote.length ? remote[i] : 0;
            int l = i < local.length ? local[i] : 0;
            if (r != l) {
                return r > l;
            }
        }
        return false;
    }

    private static int[] parseVersionParts(String version) {
        if (TextUtils.isEmpty(version)) {
            return new int[]{0, 0, 0};
        }
        String clean = version.trim();
        if (clean.startsWith("v") || clean.startsWith("V")) {
            clean = clean.substring(1);
        }
        int dash = clean.indexOf('-');
        if (dash >= 0) {
            clean = clean.substring(0, dash);
        }
        String[] parts = clean.split("\\.");
        int[] nums = new int[Math.max(3, parts.length)];
        for (int i = 0; i < parts.length; i++) {
            try {
                nums[i] = Integer.parseInt(parts[i].replaceAll("[^0-9]", ""));
            } catch (Exception ignore) {
                nums[i] = 0;
            }
        }
        return nums;
    }

    public static void showMandatoryUpdateDialog(Activity activity, String version, String notes, String fallbackUrl, Runnable onDismiss) {
        if (activity == null || activity.isFinishing()) {
            if (onDismiss != null) onDismiss.run();
            return;
        }
        String tag = TextUtils.isEmpty(version) ? "" : (version.startsWith("v") ? version : "v" + version);
        String body = TextUtils.isEmpty(notes) ? SaragramStrings.get("update_no_notes") : notes;
        AlertDialog.Builder builder = new AlertDialog.Builder(activity);
        builder.setTitle(SaragramStrings.format("update_available_title_fmt", tag));
        builder.setView(SaragramChangelogHelper.buildStructuredListViewFromText(activity, body));
        builder.setPositiveButton(SaragramStrings.get("update_download_install"), (d, w) -> {
            if (onDismiss != null) onDismiss.run();
            checkForUpdates(activity, true);
        });
        if (!TextUtils.isEmpty(fallbackUrl)) {
            builder.setNeutralButton(SaragramStrings.isPersian() ? "دانلود از مرورگر" : "Download in browser", (d, w) -> {
                if (onDismiss != null) onDismiss.run();
                org.telegram.messenger.browser.Browser.openUrl(activity, fallbackUrl);
            });
        }
        try {
            AlertDialog dialog = builder.create();
            dialog.setCancelable(false);
            dialog.setCanceledOnTouchOutside(false);
            dialog.setOnDismissListener(d -> {
                if (onDismiss != null) onDismiss.run();
            });
            dialog.show();
        } catch (Exception e) {
            if (onDismiss != null) onDismiss.run();
            FileLog.e(e);
        }
    }

    private static void showUpdateDialog(Activity activity, ReleaseInfo info, boolean manual, boolean mandatory) {
        StringBuilder msg = new StringBuilder();
        if (info.apkSizeBytes > 0) {
            msg.append(SaragramStrings.format("update_size_fmt", AndroidUtilities.formatFileSize(info.apkSizeBytes)));
            msg.append("\n\n");
        }
        if (!TextUtils.isEmpty(info.releaseNotes)) {
            String notes = info.releaseNotes;
            if (notes.length() > 2400) {
                notes = notes.substring(0, 2400);
            }
            msg.append(notes);
        } else {
            msg.append(SaragramStrings.get("update_no_notes"));
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(activity);
        builder.setTitle(SaragramStrings.format("update_available_title_fmt", info.tagName));
        builder.setView(SaragramChangelogHelper.buildStructuredListViewFromText(activity, msg.toString()));
        builder.setPositiveButton(SaragramStrings.get("update_download_install"), (d, w) -> startDownloadAndInstall(activity, info));
        if (!mandatory) {
            builder.setNegativeButton(SaragramStrings.get("update_later"), null);
            if (!manual) {
                builder.setNeutralButton(SaragramStrings.get("update_skip"), (d, w) -> SaragramConfig.setSkippedUpdateTag(info.tagName));
            }
        }
        try {
            AlertDialog dialog = builder.create();
            if (mandatory) {
                dialog.setCancelable(false);
                dialog.setCanceledOnTouchOutside(false);
            }
            dialog.show();
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    private static void startDownloadAndInstall(Activity activity, ReleaseInfo info) {
        if (activity == null || activity.isFinishing()) {
            return;
        }
        if (ApplicationLoader.applicationLoaderInstance != null
                && !ApplicationLoader.applicationLoaderInstance.checkApkInstallPermissions(activity)) {
            return;
        }
        if (!downloadInFlight.compareAndSet(false, true)) {
            return;
        }

        final AtomicBoolean cancelled = new AtomicBoolean(false);
        AlertDialog.Builder builder = new AlertDialog.Builder(activity);
        builder.setTitle(SaragramStrings.get("update_downloading_title"));
        builder.setMessage(SaragramStrings.format("update_downloading_unknown_fmt", AndroidUtilities.formatFileSize(0)));
        builder.setNegativeButton(SaragramStrings.get("cancel"), (d, w) -> cancelled.set(true));
        final AlertDialog progressDialog = builder.create();
        progressDialog.setCancelable(false);
        try {
            progressDialog.show();
        } catch (Exception e) {
            FileLog.e(e);
        }

        Utilities.globalQueue.postRunnable(() -> {
            File targetFile = null;
            boolean success = false;
            String failReason = null;
            try {
                // Prefer Telegram's own cache directory (exposed in provider_paths.xml & trusted by OEM PackageInstallers),
                // falling back to <files-dir>/cache/saragram_updates.
                File baseCache = FileLoader.getDirectory(FileLoader.MEDIA_DIR_CACHE);
                File updatesDir = (baseCache != null && baseCache.exists())
                        ? new File(baseCache, "saragram_updates")
                        : new File(new File(activity.getFilesDir(), "cache"), "saragram_updates");
                if (!updatesDir.exists() && !updatesDir.mkdirs()) {
                    updatesDir = new File(new File(activity.getFilesDir(), "cache"), "saragram_updates");
                    if (!updatesDir.exists() && !updatesDir.mkdirs()) {
                        throw new IllegalStateException("Cannot create updates directory");
                    }
                }
                cleanupOldApks(updatesDir);

                String safeName = info.apkName.replaceAll("[^a-zA-Z0-9._-]", "_");
                if (!safeName.endsWith(".apk")) {
                    safeName = "Saragram-update.apk";
                }
                File tempFile = new File(updatesDir, safeName + ".part");
                targetFile = new File(updatesDir, safeName);

                long expectedTotal = info.apkSizeBytes > 0 ? info.apkSizeBytes : -1L;
                long downloaded = 0L;
                long lastUiUpdate = 0L;
                byte[] buffer = new byte[32768];
                final int maxAttempts = 4;

                for (int attempt = 1; attempt <= maxAttempts && !cancelled.get(); attempt++) {
                    HttpURLConnection conn = null;
                    try {
                        long resumeOffset = (tempFile.exists() && tempFile.length() > 0 && downloaded > 0) ? tempFile.length() : 0L;
                        conn = openSafeConnection(info.apkDownloadUrl, "application/octet-stream", resumeOffset);
                        int code = conn.getResponseCode();
                        boolean append = (resumeOffset > 0 && code == HttpURLConnection.HTTP_PARTIAL);
                        if (!append) {
                            if (code < 200 || code >= 300) {
                                throw new IllegalStateException("APK download HTTP " + code);
                            }
                            downloaded = 0L;
                            long cl = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N
                                    ? conn.getContentLengthLong()
                                    : conn.getContentLength();
                            if (cl > 0) {
                                expectedTotal = cl;
                            }
                        } else {
                            downloaded = resumeOffset;
                        }

                        try (InputStream in = new BufferedInputStream(conn.getInputStream());
                             FileOutputStream out = new FileOutputStream(tempFile, append)) {
                            int read;
                            while ((read = in.read(buffer)) != -1) {
                                if (cancelled.get()) {
                                    break;
                                }
                                out.write(buffer, 0, read);
                                downloaded += read;
                                long now = System.currentTimeMillis();
                                if (now - lastUiUpdate >= 350) {
                                    lastUiUpdate = now;
                                    final long dl = downloaded;
                                    final long tot = expectedTotal;
                                    AndroidUtilities.runOnUIThread(() -> {
                                        if (!activity.isFinishing() && progressDialog.isShowing()) {
                                            if (tot > 0) {
                                                int pct = (int) Math.min(100, (dl * 100L) / tot);
                                                progressDialog.setMessage(SaragramStrings.format(
                                                        "update_downloading_progress_fmt",
                                                        pct,
                                                        AndroidUtilities.formatFileSize(dl),
                                                        AndroidUtilities.formatFileSize(tot)
                                                ));
                                            } else {
                                                progressDialog.setMessage(SaragramStrings.format(
                                                        "update_downloading_unknown_fmt",
                                                        AndroidUtilities.formatFileSize(dl)
                                                ));
                                            }
                                        }
                                    });
                                }
                            }
                            out.flush();
                        }

                        if (cancelled.get()) {
                            break;
                        }
                        if (expectedTotal > 0 && downloaded < expectedTotal) {
                            // Mid-stream TCP drop: retry via HTTP Range resume!
                            if (attempt < maxAttempts) {
                                continue;
                            }
                            throw new IllegalStateException("Incomplete APK download: " + downloaded + " / " + expectedTotal);
                        }
                        break;
                    } catch (Exception attemptErr) {
                        if (attempt >= maxAttempts || cancelled.get()) {
                            throw attemptErr;
                        }
                        try {
                            Thread.sleep(900L);
                        } catch (InterruptedException ignore) {
                        }
                    } finally {
                        if (conn != null) {
                            conn.disconnect();
                        }
                    }
                }

                if (!cancelled.get()) {
                    if (expectedTotal > 0 && tempFile.length() != expectedTotal) {
                        tempFile.delete();
                        throw new IllegalStateException("APK size mismatch: " + tempFile.length() + " vs " + expectedTotal);
                    }
                    if (!isValidApkFile(activity.getApplicationContext(), tempFile)) {
                        tempFile.delete();
                        failReason = SaragramStrings.isPersian()
                                ? "فایل دانلودشده ناقص یا آسیب‌دیده بود (احتمالاً به دلیل قطع شدن اینترنت). لطفاً دوباره امتحان کنید یا فایل را از کانال دانلود کنید."
                                : "Downloaded APK was incomplete or corrupted. Please retry or download from the browser.";
                        throw new IllegalStateException("Invalid downloaded APK package");
                    }
                    if (targetFile.exists()) {
                        targetFile.delete();
                    }
                    if (!tempFile.renameTo(targetFile)) {
                        throw new IllegalStateException("Failed to rename downloaded APK");
                    }
                    success = true;
                } else {
                    tempFile.delete();
                }
            } catch (Exception e) {
                FileLog.e("SaragramUpdater download failed", e);
            } finally {
                downloadInFlight.set(false);
            }

            final boolean finalSuccess = success;
            final File finalApk = targetFile;
            final String finalReason = failReason;
            AndroidUtilities.runOnUIThread(() -> {
                dismissSafely(progressDialog);
                if (activity.isFinishing() || cancelled.get()) {
                    return;
                }
                if (!finalSuccess || finalApk == null || !finalApk.exists()) {
                    showSimpleDialog(activity, SaragramStrings.get("settings_title"),
                            !TextUtils.isEmpty(finalReason) ? finalReason : SaragramStrings.get("update_download_failed"));
                    return;
                }
                launchApkInstaller(activity, finalApk);
            });
        });
    }

    private static boolean isValidApkFile(Context context, File file) {
        if (file == null || !file.exists() || file.length() < 1024 * 1024) {
            return false;
        }
        try (FileInputStream fis = new FileInputStream(file)) {
            byte[] magic = new byte[4];
            if (fis.read(magic) != 4 || magic[0] != 0x50 || magic[1] != 0x4B || magic[2] != 0x03 || magic[3] != 0x04) {
                return false;
            }
        } catch (Throwable ignore) {
            return false;
        }
        try {
            if (context != null) {
                PackageManager pm = context.getPackageManager();
                if (pm != null) {
                    PackageInfo pi = pm.getPackageArchiveInfo(file.getAbsolutePath(), 0);
                    if (pi == null || TextUtils.isEmpty(pi.packageName)) {
                        return false;
                    }
                    String expectedPkg = ApplicationLoader.getApplicationId();
                    if (!TextUtils.isEmpty(expectedPkg) && !expectedPkg.equals(pi.packageName)) {
                        return false;
                    }
                }
            }
        } catch (Throwable ignore) {
            return false;
        }
        return true;
    }

    private static void launchApkInstaller(Activity activity, File apkFile) {
        try {
            // Match Telegram's official openApkInstall flow: NO FLAG_ACTIVITY_NEW_TASK,
            // explicit ClipData grant + startActivityForResult(intent, 500) so MIUI/HyperOS/OneUI/Android 14+
            // PackageInstaller reliably verifies originating caller UID.
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            Uri uri;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                uri = FileProvider.getUriForFile(activity, ApplicationLoader.getApplicationId() + ".provider", apkFile);
                intent.setClipData(ClipData.newRawUri(null, uri));
            } else {
                uri = Uri.fromFile(apkFile);
            }
            intent.setDataAndType(uri, "application/vnd.android.package-archive");
            activity.startActivityForResult(intent, 500);
        } catch (Exception e) {
            FileLog.e("SaragramUpdater install launch failed", e);
            boolean savedFallback = SaragramMediaSaver.saveFileToSaragramDownloads(
                    activity.getApplicationContext(), apkFile, apkFile.getName(), "application/vnd.android.package-archive", "Saragram");
            String msg = savedFallback
                    ? (SaragramStrings.isPersian()
                        ? ("باز کردن خودکار نصب‌کننده روی این گوشی با خطا مواجه شد، اما فایل نصبی سالم در پوشه Downloads/Saragram/" + apkFile.getName() + " ذخیره شد. می‌توانید مستقیم از فایل‌منیجر نصبش کنید.")
                        : ("Could not open installer directly, but the verified APK was saved to Downloads/Saragram/" + apkFile.getName() + "."))
                    : SaragramStrings.get("update_install_error");
            showSimpleDialog(activity, SaragramStrings.get("settings_title"), msg);
        }
    }

    private static HttpURLConnection openSafeConnection(String rawUrl, String accept) throws Exception {
        return openSafeConnection(rawUrl, accept, 0L);
    }

    private static HttpURLConnection openSafeConnection(String rawUrl, String accept, long rangeStart) throws Exception {
        String currentUrl = rawUrl;
        for (int redirect = 0; redirect <= MAX_REDIRECTS; redirect++) {
            if (!isTrustedDownloadUrl(currentUrl)) {
                throw new SecurityException("Untrusted update host: " + currentUrl);
            }
            URL url = new URL(currentUrl);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setInstanceFollowRedirects(false);
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(35000);
            conn.setRequestProperty("Accept", accept);
            conn.setRequestProperty("User-Agent", "Saragram/" + BuildConfig.SARAGRAM_VERSION);
            if (rangeStart > 0L) {
                conn.setRequestProperty("Range", "bytes=" + rangeStart + "-");
            }

            int code = conn.getResponseCode();
            if (code == HttpURLConnection.HTTP_MOVED_PERM
                    || code == HttpURLConnection.HTTP_MOVED_TEMP
                    || code == HttpURLConnection.HTTP_SEE_OTHER
                    || code == 307
                    || code == 308) {
                String location = conn.getHeaderField("Location");
                conn.disconnect();
                if (TextUtils.isEmpty(location)) {
                    throw new IllegalStateException("Redirect without Location header");
                }
                currentUrl = new URL(url, location).toString();
                continue;
            }
            return conn;
        }
        throw new IllegalStateException("Too many redirects");
    }

    private static boolean isTrustedDownloadUrl(String rawUrl) {
        if (TextUtils.isEmpty(rawUrl)) {
            return false;
        }
        try {
            URL url = new URL(rawUrl);
            if (!"https".equalsIgnoreCase(url.getProtocol())) {
                return false;
            }
            String host = url.getHost();
            if (TextUtils.isEmpty(host)) {
                return false;
            }
            String lower = host.toLowerCase(Locale.US);
            return lower.equals("api.github.com")
                    || lower.equals("github.com")
                    || lower.endsWith(".githubusercontent.com");
        } catch (Exception e) {
            return false;
        }
    }

    private static void cleanupOldApks(File dir) {
        File[] files = dir.listFiles();
        if (files == null) {
            return;
        }
        for (File f : files) {
            if (f.isFile()) {
                f.delete();
            }
        }
    }

    private static String readStreamUtf8(InputStream input) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int len;
        while ((len = input.read(buf)) != -1) {
            out.write(buf, 0, len);
        }
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }

    private static void showSimpleDialog(Activity activity, String title, String message) {
        try {
            new AlertDialog.Builder(activity)
                    .setTitle(title)
                    .setMessage(message)
                    .setPositiveButton(SaragramStrings.get("ok"), null)
                    .show();
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    private static void dismissSafely(AlertDialog dialog) {
        if (dialog != null) {
            try {
                if (dialog.isShowing()) {
                    dialog.dismiss();
                }
            } catch (Exception ignore) {
            }
        }
    }
}

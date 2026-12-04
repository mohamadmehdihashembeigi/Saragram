package org.telegram.saragram;

import android.content.SharedPreferences;
import android.net.Uri;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BuildConfig;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.utils.proxy.ProxySettings;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class SaragramProxyManager {

    public interface StatusListener {
        void onStatusChanged(String statusMessage, boolean finished, boolean connected);
    }

    // Verified frequently-updated MTProto repositories (fetched across multiple independent CDN mirrors).
    private static final String[][] GITHUB_PROXY_FEEDS = {
            {"0xRadikal/Free-Telegram-Proxy", "main", "top50.txt"},
            {"SoliSpirit/mtproto", "master", "verified.txt"},
            {"ALIILAPRO/MTProtoProxy", "main", "mtproto.txt"},
            {"Argh94/Proxy-List", "main", "MTProto.txt"},
            {"kort0881/telegram-proxy-collector", "main", "proxy_all_mtproto.txt"},
            {"tgmtproxy/telegram-mtproto-proxy-list", "main", "proxies.txt"},
            {"0xRadikal/Free-Telegram-Proxy", "main", "top100.txt"},
            {"SoliSpirit/mtproto", "master", "all_proxies.txt"}
    };

    private static final String[] CDN_MIRRORS = {
            "https://cdn.jsdelivr.net/gh/%s@%s/%s",
            "https://fastly.jsdelivr.net/gh/%s@%s/%s",
            "https://gcore.jsdelivr.net/gh/%s@%s/%s",
            "https://raw.githubusercontent.com/%s/%s/%s"
    };

    private static final Pattern PROXY_LINK_PATTERN = Pattern.compile(
            "(?:tg://proxy|https?://t\\.me/proxy|https?://telegram\\.me/proxy)\\?[^\\s\"'<>]+",
            Pattern.CASE_INSENSITIVE
    );

    private static final int MAX_CANDIDATES_TO_PING = 36;
    private static final int MAX_SAVED_HEALTHY = 10;
    private static final long MAX_ACCEPTABLE_PING_MS = 4500L;
    private static final long PING_TIMEOUT_MS = 6500L;
    private static final long SMART_WATCHDOG_DELAY_MS = 7500L;
    private static final long ALWAYS_WATCHDOG_DELAY_MS = 5000L;
    private static final long AUTO_RETRY_COOLDOWN_MS = 90_000L;

    private static final AtomicBoolean scanInProgress = new AtomicBoolean(false);
    private static volatile long lastAutoScanTime = 0L;
    private static volatile String lastStatusText = "";
    private static volatile long lastConnectedPingMs = -1L;

    private static final Runnable watchdogRunnable = () -> {
        int mode = SaragramConfig.getProxyMode();
        if (mode == SaragramConfig.PROXY_MODE_OFF) {
            return;
        }
        int account = UserConfig.selectedAccount;
        int state = ConnectionsManager.getInstance(account).getConnectionState();
        if (state == ConnectionsManager.ConnectionStateConnected
                || state == ConnectionsManager.ConnectionStateUpdating
                || state == ConnectionsManager.ConnectionStateWaitingForNetwork) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastAutoScanTime < AUTO_RETRY_COOLDOWN_MS) {
            return;
        }
        findAndConnectBestProxy(account, false, null);
    };

    private SaragramProxyManager() {
    }

    public static boolean isScanning() {
        return scanInProgress.get();
    }

    public static String getCurrentSummary() {
        if (scanInProgress.get()) {
            return !TextUtils.isEmpty(lastStatusText) ? lastStatusText : SaragramStrings.get("proxy_status_searching");
        }
        int mode = SaragramConfig.getProxyMode();
        if (mode == SaragramConfig.PROXY_MODE_OFF) {
            return SaragramStrings.get("proxy_mode_off");
        }
        SharedPreferences prefs = MessagesController.getGlobalMainSettings();
        boolean enabled = prefs.getBoolean("proxy_enabled", false);
        SharedConfig.loadProxyList();
        if (enabled && SharedConfig.currentProxy != null) {
            long ping = SharedConfig.currentProxy.ping > 0 ? SharedConfig.currentProxy.ping : lastConnectedPingMs;
            if (ping > 0) {
                return SaragramStrings.format("proxy_status_connected_ping_fmt", (int) ping);
            }
            return SaragramStrings.get("proxy_status_connected");
        }
        return mode == SaragramConfig.PROXY_MODE_SMART
                ? SaragramStrings.get("proxy_mode_smart")
                : SaragramStrings.get("proxy_mode_always");
    }

    public static void onConnectionStateChanged(int state, int account) {
        if (account != UserConfig.selectedAccount) {
            return;
        }
        int mode = SaragramConfig.getProxyMode();
        if (mode == SaragramConfig.PROXY_MODE_OFF) {
            AndroidUtilities.cancelRunOnUIThread(watchdogRunnable);
            return;
        }
        if (state == ConnectionsManager.ConnectionStateConnected || state == ConnectionsManager.ConnectionStateUpdating) {
            AndroidUtilities.cancelRunOnUIThread(watchdogRunnable);
            return;
        }
        if (state == ConnectionsManager.ConnectionStateWaitingForNetwork) {
            AndroidUtilities.cancelRunOnUIThread(watchdogRunnable);
            return;
        }
        if (state == ConnectionsManager.ConnectionStateConnecting || state == ConnectionsManager.ConnectionStateConnectingToProxy) {
            AndroidUtilities.cancelRunOnUIThread(watchdogRunnable);
            long delay = mode == SaragramConfig.PROXY_MODE_ALWAYS ? ALWAYS_WATCHDOG_DELAY_MS : SMART_WATCHDOG_DELAY_MS;
            AndroidUtilities.runOnUIThread(watchdogRunnable, delay);
        }
    }

    public static void onAppResume(int account) {
        int mode = SaragramConfig.getProxyMode();
        if (mode == SaragramConfig.PROXY_MODE_OFF) {
            return;
        }
        int state = ConnectionsManager.getInstance(account).getConnectionState();
        if (mode == SaragramConfig.PROXY_MODE_ALWAYS) {
            SharedPreferences prefs = MessagesController.getGlobalMainSettings();
            boolean enabled = prefs.getBoolean("proxy_enabled", false);
            SharedConfig.loadProxyList();
            if (!enabled || SharedConfig.currentProxy == null) {
                if (System.currentTimeMillis() - lastAutoScanTime >= AUTO_RETRY_COOLDOWN_MS) {
                    findAndConnectBestProxy(account, false, null);
                }
                return;
            }
        }
        onConnectionStateChanged(state, account);
    }

    public static void disableProxy() {
        AndroidUtilities.cancelRunOnUIThread(watchdogRunnable);
        SharedPreferences prefs = MessagesController.getGlobalMainSettings();
        prefs.edit().putBoolean("proxy_enabled", false).apply();
        ConnectionsManager.setProxySettings(false, ProxySettings.EMPTY);
        lastConnectedPingMs = -1L;
        lastStatusText = SaragramStrings.get("proxy_mode_off");
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.proxySettingsChanged);
    }

    public static void findAndConnectBestProxy(int account, boolean manual, StatusListener listener) {
        if (!scanInProgress.compareAndSet(false, true)) {
            if (listener != null) {
                notifyListener(listener, lastStatusText, false, false);
            }
            return;
        }
        if (!manual) {
            lastAutoScanTime = System.currentTimeMillis();
        }

        lastStatusText = SaragramStrings.get("proxy_status_fetching");
        notifyListener(listener, lastStatusText, false, false);

        // Snapshot already-saved MTProto proxies on the caller thread before hopping to globalQueue.
        final List<ProxySettings> savedFallback = new ArrayList<>();
        try {
            SharedConfig.loadProxyList();
            for (SharedConfig.ProxyInfo existing : new ArrayList<>(SharedConfig.proxyList)) {
                if (existing != null && existing.settings.getType() == ProxySettings.Type.MTPROTO && existing.settings.isValid()) {
                    savedFallback.add(existing.settings);
                }
            }
        } catch (Exception ignore) {
        }

        Utilities.globalQueue.postRunnable(() -> {
            List<ProxySettings> candidates = fetchCandidates();
            if (candidates.isEmpty() && !savedFallback.isEmpty()) {
                candidates.addAll(savedFallback);
            }

            if (candidates.isEmpty()) {
                scanInProgress.set(false);
                lastStatusText = SaragramStrings.get("proxy_status_fetch_failed");
                notifyListener(listener, lastStatusText, true, false);
                return;
            }

            List<ProxySettings> toTest = selectCandidatesForPing(candidates, MAX_CANDIDATES_TO_PING);
            lastStatusText = SaragramStrings.format("proxy_status_testing_fmt", toTest.size());
            notifyListener(listener, lastStatusText, false, false);

            AndroidUtilities.runOnUIThread(() -> pingAndApplyBest(account, toTest, manual, listener));
        });
    }

    private static List<ProxySettings> fetchCandidates() {
        Map<String, ProxySettings> unique = new LinkedHashMap<>();

        String customUrl = SaragramConfig.getCustomProxySourceUrl();
        if (!TextUtils.isEmpty(customUrl) && (customUrl.startsWith("https://") || customUrl.startsWith("http://"))) {
            String body = downloadText(customUrl);
            if (!TextUtils.isEmpty(body)) {
                parseProxiesInto(body, unique);
            }
        }

        int workingFeeds = 0;
        for (String[] feed : GITHUB_PROXY_FEEDS) {
            if (workingFeeds >= 3 && unique.size() >= 120) {
                break;
            }
            String body = fetchFeedWithMirrors(feed[0], feed[1], feed[2]);
            if (!TextUtils.isEmpty(body)) {
                int before = unique.size();
                parseProxiesInto(body, unique);
                if (unique.size() > before) {
                    workingFeeds++;
                }
            }
        }

        return new ArrayList<>(unique.values());
    }

    private static String fetchFeedWithMirrors(String repo, String branch, String file) {
        for (String mirror : CDN_MIRRORS) {
            String url = String.format(Locale.US, mirror, repo, branch, file);
            String body = downloadText(url);
            if (!TextUtils.isEmpty(body)) {
                return body;
            }
        }
        return null;
    }

    private static String downloadText(String rawUrl) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(rawUrl);
            conn = (HttpURLConnection) url.openConnection();
            conn.setInstanceFollowRedirects(true);
            conn.setConnectTimeout(6000);
            conn.setReadTimeout(7000);
            conn.setRequestProperty("User-Agent", "Saragram/" + BuildConfig.SARAGRAM_VERSION);
            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) {
                return null;
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int total = 0;
            try (InputStream in = conn.getInputStream()) {
                int n;
                while ((n = in.read(buf)) != -1) {
                    out.write(buf, 0, n);
                    total += n;
                    if (total > 512 * 1024) {
                        break;
                    }
                }
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return null;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    public static void parseProxiesInto(String rawText, Map<String, ProxySettings> out) {
        if (TextUtils.isEmpty(rawText)) {
            return;
        }
        Matcher m = PROXY_LINK_PATTERN.matcher(rawText);
        while (m.find()) {
            try {
                String link = m.group().trim();
                ProxySettings parsed = ProxySettings.fromUri(Uri.parse(link));
                if (parsed != null && parsed.getType() == ProxySettings.Type.MTPROTO) {
                    addIfValidMtproto(parsed.getAddress(), String.valueOf(parsed.getPort()), parsed.getSecret(), out);
                    continue;
                }
                int q = link.indexOf('?');
                if (q >= 0) {
                    Uri uri = Uri.parse("https://t.me/proxy" + link.substring(q));
                    String server = uri.getQueryParameter("server");
                    if (TextUtils.isEmpty(server)) {
                        server = uri.getQueryParameter("host");
                    }
                    String portStr = uri.getQueryParameter("port");
                    String secret = uri.getQueryParameter("secret");
                    addIfValidMtproto(server, portStr, secret, out);
                }
            } catch (Exception ignore) {
            }
        }

        String trimmed = rawText.trim();
        if (trimmed.startsWith("[") || trimmed.startsWith("{")) {
            try {
                JSONArray array = null;
                if (trimmed.startsWith("[")) {
                    array = new JSONArray(trimmed);
                } else {
                    JSONObject obj = new JSONObject(trimmed);
                    if (obj.has("proxies")) {
                        array = obj.optJSONArray("proxies");
                    } else if (obj.has("data")) {
                        array = obj.optJSONArray("data");
                    }
                }
                if (array != null) {
                    for (int i = 0; i < array.length(); i++) {
                        JSONObject item = array.optJSONObject(i);
                        if (item == null) {
                            continue;
                        }
                        String server = item.optString("server", item.optString("host", item.optString("ip", "")));
                        String portStr = item.optString("port", "");
                        String secret = item.optString("secret", "");
                        addIfValidMtproto(server, portStr, secret, out);
                    }
                }
            } catch (Exception ignore) {
            }
        }
    }

    private static void addIfValidMtproto(String server, String portStr, String secret, Map<String, ProxySettings> out) {
        if (TextUtils.isEmpty(server) || TextUtils.isEmpty(portStr) || TextUtils.isEmpty(secret)) {
            return;
        }
        server = server.trim();
        secret = secret.trim();
        int port;
        try {
            port = Integer.parseInt(portStr.trim());
        } catch (Exception e) {
            return;
        }
        if (port <= 0 || port > 65535 || secret.length() < 16 || secret.length() > 512) {
            return;
        }
        if (server.contains(" ") || server.contains("/") || server.contains(":")) {
            return;
        }
        ProxySettings settings = ProxySettings.builder()
                .setType(ProxySettings.Type.MTPROTO)
                .setAddress(server)
                .setPort(port)
                .setSecret(secret)
                .build();
        if (!settings.isValid()) {
            return;
        }
        String key = server.toLowerCase(Locale.US) + ":" + port + ":" + secret;
        if (!out.containsKey(key)) {
            out.put(key, settings);
        }
    }

    private static List<ProxySettings> selectCandidatesForPing(List<ProxySettings> all, int limit) {
        // Prefer fake-TLS ("ee") and padded ("dd") secrets which resist DPI far better.
        List<ProxySettings> fakeTls = new ArrayList<>();
        List<ProxySettings> others = new ArrayList<>();
        for (ProxySettings s : all) {
            String lower = s.getSecret().toLowerCase(Locale.US);
            if (lower.startsWith("ee") || lower.startsWith("dd") || lower.startsWith("7")) {
                fakeTls.add(s);
            } else {
                others.add(s);
            }
        }
        // Keep the top pre-verified slice first, lightly shuffle the remainder for diversity across retries.
        if (fakeTls.size() > 16) {
            Collections.shuffle(fakeTls.subList(16, fakeTls.size()));
        }
        if (others.size() > 8) {
            Collections.shuffle(others.subList(8, others.size()));
        }
        List<ProxySettings> selected = new ArrayList<>(Math.min(limit, all.size()));
        for (ProxySettings s : fakeTls) {
            if (selected.size() >= limit) break;
            selected.add(s);
        }
        for (ProxySettings s : others) {
            if (selected.size() >= limit) break;
            selected.add(s);
        }
        return selected;
    }

    private static final class PingResult {
        final ProxySettings settings;
        final long pingMs;

        PingResult(ProxySettings settings, long pingMs) {
            this.settings = settings;
            this.pingMs = pingMs;
        }
    }

    private static void pingAndApplyBest(int account, List<ProxySettings> candidates, boolean manual, StatusListener listener) {
        final List<PingResult> healthy = Collections.synchronizedList(new ArrayList<>());
        final AtomicInteger remaining = new AtomicInteger(candidates.size());
        final AtomicBoolean finalized = new AtomicBoolean(false);

        final Runnable finishTask = () -> {
            if (!finalized.compareAndSet(false, true)) {
                return;
            }
            List<PingResult> results;
            synchronized (healthy) {
                results = new ArrayList<>(healthy);
            }
            results.sort(Comparator.comparingLong(r -> r.pingMs));

            scanInProgress.set(false);
            if (results.isEmpty()) {
                lastStatusText = SaragramStrings.get("proxy_status_none_reachable");
                notifyListener(listener, lastStatusText, true, false);
                return;
            }

            applyBestProxies(results, manual, listener);
        };

        AndroidUtilities.runOnUIThread(finishTask, PING_TIMEOUT_MS);

        ConnectionsManager cm = ConnectionsManager.getInstance(account);
        for (ProxySettings candidate : candidates) {
            try {
                cm.checkProxy(candidate, time -> {
                    if (time > 0 && time <= MAX_ACCEPTABLE_PING_MS) {
                        healthy.add(new PingResult(candidate, time));
                    }
                    if (remaining.decrementAndGet() == 0) {
                        AndroidUtilities.cancelRunOnUIThread(finishTask);
                        AndroidUtilities.runOnUIThread(finishTask);
                    }
                });
            } catch (Exception e) {
                FileLog.e(e);
                if (remaining.decrementAndGet() == 0) {
                    AndroidUtilities.cancelRunOnUIThread(finishTask);
                    AndroidUtilities.runOnUIThread(finishTask);
                }
            }
        }
    }

    private static void applyBestProxies(List<PingResult> sortedHealthy, boolean manual, StatusListener listener) {
        try {
            SharedConfig.loadProxyList();
            SharedConfig.ProxyInfo bestInfo = null;
            long bestPing = -1L;
            long now = System.currentTimeMillis();

            int count = Math.min(MAX_SAVED_HEALTHY, sortedHealthy.size());
            for (int i = count - 1; i >= 0; i--) {
                PingResult r = sortedHealthy.get(i);
                SharedConfig.ProxyInfo info = new SharedConfig.ProxyInfo(r.settings);
                info.ping = r.pingMs;
                info.available = true;
                info.availableCheckTime = now;
                SharedConfig.ProxyInfo added = SharedConfig.addProxy(info);
                added.ping = r.pingMs;
                added.available = true;
                added.availableCheckTime = now;
                if (i == 0) {
                    bestInfo = added;
                    bestPing = r.pingMs;
                }
            }

            if (bestInfo == null) {
                lastStatusText = SaragramStrings.get("proxy_status_none_reachable");
                notifyListener(listener, lastStatusText, true, false);
                return;
            }

            SharedConfig.currentProxy = bestInfo;
            SharedConfig.proxyRotationEnabled = true;
            SharedConfig.saveProxyList();
            SharedConfig.saveConfig();

            SharedPreferences.Editor editor = MessagesController.getGlobalMainSettings().edit();
            bestInfo.settings.toSharedPreferences(editor);
            editor.putBoolean("proxy_enabled", true);
            editor.apply();

            ConnectionsManager.setProxySettings(true, bestInfo.settings);
            NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.proxySettingsChanged);

            lastConnectedPingMs = bestPing;
            lastStatusText = SaragramStrings.format("proxy_status_connected_ping_fmt", (int) bestPing);
            notifyListener(listener, lastStatusText, true, true);
            if (manual) {
                SaragramAccessibility.announce(lastStatusText);
            }
        } catch (Exception e) {
            FileLog.e("SaragramProxyManager apply failed", e);
            lastStatusText = SaragramStrings.get("proxy_status_none_reachable");
            notifyListener(listener, lastStatusText, true, false);
        }
    }

    private static void notifyListener(StatusListener listener, String msg, boolean finished, boolean connected) {
        if (listener == null) {
            return;
        }
        AndroidUtilities.runOnUIThread(() -> listener.onStatusChanged(msg, finished, connected));
    }
}

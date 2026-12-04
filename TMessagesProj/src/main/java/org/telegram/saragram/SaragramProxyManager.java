package org.telegram.saragram;

import android.content.SharedPreferences;
import android.net.Uri;
import android.os.SystemClock;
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

    // Verified frequently-updated MTProto repositories fetched across multiple independent CDN mirrors.
    private static final String[][] GITHUB_PROXY_FEEDS = {
            {"SoliSpirit/mtproto", "master", "verified.txt"},
            {"ALIILAPRO/MTProtoProxy", "main", "mtproto.txt"},
            {"Argh94/Proxy-List", "main", "MTProto.txt"},
            {"0xRadikal/Free-Telegram-Proxy", "main", "top50.txt"},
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
            "(?:tg://proxy|tg:proxy|https?://t\\.me/proxy|https?://telegram\\.me/proxy)\\?[^\\s\"'<>]+",
            Pattern.CASE_INSENSITIVE
    );

    private static final int MAX_CANDIDATES_TO_PING = 48;
    private static final int MAX_SAVED_HEALTHY = 10;
    private static final int MAX_POOL_SIZE = 14;
    private static final int MAX_FAILOVER_ATTEMPTS = 8;
    private static final long MAX_ACCEPTABLE_PING_MS = 4500L;
    private static final long PING_TIMEOUT_MS = 7000L;
    private static final long VERIFY_CONNECT_TIMEOUT_MS = 5500L;
    private static final long SMART_WATCHDOG_DELAY_MS = 7500L;
    private static final long ALWAYS_WATCHDOG_DELAY_MS = 5000L;
    private static final long AUTO_RETRY_COOLDOWN_MS = 45_000L;
    private static final long POOL_EXHAUSTED_COOLDOWN_MS = 35_000L;

    private static final AtomicBoolean scanInProgress = new AtomicBoolean(false);
    private static volatile long lastAutoScanTime = 0L;
    private static volatile long lastPoolRefillTime = 0L;
    private static volatile String lastStatusText = "";
    private static volatile long lastConnectedPingMs = -1L;

    // Live DC connection verification state (steps through top pinged proxies until real DC connects).
    private static final List<SharedConfig.ProxyInfo> failoverQueue = new ArrayList<>();
    private static int failoverIndex = -1;
    private static int failoverAccount = 0;
    private static boolean failoverManual = false;
    private static StatusListener failoverListener = null;

    private static final Runnable failoverStepTimeout = () -> {
        if (failoverIndex < 0) {
            return;
        }
        int state = ConnectionsManager.getInstance(failoverAccount).getConnectionState();
        if (state == ConnectionsManager.ConnectionStateConnected || state == ConnectionsManager.ConnectionStateUpdating) {
            finishFailoverSuccess();
            return;
        }
        // Current proxy answered DC2 ping but stalled connecting to the user's real DC — mark dead, step to next, and prune it.
        SharedConfig.ProxyInfo failed = null;
        if (failoverIndex < failoverQueue.size()) {
            failed = failoverQueue.get(failoverIndex);
            failed.available = false;
            failed.ping = 0;
        }
        failoverIndex++;
        attemptCurrentFailoverCandidate();
        if (failed != null && failed != SharedConfig.currentProxy) {
            if (SharedConfig.proxyList.remove(failed)) {
                SharedConfig.saveProxyList();
            }
        }
    };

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

    public static void pruneUnavailableProxies(boolean keepCurrent) {
        try {
            SharedConfig.loadProxyList();
            boolean changed = false;
            for (SharedConfig.ProxyInfo info : new ArrayList<>(SharedConfig.proxyList)) {
                if (info == null || info.checking) {
                    continue;
                }
                if (keepCurrent && info == SharedConfig.currentProxy) {
                    continue;
                }
                if (!info.available || info.ping <= 0) {
                    if (SharedConfig.proxyList.remove(info)) {
                        changed = true;
                    }
                }
            }
            if (SharedConfig.proxyList.size() > MAX_POOL_SIZE) {
                List<SharedConfig.ProxyInfo> extras = new ArrayList<>();
                for (SharedConfig.ProxyInfo info : SharedConfig.proxyList) {
                    if (info != null && info != SharedConfig.currentProxy) {
                        extras.add(info);
                    }
                }
                extras.sort((a, b) -> {
                    if (a.available != b.available) {
                        return a.available ? -1 : 1;
                    }
                    long pa = a.ping > 0 ? a.ping : Long.MAX_VALUE;
                    long pb = b.ping > 0 ? b.ping : Long.MAX_VALUE;
                    return Long.compare(pa, pb);
                });
                int keepExtras = Math.max(0, MAX_POOL_SIZE - (SharedConfig.currentProxy != null ? 1 : 0));
                for (int i = keepExtras; i < extras.size(); i++) {
                    if (SharedConfig.proxyList.remove(extras.get(i))) {
                        changed = true;
                    }
                }
            }
            if (changed) {
                SharedConfig.saveProxyList();
                NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.proxySettingsChanged);
            }
        } catch (Exception e) {
            FileLog.e("SaragramProxyManager prune failed", e);
        }
    }

    public static void onProxyPoolExhausted(int account) {
        if (SaragramConfig.getProxyMode() == SaragramConfig.PROXY_MODE_OFF) {
            return;
        }
        if (scanInProgress.get()) {
            return;
        }
        long now = SystemClock.elapsedRealtime();
        if (lastPoolRefillTime > 0 && now - lastPoolRefillTime < POOL_EXHAUSTED_COOLDOWN_MS) {
            return;
        }
        lastPoolRefillTime = now;
        findAndConnectBestProxy(account, false, null);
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
            int state = ConnectionsManager.getInstance(UserConfig.selectedAccount).getConnectionState();
            if (state == ConnectionsManager.ConnectionStateConnected || state == ConnectionsManager.ConnectionStateUpdating) {
                long ping = SharedConfig.currentProxy.ping > 0 ? SharedConfig.currentProxy.ping : lastConnectedPingMs;
                if (ping > 0) {
                    return SaragramStrings.format("proxy_status_connected_ping_fmt", (int) ping);
                }
                return SaragramStrings.get("proxy_status_connected");
            }
            return SaragramStrings.get("proxy_status_connecting");
        }
        return mode == SaragramConfig.PROXY_MODE_SMART
                ? SaragramStrings.get("proxy_mode_smart")
                : SaragramStrings.get("proxy_mode_always");
    }

    public static void onConnectionStateChanged(int state, int account) {
        if (account != UserConfig.selectedAccount) {
            return;
        }
        // If we are actively verifying a failover candidate and the account just connected, lock it in!
        if (failoverIndex >= 0 && account == failoverAccount
                && (state == ConnectionsManager.ConnectionStateConnected || state == ConnectionsManager.ConnectionStateUpdating)) {
            finishFailoverSuccess();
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
            if (failoverIndex >= 0) {
                return;
            }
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
        cancelFailover();
        AndroidUtilities.cancelRunOnUIThread(watchdogRunnable);
        scanInProgress.set(false);
        SharedPreferences prefs = MessagesController.getGlobalMainSettings();
        prefs.edit().putBoolean("proxy_enabled", false).apply();
        ConnectionsManager.setProxySettings(false, ProxySettings.EMPTY);
        lastConnectedPingMs = -1L;
        lastStatusText = SaragramStrings.get("proxy_mode_off");
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.proxySettingsChanged);
    }

    private static void cancelFailover() {
        AndroidUtilities.cancelRunOnUIThread(failoverStepTimeout);
        failoverQueue.clear();
        failoverIndex = -1;
        failoverListener = null;
    }

    public static void findAndConnectBestProxy(int account, boolean manual, StatusListener listener) {
        if (!scanInProgress.compareAndSet(false, true)) {
            if (listener != null) {
                failoverListener = listener;
                notifyListener(listener, lastStatusText, false, false);
            }
            return;
        }
        cancelFailover();
        if (!manual) {
            lastAutoScanTime = System.currentTimeMillis();
        }

        lastStatusText = SaragramStrings.get("proxy_status_fetching");
        notifyListener(listener, lastStatusText, false, false);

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

            AndroidUtilities.runOnUIThread(() -> pingAndVerifyBest(account, toTest, manual, listener));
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
            if (workingFeeds >= 4 && unique.size() >= 180) {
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

    private static boolean isJunkSecret(String secret) {
        if (TextUtils.isEmpty(secret) || secret.length() < 16) {
            return true;
        }
        char first = secret.charAt(0);
        for (int i = 1; i < secret.length(); i++) {
            if (secret.charAt(i) != first) {
                return false;
            }
        }
        return true;
    }

    private static boolean isFakeTlsSecret(String secret) {
        if (TextUtils.isEmpty(secret)) {
            return false;
        }
        String lower = secret.toLowerCase(Locale.US);
        // Hex fake-TLS starts with "ee" (>34 chars with SNI domain); Base64URL fake-TLS starts with "7" (0xee...).
        return (lower.startsWith("ee") && secret.length() >= 34)
                || (secret.startsWith("7") && secret.length() >= 22);
    }

    private static boolean isPaddedSecret(String secret) {
        if (TextUtils.isEmpty(secret)) {
            return false;
        }
        return secret.toLowerCase(Locale.US).startsWith("dd") && secret.length() >= 34;
    }

    private static void addIfValidMtproto(String server, String portStr, String secret, Map<String, ProxySettings> out) {
        if (TextUtils.isEmpty(server) || TextUtils.isEmpty(portStr) || TextUtils.isEmpty(secret)) {
            return;
        }
        server = server.trim();
        secret = secret.trim();
        if (isJunkSecret(secret) || secret.length() > 512) {
            return;
        }
        int port;
        try {
            port = Integer.parseInt(portStr.trim());
        } catch (Exception e) {
            return;
        }
        if (port <= 0 || port > 65535) {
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
        // Strictly prefer Fake-TLS (ee / 7...) which resists ISP DPI best, then padded (dd), then plain only as fallback.
        List<ProxySettings> fakeTls = new ArrayList<>();
        List<ProxySettings> padded = new ArrayList<>();
        List<ProxySettings> plain = new ArrayList<>();
        for (ProxySettings s : all) {
            String secret = s.getSecret();
            if (isFakeTlsSecret(secret)) {
                fakeTls.add(s);
            } else if (isPaddedSecret(secret)) {
                padded.add(s);
            } else {
                plain.add(s);
            }
        }
        if (fakeTls.size() > 14) {
            Collections.shuffle(fakeTls.subList(14, fakeTls.size()));
        }
        if (padded.size() > 8) {
            Collections.shuffle(padded.subList(8, padded.size()));
        }
        List<ProxySettings> selected = new ArrayList<>(Math.min(limit, all.size()));
        for (ProxySettings s : fakeTls) {
            if (selected.size() >= limit) break;
            selected.add(s);
        }
        for (ProxySettings s : padded) {
            if (selected.size() >= limit) break;
            selected.add(s);
        }
        if (selected.size() < 12) {
            for (ProxySettings s : plain) {
                if (selected.size() >= limit) break;
                selected.add(s);
            }
        }
        return selected;
    }

    private static final class PingResult {
        final ProxySettings settings;
        final long pingMs;
        final boolean fakeTls;

        PingResult(ProxySettings settings, long pingMs, boolean fakeTls) {
            this.settings = settings;
            this.pingMs = pingMs;
            this.fakeTls = fakeTls;
        }
    }

    private static void pingAndVerifyBest(int account, List<ProxySettings> candidates, boolean manual, StatusListener listener) {
        final List<PingResult> healthy = Collections.synchronizedList(new ArrayList<>());
        final AtomicInteger remaining = new AtomicInteger(candidates.size());
        final AtomicBoolean finalized = new AtomicBoolean(false);

        final Runnable finishPingTask = () -> {
            if (!finalized.compareAndSet(false, true)) {
                return;
            }
            List<PingResult> results;
            synchronized (healthy) {
                results = new ArrayList<>(healthy);
            }
            // Prefer Fake-TLS first, then lowest ping.
            results.sort(Comparator
                    .comparingInt((PingResult r) -> r.fakeTls ? 0 : 1)
                    .thenComparingLong(r -> r.pingMs));

            if (results.isEmpty()) {
                scanInProgress.set(false);
                lastStatusText = SaragramStrings.get("proxy_status_none_reachable");
                notifyListener(listener, lastStatusText, true, false);
                return;
            }

            startVerifiedFailover(account, results, manual, listener);
        };

        AndroidUtilities.runOnUIThread(finishPingTask, PING_TIMEOUT_MS);

        ConnectionsManager cm = ConnectionsManager.getInstance(account);
        for (ProxySettings candidate : candidates) {
            try {
                cm.checkProxy(candidate, time -> {
                    if (time > 0 && time <= MAX_ACCEPTABLE_PING_MS) {
                        healthy.add(new PingResult(candidate, time, isFakeTlsSecret(candidate.getSecret())));
                    }
                    if (remaining.decrementAndGet() == 0) {
                        AndroidUtilities.cancelRunOnUIThread(finishPingTask);
                        AndroidUtilities.runOnUIThread(finishPingTask);
                    }
                });
            } catch (Exception e) {
                FileLog.e(e);
                if (remaining.decrementAndGet() == 0) {
                    AndroidUtilities.cancelRunOnUIThread(finishPingTask);
                    AndroidUtilities.runOnUIThread(finishPingTask);
                }
            }
        }
    }

    private static void startVerifiedFailover(int account, List<PingResult> sortedHealthy, boolean manual, StatusListener listener) {
        try {
            SharedConfig.loadProxyList();
            // Clear dead/unavailable entries before adding freshly pinged healthy servers so Auto-Switch only sees live proxies.
            pruneUnavailableProxies(false);
            long elapsedNow = SystemClock.elapsedRealtime();
            List<SharedConfig.ProxyInfo> savedOrdered = new ArrayList<>();

            int count = Math.min(MAX_SAVED_HEALTHY, sortedHealthy.size());
            // Insert in reverse order so fastest lands at index 0 of SharedConfig.proxyList.
            SharedConfig.ProxyInfo[] addedArr = new SharedConfig.ProxyInfo[count];
            for (int i = count - 1; i >= 0; i--) {
                PingResult r = sortedHealthy.get(i);
                SharedConfig.ProxyInfo info = new SharedConfig.ProxyInfo(r.settings);
                info.ping = r.pingMs;
                info.available = true;
                info.availableCheckTime = elapsedNow;
                SharedConfig.ProxyInfo added = SharedConfig.addProxy(info);
                added.ping = r.pingMs;
                added.available = true;
                added.availableCheckTime = elapsedNow;
                addedArr[i] = added;
            }
            for (int i = 0; i < count && savedOrdered.size() < MAX_FAILOVER_ATTEMPTS; i++) {
                if (addedArr[i] != null) {
                    savedOrdered.add(addedArr[i]);
                }
            }

            if (savedOrdered.isEmpty()) {
                scanInProgress.set(false);
                lastStatusText = SaragramStrings.get("proxy_status_none_reachable");
                notifyListener(listener, lastStatusText, true, false);
                return;
            }

            SharedConfig.proxyRotationEnabled = true;
            SharedConfig.saveProxyList();
            SharedConfig.saveConfig();

            failoverQueue.clear();
            failoverQueue.addAll(savedOrdered);
            failoverIndex = 0;
            failoverAccount = account;
            failoverManual = manual;
            failoverListener = listener;

            attemptCurrentFailoverCandidate();
        } catch (Exception e) {
            FileLog.e("SaragramProxyManager failover init failed", e);
            scanInProgress.set(false);
            lastStatusText = SaragramStrings.get("proxy_status_none_reachable");
            notifyListener(listener, lastStatusText, true, false);
        }
    }

    private static void attemptCurrentFailoverCandidate() {
        AndroidUtilities.cancelRunOnUIThread(failoverStepTimeout);
        if (failoverIndex < 0 || failoverIndex >= failoverQueue.size()) {
            // None of the tested servers completed a full DC handshake within timeout.
            StatusListener cb = failoverListener;
            boolean manual = failoverManual;
            cancelFailover();
            scanInProgress.set(false);
            lastStatusText = SaragramStrings.get("proxy_status_connect_failed");
            notifyListener(cb, lastStatusText, true, false);
            if (manual) {
                SaragramAccessibility.announce(lastStatusText);
            }
            return;
        }

        SharedConfig.ProxyInfo candidate = failoverQueue.get(failoverIndex);
        applyProxyNow(failoverAccount, candidate);

        int attemptNum = failoverIndex + 1;
        int total = failoverQueue.size();
        lastStatusText = SaragramStrings.format("proxy_status_verifying_fmt", attemptNum, total, (int) candidate.ping);
        notifyListener(failoverListener, lastStatusText, false, false);

        AndroidUtilities.runOnUIThread(failoverStepTimeout, VERIFY_CONNECT_TIMEOUT_MS);
    }

    private static void applyProxyNow(int account, SharedConfig.ProxyInfo info) {
        SharedConfig.currentProxy = info;
        SharedPreferences.Editor editor = MessagesController.getGlobalMainSettings().edit();
        info.settings.toSharedPreferences(editor);
        editor.putBoolean("proxy_enabled", true);
        editor.apply();

        ConnectionsManager.setProxySettings(true, info.settings);
        ConnectionsManager.getInstance(account).checkConnection();
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.proxySettingsChanged);
    }

    private static void finishFailoverSuccess() {
        AndroidUtilities.cancelRunOnUIThread(failoverStepTimeout);
        long ping = -1L;
        if (failoverIndex >= 0 && failoverIndex < failoverQueue.size()) {
            SharedConfig.ProxyInfo winner = failoverQueue.get(failoverIndex);
            winner.available = true;
            winner.availableCheckTime = SystemClock.elapsedRealtime();
            ping = winner.ping;
            SharedConfig.saveProxyList();
        }
        pruneUnavailableProxies(true);
        StatusListener cb = failoverListener;
        boolean manual = failoverManual;
        cancelFailover();
        scanInProgress.set(false);

        lastConnectedPingMs = ping;
        lastStatusText = ping > 0
                ? SaragramStrings.format("proxy_status_connected_ping_fmt", (int) ping)
                : SaragramStrings.get("proxy_status_connected");
        notifyListener(cb, lastStatusText, true, true);
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.proxySettingsChanged);
        if (manual) {
            SaragramAccessibility.announce(lastStatusText);
        }
    }

    private static void notifyListener(StatusListener listener, String msg, boolean finished, boolean connected) {
        if (listener == null) {
            return;
        }
        AndroidUtilities.runOnUIThread(() -> listener.onStatusChanged(msg, finished, connected));
    }
}

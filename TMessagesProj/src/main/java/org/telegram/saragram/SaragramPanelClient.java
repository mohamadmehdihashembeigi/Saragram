package org.telegram.saragram;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.text.InputType;
import android.text.TextUtils;
import android.widget.EditText;
import android.widget.LinearLayout;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.BuildConfig;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.messenger.browser.Browser;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Connects Saragram to the private management backend (https://oxintec.ir/sgpanel):
 * - Layer-1 VIP proxies & dynamic proxy feeds
 * - In-app announcements, remote changelog, dynamic links & feature flags
 * - Anonymous install/activity ping (ZERO personal info or phone numbers)
 * - User bug-report submission & Cloud Fonts / Cloud Custom Language Packs
 * - Phone-hash verification to reveal the hidden In-App Admin Panel button ONLY for authorized numbers
 */
public final class SaragramPanelClient {

    public static final String PANEL_BASE_URL = "https://oxintec.ir/sgpanel";
    private static final String PREFS = "saragram_panel_client";
    private static final String KEY_INSTALL_ID = "anon_install_uuid";
    private static final String KEY_LAST_PING = "last_ping_ts";
    private static final String KEY_LAST_BOOTSTRAP = "last_bootstrap_ts";
    private static final String KEY_BOOTSTRAP_JSON = "bootstrap_json";
    private static final String KEY_SEEN_ANN = "seen_announcements_csv";
    private static final String KEY_ADMIN_AUTH = "admin_authorized";
    private static final String KEY_ADMIN_ROLE = "admin_role";
    private static final String KEY_ADMIN_PHONE_CHECKED = "admin_phone_checked";

    private static volatile boolean fetchingBootstrap = false;

    public interface BoolCallback {
        void onResult(boolean value);
    }

    public static final class CloudAsset {
        public final int id;
        public final String kind;
        public final String name;
        public final String description;
        public final String downloadUrl;

        public CloudAsset(int id, String kind, String name, String description, String downloadUrl) {
            this.id = id;
            this.kind = kind;
            this.name = name;
            this.description = description;
            this.downloadUrl = downloadUrl;
        }
    }

    private SaragramPanelClient() {
    }

    private static SharedPreferences getPrefs() {
        Context ctx = ApplicationLoader.applicationContext;
        return ctx == null ? null : ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static String getOrCreateAnonInstallId() {
        SharedPreferences p = getPrefs();
        if (p == null) {
            return UUID.randomUUID().toString();
        }
        String id = p.getString(KEY_INSTALL_ID, "");
        if (TextUtils.isEmpty(id)) {
            id = UUID.randomUUID().toString();
            p.edit().putString(KEY_INSTALL_ID, id).apply();
        }
        return id;
    }

    public static void syncOnResume(Activity activity, int account) {
        if (activity == null) {
            return;
        }
        SharedPreferences p = getPrefs();
        long now = System.currentTimeMillis();
        long lastBoot = p != null ? p.getLong(KEY_LAST_BOOTSTRAP, 0L) : 0L;
        if (!fetchingBootstrap && (now - lastBoot > 15 * 60 * 1000L || TextUtils.isEmpty(p != null ? p.getString(KEY_BOOTSTRAP_JSON, "") : ""))) {
            fetchingBootstrap = true;
            Utilities.globalQueue.postRunnable(() -> {
                try {
                    String json = httpGet(PANEL_BASE_URL + "/api/v1/bootstrap", 8000);
                    if (!TextUtils.isEmpty(json) && json.trim().startsWith("{")) {
                        JSONObject root = new JSONObject(json);
                        if (root.optBoolean("ok", false) && p != null) {
                            p.edit()
                                    .putString(KEY_BOOTSTRAP_JSON, json)
                                    .putLong(KEY_LAST_BOOTSTRAP, System.currentTimeMillis())
                                    .apply();
                            AndroidUtilities.runOnUIThread(() -> maybeShowAnnouncement(activity, root));
                        }
                    }
                } catch (Throwable ignore) {
                } finally {
                    fetchingBootstrap = false;
                }
            });
        }

        // Anonymous daily ping (strictly zero personal data)
        long lastPing = p != null ? p.getLong(KEY_LAST_PING, 0L) : 0L;
        if (now - lastPing > 12 * 3600 * 1000L) {
            Utilities.globalQueue.postRunnable(() -> {
                try {
                    JSONObject body = new JSONObject();
                    body.put("install_id", getOrCreateAnonInstallId());
                    body.put("app_version", BuildConfig.SARAGRAM_VERSION);
                    body.put("android_ver", Build.VERSION.RELEASE != null ? Build.VERSION.RELEASE : "");
                    body.put("device_model", Build.MODEL != null ? Build.MODEL : "");
                    body.put("lang", LocaleController.getInstance().getCurrentLocale() != null
                            ? LocaleController.getInstance().getCurrentLocale().getLanguage() : "fa");
                    String resp = httpPostJson(PANEL_BASE_URL + "/api/v1/ping", body.toString(), 8000);
                    if (!TextUtils.isEmpty(resp) && p != null) {
                        p.edit().putLong(KEY_LAST_PING, System.currentTimeMillis()).apply();
                    }
                } catch (Throwable ignore) {
                }
            });
        }

        checkAdminPhoneAsync(account, null);
    }

    public static JSONObject getCachedBootstrap() {
        SharedPreferences p = getPrefs();
        if (p == null) return null;
        String raw = p.getString(KEY_BOOTSTRAP_JSON, "");
        if (TextUtils.isEmpty(raw)) return null;
        try {
            return new JSONObject(raw);
        } catch (Throwable ignore) {
            return null;
        }
    }

    public static List<String> getVipProxyLinks() {
        List<String> out = new ArrayList<>();
        JSONObject root = getCachedBootstrap();
        if (root == null) return out;
        JSONArray arr = root.optJSONArray("vip_proxies");
        if (arr == null) return out;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            String srv = o.optString("server", "").trim();
            int port = o.optInt("port", 0);
            String sec = o.optString("secret", "").trim();
            if (!TextUtils.isEmpty(srv) && port > 0 && !TextUtils.isEmpty(sec)) {
                out.add("tg://proxy?server=" + srv + "&port=" + port + "&secret=" + sec);
            }
        }
        return out;
    }

    public static List<String> getExtraProxyFeedUrls() {
        List<String> out = new ArrayList<>();
        JSONObject root = getCachedBootstrap();
        if (root == null) return out;
        JSONArray arr = root.optJSONArray("proxy_feeds");
        if (arr == null) return out;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            String u = o.optString("url", "").trim();
            if (u.startsWith("http://") || u.startsWith("https://")) {
                out.add(u);
            }
        }
        return out;
    }

    public static String getRemoteChangelogForVersion(String version) {
        JSONObject root = getCachedBootstrap();
        if (root == null) return "";
        JSONObject upd = root.optJSONObject("update");
        if (upd == null) return "";
        String latest = upd.optString("latest_version", "").trim();
        if (TextUtils.equals(latest, version)) {
            return upd.optString("changelog", "").trim();
        }
        return "";
    }

    public static List<CloudAsset> getCloudAssets(String kindFilter) {
        List<CloudAsset> out = new ArrayList<>();
        JSONObject root = getCachedBootstrap();
        if (root == null) return out;
        JSONArray arr = root.optJSONArray("cloud_assets");
        if (arr == null) return out;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            String kind = o.optString("kind", "");
            if (!TextUtils.isEmpty(kindFilter) && !kindFilter.equals(kind)) continue;
            out.add(new CloudAsset(
                    o.optInt("id", 0),
                    kind,
                    o.optString("name", ""),
                    o.optString("description", ""),
                    o.optString("download_url", "")
            ));
        }
        return out;
    }

    private static void maybeShowAnnouncement(Activity activity, JSONObject root) {
        if (activity == null || activity.isFinishing()) return;
        JSONArray arr = root.optJSONArray("announcements");
        if (arr == null || arr.length() == 0) return;
        SharedPreferences p = getPrefs();
        String seenCsv = p != null ? p.getString(KEY_SEEN_ANN, "") : "";
        for (int i = 0; i < arr.length(); i++) {
            JSONObject a = arr.optJSONObject(i);
            if (a == null) continue;
            int id = a.optInt("id", 0);
            boolean showOnce = a.optInt("show_once", 1) != 0;
            String token = "," + id + ",";
            if (showOnce && seenCsv.contains(token)) continue;
            String title = a.optString("title", "").trim();
            String body = a.optString("body", "").trim();
            String ctaText = a.optString("cta_text", "").trim();
            String ctaUrl = a.optString("cta_url", "").trim();
            if (TextUtils.isEmpty(title) || TextUtils.isEmpty(body)) continue;
            if (p != null && showOnce) {
                p.edit().putString(KEY_SEEN_ANN, (TextUtils.isEmpty(seenCsv) ? "," : seenCsv) + id + ",").apply();
            }
            try {
                AlertDialog.Builder b = new AlertDialog.Builder(activity);
                b.setTitle(title);
                b.setMessage(body);
                if (!TextUtils.isEmpty(ctaText) && !TextUtils.isEmpty(ctaUrl)) {
                    b.setPositiveButton(ctaText, (d, w) -> Browser.openUrl(activity, ctaUrl));
                    b.setNegativeButton(SaragramStrings.get("ok"), null);
                } else {
                    b.setPositiveButton(SaragramStrings.get("ok"), null);
                }
                b.show();
            } catch (Throwable ignore) {
            }
            break;
        }
    }

    public static String normalizePhone(String raw) {
        if (TextUtils.isEmpty(raw)) return "";
        StringBuilder digits = new StringBuilder();
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c >= '0' && c <= '9') digits.append(c);
            else if (c >= '۰' && c <= '۹') digits.append((char) ('0' + (c - '۰')));
            else if (c >= '٠' && c <= '٩') digits.append((char) ('0' + (c - '٠')));
        }
        String d = digits.toString();
        if (d.isEmpty()) return "";
        if (d.startsWith("00")) d = d.substring(2);
        if (d.length() == 11 && d.startsWith("09")) d = "98" + d.substring(1);
        else if (d.length() == 10 && d.startsWith("9")) d = "98" + d;
        return "+" + d;
    }

    private static String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] dig = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(dig.length * 2);
            for (byte b : dig) {
                sb.append(String.format(Locale.US, "%02x", b & 0xff));
            }
            return sb.toString();
        } catch (Throwable ignore) {
            return "";
        }
    }

    public static boolean isCurrentUserAuthorizedAdmin(int account) {
        SharedPreferences p = getPrefs();
        if (p == null) return false;
        TLRPC.User me = UserConfig.getInstance(account).getCurrentUser();
        if (me == null || TextUtils.isEmpty(me.phone)) return false;
        String ph = normalizePhone(me.phone);
        if (!TextUtils.equals(ph, p.getString(KEY_ADMIN_PHONE_CHECKED, ""))) {
            return false;
        }
        return p.getBoolean(KEY_ADMIN_AUTH, false);
    }

    public static String getCurrentAdminRole() {
        SharedPreferences p = getPrefs();
        return p == null ? "" : p.getString(KEY_ADMIN_ROLE, "");
    }

    public static void checkAdminPhoneAsync(int account, BoolCallback callback) {
        TLRPC.User me = UserConfig.getInstance(account).getCurrentUser();
        if (me == null || TextUtils.isEmpty(me.phone)) {
            if (callback != null) AndroidUtilities.runOnUIThread(() -> callback.onResult(false));
            return;
        }
        final String phoneNorm = normalizePhone(me.phone);
        final String phHash = sha256Hex("sg_phone_v1:" + phoneNorm);
        Utilities.globalQueue.postRunnable(() -> {
            boolean auth = false;
            String role = "";
            try {
                JSONObject req = new JSONObject();
                req.put("phone_hash", phHash);
                String resp = httpPostJson(PANEL_BASE_URL + "/api/v1/admin/check-phone", req.toString(), 7000);
                if (!TextUtils.isEmpty(resp)) {
                    JSONObject j = new JSONObject(resp);
                    auth = j.optBoolean("authorized", false);
                    role = j.optString("role", "");
                }
                SharedPreferences p = getPrefs();
                if (p != null) {
                    p.edit()
                            .putString(KEY_ADMIN_PHONE_CHECKED, phoneNorm)
                            .putBoolean(KEY_ADMIN_AUTH, auth)
                            .putString(KEY_ADMIN_ROLE, role)
                            .apply();
                }
            } catch (Throwable ignore) {
            }
            final boolean finalAuth = auth;
            if (callback != null) {
                AndroidUtilities.runOnUIThread(() -> callback.onResult(finalAuth));
            }
        });
    }

    public static void openInAppAdminPanel(Activity activity, int account) {
        if (activity == null) return;
        TLRPC.User me = UserConfig.getInstance(account).getCurrentUser();
        String phone = (me != null && !TextUtils.isEmpty(me.phone)) ? normalizePhone(me.phone) : "";
        String url = TextUtils.isEmpty(phone) ? PANEL_BASE_URL : (PANEL_BASE_URL + "/login?phone=" + android.net.Uri.encode(phone));
        Browser.openUrl(activity, url);
    }

    public static void showBugReportDialog(Activity activity, BaseFragment fragment) {
        if (activity == null) return;
        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = AndroidUtilities.dp(20);
        box.setPadding(pad, AndroidUtilities.dp(8), pad, AndroidUtilities.dp(8));

        EditText msgInput = new EditText(activity);
        msgInput.setHint(SaragramStrings.get("bug_report_hint"));
        msgInput.setMinLines(3);
        msgInput.setMaxLines(6);
        msgInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        box.addView(msgInput);

        EditText contactInput = new EditText(activity);
        contactInput.setHint(SaragramStrings.get("bug_report_contact_hint"));
        contactInput.setSingleLine(true);
        box.addView(contactInput);

        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle(SaragramStrings.get("bug_report_title"));
        b.setView(box);
        b.setPositiveButton(SaragramStrings.get("send_action"), (d, w) -> {
            String text = msgInput.getText() != null ? msgInput.getText().toString().trim() : "";
            String contact = contactInput.getText() != null ? contactInput.getText().toString().trim() : "";
            if (text.length() < 4) {
                if (fragment != null) {
                    BulletinFactory.of(fragment).createErrorBulletin(SaragramStrings.get("bug_report_short")).show();
                }
                return;
            }
            Utilities.globalQueue.postRunnable(() -> {
                boolean ok = false;
                try {
                    JSONObject body = new JSONObject();
                    body.put("category", "feedback");
                    body.put("message", text);
                    body.put("contact", contact);
                    body.put("app_version", BuildConfig.SARAGRAM_VERSION);
                    body.put("android_ver", Build.VERSION.RELEASE != null ? Build.VERSION.RELEASE : "");
                    body.put("device_model", Build.MODEL != null ? Build.MODEL : "");
                    String resp = httpPostJson(PANEL_BASE_URL + "/api/v1/report", body.toString(), 10000);
                    ok = !TextUtils.isEmpty(resp) && new JSONObject(resp).optBoolean("ok", false);
                } catch (Throwable ignore) {
                }
                final boolean sent = ok;
                AndroidUtilities.runOnUIThread(() -> {
                    if (fragment != null) {
                        if (sent) {
                            BulletinFactory.of(fragment).createSimpleBulletin(R.raw.contact_check, SaragramStrings.get("bug_report_sent")).show();
                        } else {
                            BulletinFactory.of(fragment).createErrorBulletin(SaragramStrings.get("bug_report_failed")).show();
                        }
                    }
                });
            });
        });
        b.setNegativeButton(SaragramStrings.get("cancel"), null);
        if (fragment != null) fragment.showDialog(b.create());
        else b.show();
    }

    public static void showCloudLangPacksDialog(Activity activity, BaseFragment fragment, Runnable onApplied) {
        if (activity == null) return;
        List<CloudAsset> packs = getCloudAssets("lang_pack");
        if (packs.isEmpty()) {
            if (fragment != null) {
                BulletinFactory.of(fragment).createSimpleBulletin(R.raw.info, SaragramStrings.get("cloud_lang_empty")).show();
            }
            return;
        }
        CharSequence[] labels = new CharSequence[packs.size()];
        for (int i = 0; i < packs.size(); i++) {
            CloudAsset a = packs.get(i);
            labels[i] = TextUtils.isEmpty(a.description) ? a.name : (a.name + " — " + a.description);
        }
        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle(SaragramStrings.get("cloud_lang_packs"));
        b.setItems(labels, (d, which) -> {
            CloudAsset chosen = packs.get(which);
            Utilities.globalQueue.postRunnable(() -> {
                boolean ok = false;
                try {
                    String raw = httpGet(chosen.downloadUrl, 10000);
                    if (!TextUtils.isEmpty(raw)) {
                        ok = SaragramCustomLanguageManager.importFromJsonString(raw);
                    }
                } catch (Throwable ignore) {
                }
                final boolean applied = ok;
                AndroidUtilities.runOnUIThread(() -> {
                    if (applied) {
                        if (onApplied != null) onApplied.run();
                        if (fragment != null) {
                            BulletinFactory.of(fragment).createSimpleBulletin(R.raw.contact_check, SaragramStrings.get("custom_lang_imported")).show();
                        }
                    } else if (fragment != null) {
                        BulletinFactory.of(fragment).createErrorBulletin(SaragramStrings.get("custom_lang_import_failed")).show();
                    }
                });
            });
        });
        b.setNegativeButton(SaragramStrings.get("cancel"), null);
        if (fragment != null) fragment.showDialog(b.create());
        else b.show();
    }

    public static void showCloudFontsDialog(Activity activity, BaseFragment fragment, Runnable onApplied) {
        if (activity == null) return;
        List<CloudAsset> fonts = getCloudAssets("font");
        if (fonts.isEmpty()) {
            if (fragment != null) {
                BulletinFactory.of(fragment).createSimpleBulletin(R.raw.info, SaragramStrings.get("cloud_fonts_empty")).show();
            }
            return;
        }
        CharSequence[] labels = new CharSequence[fonts.size()];
        for (int i = 0; i < fonts.size(); i++) {
            CloudAsset a = fonts.get(i);
            labels[i] = TextUtils.isEmpty(a.description) ? a.name : (a.name + " — " + a.description);
        }
        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle(SaragramStrings.get("cloud_fonts_title"));
        b.setItems(labels, (d, which) -> {
            CloudAsset chosen = fonts.get(which);
            Utilities.globalQueue.postRunnable(() -> {
                boolean ok = false;
                try {
                    byte[] data = httpGetBytes(chosen.downloadUrl, 15000);
                    if (data != null && data.length > 1024) {
                        File tmp = new File(activity.getCacheDir(), "cloud_font_" + chosen.id + ".ttf");
                        try (FileOutputStream fos = new FileOutputStream(tmp)) {
                            fos.write(data);
                        }
                        ok = SaragramFontManager.importCustomFont(activity, android.net.Uri.fromFile(tmp));
                        tmp.delete();
                    }
                } catch (Throwable ignore) {
                }
                final boolean applied = ok;
                AndroidUtilities.runOnUIThread(() -> {
                    if (applied) {
                        if (onApplied != null) onApplied.run();
                        if (fragment != null) {
                            BulletinFactory.of(fragment).createSimpleBulletin(R.raw.contact_check, SaragramStrings.get("font_imported_ok")).show();
                        }
                    } else if (fragment != null) {
                        BulletinFactory.of(fragment).createErrorBulletin(SaragramStrings.get("font_import_failed")).show();
                    }
                });
            });
        });
        b.setNegativeButton(SaragramStrings.get("cancel"), null);
        if (fragment != null) fragment.showDialog(b.create());
        else b.show();
    }

    private static String httpGet(String urlStr, int timeoutMs) throws Exception {
        byte[] b = httpGetBytes(urlStr, timeoutMs);
        return b == null ? "" : new String(b, StandardCharsets.UTF_8);
    }

    private static byte[] httpGetBytes(String urlStr, int timeoutMs) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setConnectTimeout(timeoutMs);
        conn.setReadTimeout(timeoutMs);
        conn.setRequestMethod("GET");
        conn.setRequestProperty("User-Agent", "Saragram/" + BuildConfig.SARAGRAM_VERSION);
        try {
            if (conn.getResponseCode() != 200) return null;
            try (InputStream in = conn.getInputStream(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
                return out.toByteArray();
            }
        } finally {
            conn.disconnect();
        }
    }

    private static String httpPostJson(String urlStr, String jsonBody, int timeoutMs) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setConnectTimeout(timeoutMs);
        conn.setReadTimeout(timeoutMs);
        conn.setRequestMethod("POST");
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        conn.setRequestProperty("User-Agent", "Saragram/" + BuildConfig.SARAGRAM_VERSION);
        try {
            byte[] payload = jsonBody.getBytes(StandardCharsets.UTF_8);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(payload);
            }
            if (conn.getResponseCode() < 200 || conn.getResponseCode() >= 300) return "";
            try (InputStream in = conn.getInputStream(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                byte[] buf = new byte[4096];
                int n;
                while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
                return out.toString("UTF-8");
            }
        } finally {
            conn.disconnect();
        }
    }
}

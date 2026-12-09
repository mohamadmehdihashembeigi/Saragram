package org.telegram.saragram;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.ApplicationLoader;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Custom Language Engine allowing users to customize ANY UI text, button, status, or screen-reader
 * label (e.g. changing "ضبط پیام صوتی" to "زر زدن" and "در حال ضبط پیام صوتی" to "در حال زر زدن")
 * via curated presets, live key search, global word replacement, and shareable JSON packs —
 * while strictly locking and protecting all Saragram branding.
 */
public final class SaragramCustomLanguageManager {

    private static final String PREFS = "saragram_custom_language";
    private static final String KEY_ENABLED = "enabled";
    private static final String KEY_OVERRIDES = "key_overrides_json";
    private static final String KEY_REPLACEMENTS = "word_replacements_json";

    private static final Set<String> PROTECTED_KEYS = new HashSet<>(Arrays.asList(
            "AppName", "AppNameBeta", "Page1Title", "app_name",
            "settings_title", "about_footer_fmt", "intro_1_title"
    ));

    public static final class PresetItem {
        public final String key;
        public final String categoryFa;
        public final String labelFa;
        public final String sampleFa;

        public PresetItem(String key, String categoryFa, String labelFa, String sampleFa) {
            this.key = key;
            this.categoryFa = categoryFa;
            this.labelFa = labelFa;
            this.sampleFa = sampleFa;
        }
    }

    public static final class WordRule {
        public final String find;
        public final String replace;

        public WordRule(String find, String replace) {
            this.find = find;
            this.replace = replace;
        }
    }

    public static final List<PresetItem> POPULAR_ITEMS = Collections.unmodifiableList(Arrays.asList(
            new PresetItem("AccDescrVoiceMessage", "صدا و ویس", "دکمه ضبط پیام صوتی", "ضبط پیام صوتی"),
            new PresetItem("RecordingAudio", "صدا و ویس", "وضعیت در حال ضبط ویس", "در حال ضبط پیام صوتی"),
            new PresetItem("AreRecordingAudio", "صدا و ویس", "وضعیت چند نفر در حال ضبط ویس", "در حال ضبط پیام صوتی"),
            new PresetItem("RecordingRound", "صدا و ویس", "وضعیت ضبط ویدیومسیج", "در حال ضبط پیام ویدیویی"),
            new PresetItem("SlideToCancel", "صدا و ویس", "متن لغو ضبط ویس", "برای لغو بکشید"),
            new PresetItem("AttachAudio", "صدا و ویس", "عنوان پیام صوتی", "پیام صوتی"),

            new PresetItem("Typing", "وضعیت و آنلاین", "وضعیت در حال نوشتن", "در حال نوشتن"),
            new PresetItem("IsTyping", "وضعیت و آنلاین", "وضعیت فلانی در حال نوشتن", "در حال نوشتن..."),
            new PresetItem("Online", "وضعیت و آنلاین", "برچسب آنلاین", "آنلاین"),
            new PresetItem("Lately", "وضعیت و آنلاین", "آخرین بازدید به تازگی", "آخرین بازدید به تازگی"),
            new PresetItem("SendingFile", "وضعیت و آنلاین", "در حال ارسال فایل", "در حال ارسال فایل"),
            new PresetItem("SendingPhoto", "وضعیت و آنلاین", "در حال ارسال عکس", "در حال ارسال عکس"),
            new PresetItem("SendingVideo", "وضعیت و آنلاین", "در حال ارسال ویدیو", "در حال ارسال ویدیو"),

            new PresetItem("Send", "دکمه‌ها و منو", "دکمه ارسال", "ارسال"),
            new PresetItem("Message", "دکمه‌ها و منو", "کادر نوشتن پیام", "پیام"),
            new PresetItem("Reply", "دکمه‌ها و منو", "دکمه پاسخ (ریپلای)", "پاسخ"),
            new PresetItem("Forward", "دکمه‌ها و منو", "دکمه فوروارد", "هدایت"),
            new PresetItem("Copy", "دکمه‌ها و منو", "دکمه کپی", "کپی"),
            new PresetItem("Edit", "دکمه‌ها و منو", "دکمه ویرایش", "ویرایش"),
            new PresetItem("Delete", "دکمه‌ها و منو", "دکمه حذف", "حذف"),
            new PresetItem("PinMessage", "دکمه‌ها و منو", "سنجاق کردن پیام", "سنجاق"),
            new PresetItem("Search", "دکمه‌ها و منو", "جستجو", "جستجو"),

            new PresetItem("SavedMessages", "چت و تب‌ها", "پیام‌های ذخیره‌شده", "پیام‌های ذخیره‌شده"),
            new PresetItem("ArchivedChats", "چت و تب‌ها", "چت‌های آرشیوشده", "گفتگوهای بایگانی‌شده"),
            new PresetItem("Settings", "چت و تب‌ها", "تنظیمات", "تنظیمات"),
            new PresetItem("Contacts", "چت و تب‌ها", "مخاطبین", "مخاطبین"),
            new PresetItem("Calls", "چت و تب‌ها", "تماس‌ها", "تماس‌ها"),
            new PresetItem("Channel", "چت و تب‌ها", "کانال", "کانال"),
            new PresetItem("Group", "چت و تب‌ها", "گروه", "گروه")
    ));

    private static volatile boolean loaded = false;
    private static volatile boolean enabled = false;
    private static volatile Map<String, String> keyOverrides = new ConcurrentHashMap<>();
    private static volatile List<WordRule> wordRules = Collections.emptyList();

    // Runtime index of seen strings so users can search ANY app text and customize it
    private static final ConcurrentHashMap<String, String> seenRuntimeStrings = new ConcurrentHashMap<>();

    private SaragramCustomLanguageManager() {
    }

    private static SharedPreferences getPrefs() {
        Context ctx = ApplicationLoader.applicationContext;
        return ctx == null ? null : ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static void ensureLoaded() {
        if (loaded) return;
        synchronized (SaragramCustomLanguageManager.class) {
            if (loaded) return;
            SharedPreferences p = getPrefs();
            if (p != null) {
                enabled = p.getBoolean(KEY_ENABLED, false);
                ConcurrentHashMap<String, String> map = new ConcurrentHashMap<>();
                try {
                    JSONObject obj = new JSONObject(p.getString(KEY_OVERRIDES, "{}"));
                    Iterator<String> it = obj.keys();
                    while (it.hasNext()) {
                        String k = it.next();
                        String v = obj.optString(k, "");
                        if (!TextUtils.isEmpty(k) && !TextUtils.isEmpty(v) && !isProtectedKey(k)) {
                            map.put(k, v);
                        }
                    }
                } catch (Throwable ignore) {
                }
                keyOverrides = map;

                List<WordRule> rules = new ArrayList<>();
                try {
                    JSONArray arr = new JSONArray(p.getString(KEY_REPLACEMENTS, "[]"));
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject o = arr.optJSONObject(i);
                        if (o == null) continue;
                        String f = o.optString("find", "").trim();
                        String r = o.optString("replace", "").trim();
                        if (!TextUtils.isEmpty(f) && !isProtectedBrandTerm(f)) {
                            rules.add(new WordRule(f, r));
                        }
                    }
                } catch (Throwable ignore) {
                }
                wordRules = rules;
            }
            loaded = true;
        }
    }

    public static boolean isProtectedKey(String key) {
        if (TextUtils.isEmpty(key)) return false;
        if (PROTECTED_KEYS.contains(key)) return true;
        return key.startsWith("about_") || key.startsWith("intro_1_");
    }

    public static boolean isProtectedBrandTerm(String text) {
        if (TextUtils.isEmpty(text)) return false;
        String low = text.toLowerCase(Locale.US);
        return low.contains("saragram") || text.contains("ساراگرام") || text.contains("سارا گرام");
    }

    public static boolean isEnabled() {
        ensureLoaded();
        return enabled;
    }

    public static void setEnabled(boolean value) {
        ensureLoaded();
        enabled = value;
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putBoolean(KEY_ENABLED, value).apply();
    }

    /**
     * Applies user custom language overrides & word rules. Strictly protects Saragram brand strings.
     */
    public static String apply(String key, String value) {
        if (TextUtils.isEmpty(value)) {
            return value;
        }
        if (!TextUtils.isEmpty(key) && !isProtectedKey(key) && seenRuntimeStrings.size() < 2500) {
            if (!isProtectedBrandTerm(value) && value.length() <= 140) {
                seenRuntimeStrings.putIfAbsent(key, value);
            }
        }
        ensureLoaded();
        if (!enabled) {
            return value;
        }
        if (isProtectedKey(key) || isProtectedBrandTerm(value)) {
            return value;
        }
        if (!TextUtils.isEmpty(key)) {
            String direct = keyOverrides.get(key);
            if (!TextUtils.isEmpty(direct)) {
                return direct;
            }
        }
        List<WordRule> rules = wordRules;
        if (rules.isEmpty()) {
            return value;
        }
        String out = value;
        for (int i = 0, n = rules.size(); i < n; i++) {
            WordRule r = rules.get(i);
            if (out.contains(r.find)) {
                out = out.replace(r.find, r.replace);
            }
        }
        return out;
    }

    public static Map<String, String> getKeyOverrides() {
        ensureLoaded();
        return new LinkedHashMap<>(keyOverrides);
    }

    public static boolean setKeyOverride(String key, String customValue) {
        ensureLoaded();
        if (TextUtils.isEmpty(key) || isProtectedKey(key)) return false;
        String val = customValue == null ? "" : customValue.trim();
        if (TextUtils.isEmpty(val)) {
            keyOverrides.remove(key);
        } else {
            keyOverrides.put(key, val);
            enabled = true;
        }
        persist();
        return true;
    }

    public static List<WordRule> getWordRules() {
        ensureLoaded();
        return new ArrayList<>(wordRules);
    }

    public static boolean addWordRule(String find, String replace) {
        ensureLoaded();
        String f = find == null ? "" : find.trim();
        String r = replace == null ? "" : replace.trim();
        if (TextUtils.isEmpty(f) || isProtectedBrandTerm(f)) {
            return false;
        }
        List<WordRule> next = new ArrayList<>();
        for (WordRule old : wordRules) {
            if (!old.find.equals(f)) next.add(old);
        }
        next.add(0, new WordRule(f, r));
        wordRules = next;
        enabled = true;
        persist();
        return true;
    }

    public static void removeWordRule(String find) {
        ensureLoaded();
        List<WordRule> next = new ArrayList<>();
        for (WordRule old : wordRules) {
            if (!old.find.equals(find)) next.add(old);
        }
        wordRules = next;
        persist();
    }

    public static void applyFunPersianPreset() {
        ensureLoaded();
        keyOverrides.put("AccDescrVoiceMessage", "زر زدن");
        keyOverrides.put("RecordingAudio", "در حال زر زدن");
        keyOverrides.put("AreRecordingAudio", "در حال زر زدن");
        keyOverrides.put("Typing", "در حال قصه نوشتن");
        keyOverrides.put("Online", "بیداره");
        keyOverrides.put("SavedMessages", "انباری شخصی");
        addWordRule("ضبط پیام صوتی", "زر زدن");
        enabled = true;
        persist();
    }

    public static void resetAll() {
        ensureLoaded();
        keyOverrides.clear();
        wordRules = Collections.emptyList();
        enabled = false;
        persist();
    }

    public static List<PresetItem> searchKnownStrings(String query) {
        ensureLoaded();
        String q = (query == null ? "" : query.trim().toLowerCase(Locale.ROOT));
        List<PresetItem> out = new ArrayList<>();
        Set<String> added = new HashSet<>();
        for (PresetItem p : POPULAR_ITEMS) {
            if (TextUtils.isEmpty(q)
                    || p.key.toLowerCase(Locale.ROOT).contains(q)
                    || p.labelFa.toLowerCase(Locale.ROOT).contains(q)
                    || p.sampleFa.toLowerCase(Locale.ROOT).contains(q)) {
                out.add(p);
                added.add(p.key);
            }
        }
        if (!TextUtils.isEmpty(q)) {
            for (Map.Entry<String, String> e : seenRuntimeStrings.entrySet()) {
                if (added.contains(e.getKey()) || isProtectedKey(e.getKey())) continue;
                if (e.getKey().toLowerCase(Locale.ROOT).contains(q) || e.getValue().toLowerCase(Locale.ROOT).contains(q)) {
                    out.add(new PresetItem(e.getKey(), "متون برنامه", e.getValue(), e.getValue()));
                    added.add(e.getKey());
                    if (out.size() >= 60) break;
                }
            }
        }
        return out;
    }

    public static int getActiveRulesCount() {
        ensureLoaded();
        return keyOverrides.size() + wordRules.size();
    }

    private static void persist() {
        SharedPreferences p = getPrefs();
        if (p == null) return;
        JSONObject kObj = new JSONObject();
        for (Map.Entry<String, String> e : keyOverrides.entrySet()) {
            try {
                kObj.put(e.getKey(), e.getValue());
            } catch (Throwable ignore) {
            }
        }
        JSONArray rArr = new JSONArray();
        for (WordRule w : wordRules) {
            try {
                JSONObject o = new JSONObject();
                o.put("find", w.find);
                o.put("replace", w.replace);
                rArr.put(o);
            } catch (Throwable ignore) {
            }
        }
        p.edit()
                .putBoolean(KEY_ENABLED, enabled)
                .putString(KEY_OVERRIDES, kObj.toString())
                .putString(KEY_REPLACEMENTS, rArr.toString())
                .apply();
    }

    public static String exportToJsonString() {
        ensureLoaded();
        try {
            JSONObject root = new JSONObject();
            root.put("format", "saragram_custom_lang_v1");
            JSONObject kObj = new JSONObject();
            for (Map.Entry<String, String> e : keyOverrides.entrySet()) {
                kObj.put(e.getKey(), e.getValue());
            }
            root.put("keys", kObj);
            JSONArray rArr = new JSONArray();
            for (WordRule w : wordRules) {
                JSONObject o = new JSONObject();
                o.put("find", w.find);
                o.put("replace", w.replace);
                rArr.put(o);
            }
            root.put("replacements", rArr);
            return root.toString(2);
        } catch (Throwable ignore) {
            return "{}";
        }
    }

    public static boolean exportToUri(Context ctx, Uri uri) {
        if (ctx == null || uri == null) return false;
        try (OutputStream os = ctx.getContentResolver().openOutputStream(uri)) {
            if (os == null) return false;
            os.write(exportToJsonString().getBytes(StandardCharsets.UTF_8));
            os.flush();
            return true;
        } catch (Throwable ignore) {
            return false;
        }
    }

    public static boolean importFromUri(Context ctx, Uri uri) {
        if (ctx == null || uri == null) return false;
        try (InputStream in = ctx.getContentResolver().openInputStream(uri);
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            if (in == null) return false;
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
            return importFromJsonString(out.toString("UTF-8"));
        } catch (Throwable ignore) {
            return false;
        }
    }

    public static boolean importFromJsonString(String raw) {
        if (TextUtils.isEmpty(raw)) return false;
        try {
            JSONObject root = new JSONObject(raw);
            JSONObject keysObj = root.optJSONObject("keys");
            JSONArray repArr = root.optJSONArray("replacements");
            if (keysObj == null && repArr == null) return false;
            ensureLoaded();
            if (keysObj != null) {
                Iterator<String> it = keysObj.keys();
                while (it.hasNext()) {
                    String k = it.next();
                    String v = keysObj.optString(k, "").trim();
                    if (!TextUtils.isEmpty(k) && !TextUtils.isEmpty(v) && !isProtectedKey(k) && !isProtectedBrandTerm(k)) {
                        keyOverrides.put(k, v);
                    }
                }
            }
            if (repArr != null) {
                List<WordRule> next = new ArrayList<>(wordRules);
                for (int i = 0; i < repArr.length(); i++) {
                    JSONObject o = repArr.optJSONObject(i);
                    if (o == null) continue;
                    String f = o.optString("find", "").trim();
                    String r = o.optString("replace", "").trim();
                    if (!TextUtils.isEmpty(f) && !isProtectedBrandTerm(f)) {
                        next.add(new WordRule(f, r));
                    }
                }
                wordRules = next;
            }
            enabled = true;
            persist();
            return true;
        } catch (Throwable ignore) {
            return false;
        }
    }
}

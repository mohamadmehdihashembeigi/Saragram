package org.telegram.saragram;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.LocaleController;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Multilingual Custom Language Engine allowing users to apply playful theme packs that
 * dynamically adapt to whichever Telegram interface language is active (Persian, English,
 * Arabic, Turkish, Russian, Spanish, French, German, plus graceful native-language preservation
 * for all other locales) alongside per-key overrides, global word rules, and JSON packs,
 * while strictly locking all Saragram branding.
 */
public final class SaragramCustomLanguageManager {

    private static final String PREFS = "saragram_custom_language";
    private static final String KEY_ENABLED = "enabled";
    private static final String KEY_OVERRIDES = "key_overrides_json";
    private static final String KEY_REPLACEMENTS = "word_replacements_json";
    private static final String KEY_ACTIVE_PACK = "active_pack_id";

    public static final String PACK_NONE = "";
    public static final String PACK_PANDA = "panda";
    public static final String PACK_MEOWI = "meowi";
    public static final String PACK_JUJU = "juju";
    public static final String PACK_FUN = "fun";
    public static final String PACK_PIRATE = "pirate";
    public static final String PACK_ROBOT = "robot";
    public static final String PACK_ROYAL = "royal";
    public static final String PACK_GAMER = "gamer";

    private static final Set<String> PROTECTED_KEYS = new HashSet<>(Arrays.asList(
            "AppName", "AppNameBeta", "Page1Title", "app_name",
            "settings_title", "about_footer_fmt", "intro_1_title",
            "NotificationHiddenName", "NotificationHiddenChatName", "SecretChatName"
    ));

    private static final ConcurrentHashMap<Integer, String> RES_NAME_CACHE = new ConcurrentHashMap<>();
    private static final String NO_RES_NAME = "";

    public static final class FunPackInfo {
        public final String id;
        public final String titleFa;
        public final String titleEn;
        public final String descFa;
        public final String descEn;

        public FunPackInfo(String id, String titleFa, String titleEn, String descFa, String descEn) {
            this.id = id;
            this.titleFa = titleFa;
            this.titleEn = titleEn;
            this.descFa = descFa;
            this.descEn = descEn;
        }

        public String getTitle() {
            return SaragramStrings.isPersian() ? titleFa : titleEn;
        }

        public String getDesc() {
            return SaragramStrings.isPersian() ? descFa : descEn;
        }
    }

    public static final List<FunPackInfo> BUILTIN_PACKS = Collections.unmodifiableList(Arrays.asList(
            new FunPackInfo(PACK_PANDA, "پک پاندایی", "Panda Pack", "تنبلی بامزه، بامبو، غُرغُر و چرت پاندایی", "Playful bamboo-munching, sleepy panda humor"),
            new FunPackInfo(PACK_MEOWI, "پک میویی (پیشی)", "Meowi (Cat) Pack", "میو میو، پنجه‌کشی و کلبه پیشی‌ها", "Playful purrs, paws, and cat-lover lingo"),
            new FunPackInfo(PACK_JUJU, "پک جوجویی", "Juju (Chick) Pack", "جیک‌جیک، نوک زدن و آشیانه جوجه‌ها", "Chirpy, pecking, cozy nest lingo"),
            new FunPackInfo(PACK_PIRATE, "پک دزد دریایی", "Pirate Pack", "کاپیتان، نقشه گنج، شلیک توپ و عرشه کشتی", "Ahoy captain, treasure maps, and ship deck vibes"),
            new FunPackInfo(PACK_ROBOT, "پک رباتی و فضایی", "Robot & Space Pack", "سیگنال صوتی، پردازش کوانتومی و سفینه فضایی", "Cybernetic signals, warp send, and orbital deck"),
            new FunPackInfo(PACK_ROYAL, "پک شاهانه و درباری", "Royal Court Pack", "فرمان همایونی، پیک شاهی و خزانه دربار", "Royal decrees, court couriers, and palace vaults"),
            new FunPackInfo(PACK_GAMER, "پک گیمری", "Gamer Pack", "ویس چت اسکواد، لابی، لوت و GG", "Squad voice comms, lobby chat, loot chest & GG"),
            new FunPackInfo(PACK_FUN, "پک طنز کلاسیک", "Classic Fun Pack", "زر زدن، قصه نوشتن و انباری شخصی", "Witty banter, novel-writing, and secret attic")
    ));

    public static final class PresetItem {
        public final String key;
        public final String categoryFa;
        public final String categoryEn;
        public final String labelFa;
        public final String labelEn;
        public final String sampleFa;
        public final String sampleEn;

        public PresetItem(String key, String categoryFa, String categoryEn, String labelFa, String labelEn, String sampleFa, String sampleEn) {
            this.key = key;
            this.categoryFa = categoryFa;
            this.categoryEn = categoryEn;
            this.labelFa = labelFa;
            this.labelEn = labelEn;
            this.sampleFa = sampleFa;
            this.sampleEn = sampleEn;
        }

        public String getCategory() {
            return SaragramStrings.isPersian() ? categoryFa : categoryEn;
        }

        public String getLabel() {
            return SaragramStrings.isPersian() ? labelFa : labelEn;
        }

        public String getSample() {
            return SaragramStrings.isPersian() ? sampleFa : sampleEn;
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
            new PresetItem("AccDescrVoiceMessage", "صدا و ویس", "Voice & Audio", "دکمه ضبط پیام صوتی", "Voice record button", "ضبط پیام صوتی", "Record voice message"),
            new PresetItem("RecordingAudio", "صدا و ویس", "Voice & Audio", "وضعیت در حال ضبط ویس", "Recording voice status", "در حال ضبط پیام صوتی", "recording voice message"),
            new PresetItem("AreRecordingAudio", "صدا و ویس", "Voice & Audio", "وضعیت چند نفر در حال ضبط ویس", "Multiple recording voice", "در حال ضبط پیام صوتی", "recording voice messages"),
            new PresetItem("RecordingRound", "صدا و ویس", "Voice & Audio", "وضعیت ضبط ویدیومسیج", "Recording video message", "در حال ضبط پیام ویدیویی", "recording video message"),
            new PresetItem("SlideToCancel", "صدا و ویس", "Voice & Audio", "متن لغو ضبط ویس", "Slide to cancel text", "برای لغو بکشید", "Slide to cancel"),
            new PresetItem("AttachAudio", "صدا و ویس", "Voice & Audio", "عنوان پیام صوتی", "Voice message label", "پیام صوتی", "Voice message"),

            new PresetItem("Typing", "وضعیت و آنلاین", "Status & Online", "وضعیت در حال نوشتن", "Typing status", "در حال نوشتن", "typing"),
            new PresetItem("IsTyping", "وضعیت و آنلاین", "Status & Online", "وضعیت فلانی در حال نوشتن", "Someone is typing", "در حال نوشتن...", "is typing..."),
            new PresetItem("Online", "وضعیت و آنلاین", "Status & Online", "برچسب آنلاین", "Online badge", "آنلاین", "online"),
            new PresetItem("Lately", "وضعیت و آنلاین", "Status & Online", "آخرین بازدید به تازگی", "Last seen recently", "آخرین بازدید به تازگی", "last seen recently"),
            new PresetItem("SendingFile", "وضعیت و آنلاین", "Status & Online", "در حال ارسال فایل", "Sending file status", "در حال ارسال فایل", "sending file"),
            new PresetItem("SendingPhoto", "وضعیت و آنلاین", "Status & Online", "در حال ارسال عکس", "Sending photo status", "در حال ارسال عکس", "sending photo"),
            new PresetItem("SendingVideo", "وضعیت و آنلاین", "Status & Online", "در حال ارسال ویدیو", "Sending video status", "در حال ارسال ویدیو", "sending video"),

            new PresetItem("Send", "دکمه‌ها و منو", "Buttons & Actions", "دکمه ارسال", "Send button", "ارسال", "Send"),
            new PresetItem("Message", "دکمه‌ها و منو", "Buttons & Actions", "کادر نوشتن پیام", "Message input hint", "پیام", "Message"),
            new PresetItem("Reply", "دکمه‌ها و منو", "Buttons & Actions", "دکمه پاسخ (ریپلای)", "Reply button", "پاسخ", "Reply"),
            new PresetItem("Forward", "دکمه‌ها و منو", "Buttons & Actions", "دکمه فوروارد", "Forward button", "هدایت", "Forward"),
            new PresetItem("Copy", "دکمه‌ها و منو", "Buttons & Actions", "دکمه کپی", "Copy button", "کپی", "Copy"),
            new PresetItem("Edit", "دکمه‌ها و منو", "Buttons & Actions", "دکمه ویرایش", "Edit button", "ویرایش", "Edit"),
            new PresetItem("Delete", "دکمه‌ها و منو", "Buttons & Actions", "دکمه حذف", "Delete button", "حذف", "Delete"),
            new PresetItem("PinMessage", "دکمه‌ها و منو", "Buttons & Actions", "سنجاق کردن پیام", "Pin message", "سنجاق", "Pin"),
            new PresetItem("Search", "دکمه‌ها و منو", "Buttons & Actions", "جستجو", "Search", "جستجو", "Search"),

            new PresetItem("SavedMessages", "چت و تب‌ها", "Chats & Navigation", "پیام‌های ذخیره‌شده", "Saved Messages", "پیام‌های ذخیره‌شده", "Saved Messages"),
            new PresetItem("ArchivedChats", "چت و تب‌ها", "Chats & Navigation", "چت‌های آرشیوشده", "Archived Chats", "گفتگوهای بایگانی‌شده", "Archived Chats"),
            new PresetItem("Settings", "چت و تب‌ها", "Chats & Navigation", "تنظیمات", "Settings", "تنظیمات", "Settings"),
            new PresetItem("Contacts", "چت و تب‌ها", "Chats & Navigation", "مخاطبین", "Contacts", "مخاطبین", "Contacts"),
            new PresetItem("Calls", "چت و تب‌ها", "Chats & Navigation", "تماس‌ها", "Calls", "تماس‌ها", "Calls"),
            new PresetItem("Channel", "چت و تب‌ها", "Chats & Navigation", "کانال", "Channel", "کانال", "Channel"),
            new PresetItem("Group", "چت و تب‌ها", "Chats & Navigation", "گروه", "Group", "گروه", "Group")
    ));

    private static volatile boolean loaded = false;
    private static volatile boolean enabled = false;
    private static volatile String activePackId = PACK_NONE;
    private static volatile Map<String, String> keyOverrides = new ConcurrentHashMap<>();
    private static volatile List<WordRule> wordRules = Collections.emptyList();

    private static volatile String cachedPackLangKey = "";
    private static volatile Map<String, String> cachedPackMap = Collections.emptyMap();
    private static volatile List<WordRule> cachedPackRules = Collections.emptyList();

    private static final ConcurrentHashMap<String, String> seenRuntimeStrings = new ConcurrentHashMap<>();

    private SaragramCustomLanguageManager() {
    }

    private static SharedPreferences getPrefs() {
        Context ctx = ApplicationLoader.applicationContext;
        return ctx == null ? null : ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static String resolveKeyName(String key, int stringRes) {
        if (!TextUtils.isEmpty(key)) {
            return key;
        }
        if (stringRes == 0) {
            return null;
        }
        String cached = RES_NAME_CACHE.get(stringRes);
        if (cached != null) {
            return cached.isEmpty() ? null : cached;
        }
        String resolved = NO_RES_NAME;
        try {
            Context ctx = ApplicationLoader.applicationContext;
            if (ctx != null && ctx.getResources() != null) {
                String entry = ctx.getResources().getResourceEntryName(stringRes);
                if (!TextUtils.isEmpty(entry)) {
                    resolved = entry;
                }
            }
        } catch (Throwable ignore) {
        }
        RES_NAME_CACHE.put(stringRes, resolved);
        return resolved.isEmpty() ? null : resolved;
    }

    public static String getActiveLanguageCode() {
        try {
            LocaleController lc = LocaleController.getInstance();
            if (lc != null) {
                LocaleController.LocaleInfo info = lc.getCurrentLocaleInfo();
                if (info != null) {
                    String c = firstSupportedOrRaw(info.shortName, info.pluralLangCode, info.baseLangCode);
                    if (!TextUtils.isEmpty(c)) {
                        return c;
                    }
                }
                Locale loc = lc.getCurrentLocale();
                if (loc != null && !TextUtils.isEmpty(loc.getLanguage())) {
                    return baseLang(loc.getLanguage());
                }
            }
        } catch (Throwable ignore) {
        }
        Locale def = Locale.getDefault();
        return def != null && !TextUtils.isEmpty(def.getLanguage()) ? baseLang(def.getLanguage()) : "en";
    }

    private static String firstSupportedOrRaw(String... codes) {
        String firstNonEmpty = null;
        for (String raw : codes) {
            if (TextUtils.isEmpty(raw)) continue;
            String b = baseLang(raw);
            if (firstNonEmpty == null) firstNonEmpty = b;
            if (isRichSupportedLang(b)) {
                return b;
            }
        }
        return firstNonEmpty;
    }

    private static String baseLang(String raw) {
        if (TextUtils.isEmpty(raw)) return "en";
        String lower = raw.trim().toLowerCase(Locale.US);
        int sep = lower.indexOf('_');
        if (sep < 0) sep = lower.indexOf('-');
        return sep > 0 ? lower.substring(0, sep) : lower;
    }

    private static boolean isRichSupportedLang(String code) {
        return "fa".equals(code) || "en".equals(code) || "ar".equals(code)
                || "tr".equals(code) || "ru".equals(code) || "es".equals(code)
                || "fr".equals(code) || "de".equals(code);
    }

    private static String normalizeFa(String s) {
        if (TextUtils.isEmpty(s)) return "";
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0, n = s.length(); i < n; i++) {
            char c = s.charAt(i);
            if (c == '\u064A' || c == '\u0649') {
                sb.append('\u06CC');
            } else if (c == '\u0643') {
                sb.append('\u06A9');
            } else if (c == '\u200C' || c == '\u200D' || c == '\u0640' || (c >= '\u064B' && c <= '\u065F')) {
                continue;
            } else {
                sb.append(Character.toLowerCase(c));
            }
        }
        return sb.toString();
    }

    private static void ensureLoaded() {
        if (loaded) return;
        synchronized (SaragramCustomLanguageManager.class) {
            if (loaded) return;
            SharedPreferences p = getPrefs();
            if (p != null) {
                enabled = p.getBoolean(KEY_ENABLED, false);
                activePackId = p.getString(KEY_ACTIVE_PACK, PACK_NONE);
                if (activePackId == null) activePackId = PACK_NONE;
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
        String norm = normalizeFa(text);
        String compact = norm.replace(" ", "");
        return compact.contains("saragram")
                || compact.contains("telegram")
                || compact.contains("ساراگرام")
                || compact.contains("تلگرام")
                || compact.equals("سارا")
                || compact.equals("گرام")
                || compact.equals("sara")
                || compact.equals("gram");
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

    public static String getActivePackId() {
        ensureLoaded();
        return activePackId;
    }

    public static String getActivePackTitle() {
        ensureLoaded();
        for (FunPackInfo info : BUILTIN_PACKS) {
            if (info.id.equals(activePackId)) {
                return info.getTitle();
            }
        }
        return "";
    }

    public static String apply(String key, String value) {
        return apply(key, 0, value);
    }

    public static String apply(String key, int stringRes, String value) {
        if (TextUtils.isEmpty(value)) {
            return value;
        }
        ensureLoaded();
        String resolvedKey = (enabled || !TextUtils.isEmpty(key) || seenRuntimeStrings.size() < 2500)
                ? resolveKeyName(key, stringRes)
                : null;
        if (!TextUtils.isEmpty(resolvedKey) && !isProtectedKey(resolvedKey) && seenRuntimeStrings.size() < 2500) {
            if (!isProtectedBrandTerm(value) && value.length() <= 140) {
                seenRuntimeStrings.putIfAbsent(resolvedKey, value);
            }
        }
        if (!enabled) {
            return value;
        }
        if (isProtectedKey(resolvedKey) || isProtectedBrandTerm(value)) {
            return value;
        }

        // 1) User's explicit manual key overrides always take top priority
        if (!TextUtils.isEmpty(resolvedKey)) {
            String direct = keyOverrides.get(resolvedKey);
            if (!TextUtils.isEmpty(direct) && !isProtectedBrandTerm(direct)) {
                return adaptFormatPlaceholders(value, direct);
            }
        }

        // 2) Active dynamic multilingual fun pack (automatically follows active Telegram language!)
        String packId = activePackId;
        if (!TextUtils.isEmpty(packId)) {
            String lang = getActiveLanguageCode();
            ensurePackCache(packId, lang);
            if (!TextUtils.isEmpty(resolvedKey)) {
                String packVal = cachedPackMap.get(resolvedKey);
                if (!TextUtils.isEmpty(packVal) && !isProtectedBrandTerm(packVal)) {
                    return adaptFormatPlaceholders(value, packVal);
                }
                // For any other Telegram language outside our 8 full tables, keep the user's native
                // text intact and playfully flavor key live chat actions without overwriting their language.
                if (!isRichSupportedLang(lang)) {
                    String flavored = applyUniversalNativeFlavor(packId, resolvedKey, value);
                    if (flavored != null) {
                        return flavored;
                    }
                }
            }
            List<WordRule> pRules = cachedPackRules;
            if (!pRules.isEmpty()) {
                String out = applyWordRuleList(value, pRules);
                if (!out.equals(value)) {
                    return out;
                }
            }
        }

        // 3) User's manual global word replacement rules
        List<WordRule> rules = wordRules;
        if (rules.isEmpty()) {
            return value;
        }
        return applyWordRuleList(value, rules);
    }

    private static String applyUniversalNativeFlavor(String packId, String key, String nativeValue) {
        if (TextUtils.isEmpty(nativeValue) || nativeValue.length() > 64) {
            return null;
        }
        if (!("Typing".equals(key) || "IsTyping".equals(key) || "RecordingAudio".equals(key)
                || "Online".equals(key) || "Send".equals(key) || "SavedMessages".equals(key))) {
            return null;
        }
        String tag;
        switch (packId) {
            case PACK_PANDA: tag = " (Panda)"; break;
            case PACK_MEOWI: tag = " (Meow)"; break;
            case PACK_JUJU: tag = " (Chirp)"; break;
            case PACK_PIRATE: tag = " (Ahoy)"; break;
            case PACK_ROBOT: tag = " [SYS]"; break;
            case PACK_ROYAL: tag = " (Royal)"; break;
            case PACK_GAMER: tag = " [GG]"; break;
            default: return null;
        }
        if (nativeValue.contains(tag)) return null;
        return nativeValue + tag;
    }

    private static String applyWordRuleList(String value, List<WordRule> rules) {
        String out = value;
        for (int i = 0, n = rules.size(); i < n; i++) {
            WordRule r = rules.get(i);
            if (isProtectedBrandTerm(r.find)) continue;
            if (out.contains(r.find)) {
                out = out.replace(r.find, r.replace);
            } else {
                String replaced = replaceNormalized(out, r.find, r.replace);
                if (replaced != null) {
                    out = replaced;
                }
            }
        }
        return out;
    }

    private static void ensurePackCache(String packId, String lang) {
        String cacheKey = packId + ":" + lang;
        if (cacheKey.equals(cachedPackLangKey)) {
            return;
        }
        synchronized (SaragramCustomLanguageManager.class) {
            if (cacheKey.equals(cachedPackLangKey)) {
                return;
            }
            Map<String, String> map = buildPackTable(packId, lang);
            List<WordRule> rules = buildPackWordRules(packId, lang, map);
            cachedPackMap = map;
            cachedPackRules = rules;
            cachedPackLangKey = cacheKey;
        }
    }

    private static List<WordRule> buildPackWordRules(String packId, String lang, Map<String, String> map) {
        if (map == null || map.isEmpty()) return Collections.emptyList();
        List<WordRule> list = new ArrayList<>();
        String typing = map.get("Typing");
        String recAudio = map.get("RecordingAudio");
        String voiceBtn = map.get("AccDescrVoiceMessage");
        if ("fa".equals(lang)) {
            if (!TextUtils.isEmpty(typing)) list.add(new WordRule("در حال نوشتن", typing));
            if (!TextUtils.isEmpty(recAudio)) list.add(new WordRule("در حال ضبط پیام صوتی", recAudio));
            if (!TextUtils.isEmpty(voiceBtn)) list.add(new WordRule("ضبط پیام صوتی", voiceBtn));
        } else if ("en".equals(lang)) {
            if (!TextUtils.isEmpty(recAudio)) list.add(new WordRule("recording voice message", recAudio));
            if (!TextUtils.isEmpty(voiceBtn)) list.add(new WordRule("Record voice message", voiceBtn));
        } else if ("ar".equals(lang)) {
            if (!TextUtils.isEmpty(typing)) list.add(new WordRule("يكتب", typing));
            if (!TextUtils.isEmpty(recAudio)) list.add(new WordRule("يسجل رسالة صوتية", recAudio));
        } else if ("tr".equals(lang)) {
            if (!TextUtils.isEmpty(typing)) list.add(new WordRule("yazıyor", typing));
            if (!TextUtils.isEmpty(recAudio)) list.add(new WordRule("sesli mesaj kaydediyor", recAudio));
        } else if ("ru".equals(lang)) {
            if (!TextUtils.isEmpty(typing)) list.add(new WordRule("печатает", typing));
            if (!TextUtils.isEmpty(recAudio)) list.add(new WordRule("записывает голосовое", recAudio));
        }
        return list;
    }

    private static Map<String, String> buildPackTable(String packId, String lang) {
        if (!isRichSupportedLang(lang)) {
            return Collections.emptyMap();
        }
        Map<String, String> m = new HashMap<>(48);
        switch (packId) {
            case PACK_PANDA: fillPandaPack(m, lang); break;
            case PACK_MEOWI: fillMeowiPack(m, lang); break;
            case PACK_JUJU: fillJujuPack(m, lang); break;
            case PACK_PIRATE: fillPiratePack(m, lang); break;
            case PACK_ROBOT: fillRobotPack(m, lang); break;
            case PACK_ROYAL: fillRoyalPack(m, lang); break;
            case PACK_GAMER: fillGamerPack(m, lang); break;
            case PACK_FUN: fillClassicFunPack(m, lang); break;
            default: break;
        }
        return m;
    }

    private static void putCorePack(
            Map<String, String> m,
            String voiceBtn, String recAudio, String isRecAudio, String recRound, String slideCancel, String attachAudio,
            String typing, String isTyping, String areTyping, String online, String lately,
            String sendFile, String sendPhoto, String sendVideo,
            String send, String msgHint, String reply, String forward, String copy, String edit, String del, String pin, String search,
            String saved, String archived, String settings, String contacts, String calls, String channel, String group
    ) {
        m.put("AccDescrVoiceMessage", voiceBtn);
        m.put("RecordingAudio", recAudio);
        m.put("AreRecordingAudio", recAudio);
        m.put("IsRecordingAudio", isRecAudio);
        m.put("RecordingRound", recRound);
        m.put("SlideToCancel", slideCancel);
        m.put("AttachAudio", attachAudio);
        m.put("Typing", typing);
        m.put("IsTyping", isTyping);
        m.put("IsTypingGroup", isTyping);
        m.put("AreTyping", areTyping);
        m.put("Online", online);
        m.put("Lately", lately);
        m.put("SendingFile", sendFile);
        m.put("SendingPhoto", sendPhoto);
        m.put("SendingVideo", sendVideo);
        m.put("Send", send);
        m.put("Message", msgHint);
        m.put("Reply", reply);
        m.put("Forward", forward);
        m.put("Copy", copy);
        m.put("Edit", edit);
        m.put("Delete", del);
        m.put("PinMessage", pin);
        m.put("Search", search);
        m.put("SavedMessages", saved);
        m.put("ArchivedChats", archived);
        m.put("Settings", settings);
        m.put("Contacts", contacts);
        m.put("Calls", calls);
        m.put("Channel", channel);
        m.put("Group", group);
    }

    private static void fillPandaPack(Map<String, String> m, String lang) {
        switch (lang) {
            case "fa":
                putCorePack(m,
                        "غُرغُر پاندایی", "در حال غُرغُر پاندایی", "%1$s در حال غُرغُر پاندایی است", "در حال فیلم پاندایی گرفتن", "برای چرت زدن و لغو بکش", "ویس پاندایی",
                        "در حال بامبو جویدن و نوشتن", "%1$s در حال بامبو جویدن و نوشتن است", "%1$s در حال بامبو جویدن هستند", "بیدار پای بامبو", "تازه از چرت پاندایی پرید",
                        "در حال قل دادن فایل", "در حال فرستادن عکس پاندایی", "در حال فرستادن فیلم پاندایی",
                        "قل بده بفرست", "یه بامبو بنویس...", "پاسخ پاندایی", "هدایت به پاندای دیگه", "کپی با پنجه پاندا", "اصلاح بامبویی", "قورت دادن و حذف", "سنجاق روی ساقه بامبو", "بو کشیدن دنبال بامبو",
                        "انبار بامبوهای مخفی", "غار خواب زمستانی", "تنظیمات جنگل بامبو", "پانداهای من", "تماس بامبویی", "بامبوستان بزرگ", "پاتوق پانداها");
                break;
            case "ar":
                putCorePack(m,
                        "همهمة الباندا", "يهمهم مثل الباندا", "%1$s يهمهم مثل الباندا", "يسجل فيديو الباندا", "اسحب للقيلولة والإلغاء", "صوت الباندا",
                        "يمضغ الخيزران ويكتب", "%1$s يمضغ الخيزران ويكتب", "%1$s يمضغون الخيزران ويكتبون", "مستيقظ مع الخيزران", "أخذ قيلولة باندا مؤخراً",
                        "يدحرج ملفاً", "يرسل صورة باندا", "يرسل فيديو باندا",
                        "دحرج وأرسل", "اكتب ملاحظة خيزران...", "رد الباندا", "تحويل لباندا آخر", "نسخ بمخلب الباندا", "تعديل خيزراني", "ابتلاع وحذف", "تثبيت على غصن الخيزران", "البحث عن الخيزران",
                        "مخبأ الخيزران السري", "كهف القيلولة", "إعدادات غابة الخيزران", "أصدقاء الباندا", "مكالمات الباندا", "غابة الباندا الكبرى", "شلة الباندا");
                break;
            case "tr":
                putCorePack(m,
                        "Panda homurtusu", "panda gibi homurdanıyor", "%1$s panda gibi homurdanıyor", "panda videosu çekiyor", "Uyumak ve iptal için kaydır", "Panda sesi",
                        "bambu kemirip yazıyor", "%1$s bambu kemirip yazıyor", "%1$s bambu kemirip yazıyorlar", "bambu başında uyanık", "az önce panda uykusundaydı",
                        "dosya yuvarlıyor", "panda fotoğrafı gönderiyor", "panda videosu gönderiyor",
                        "Yuvarla Gönder", "Bir bambu notu yaz...", "Panda yanıtı", "Başka pandaya ilet", "Patiyle kopyala", "Bambu düzenle", "Yut ve sil", "Bambuya sabitle", "Bambu ara",
                        "Gizli Bambu Deposu", "Kış Uykusu Mağarası", "Bambu Ormanı Ayarları", "Pandalarım", "Panda Aramaları", "Büyük Bambu Ormanı", "Panda Ekibi");
                break;
            case "ru":
                putCorePack(m,
                        "Панда-ворчание", "ворчит как панда", "%1$s ворчит как панда", "снимает панда-кружок", "Смахните для отмены и сна", "Голос панды",
                        "жуёт бамбук и пишет", "%1$s жуёт бамбук и пишет", "%1$s жуют бамбук и пишут", "бодрствует с бамбуком", "недавно дремал как панда",
                        "катит файл", "шлёт фото панды", "шлёт видео панды",
                        "Катить и отправить", "Напишите про бамбук...", "Ответ панды", "Переслать другой панде", "Копировать лапкой", "Править бамбук", "Слопать и удалить", "Прикрепить к бамбуку", "Искать бамбук",
                        "Тайник с бамбуком", "Пещера для сна", "Настройки бамбуковой рощи", "Мои панды", "Звонки панд", "Большая роща панд", "Тусовка панд");
                break;
            case "es":
                putCorePack(m,
                        "Gruñido panda", "gruñendo como panda", "%1$s está gruñendo como panda", "grabando video panda", "Desliza para siesta y cancelar", "Audio panda",
                        "masticando bambú y escribiendo", "%1$s mastica bambú y escribe", "%1$s mastican bambú", "despierto con bambú", "tomó una siesta panda hace poco",
                        "rodando archivo", "enviando foto panda", "enviando video panda",
                        "Rodar y enviar", "Escribe una nota de bambú...", "Respuesta panda", "Reenviar a otro panda", "Copiar con patita", "Editar bambú", "Devorar y borrar", "Fijar en el bambú", "Olfatear bambú",
                        "Escondite de bambú", "Cueva de siesta", "Ajustes del bosque de bambú", "Mis pandas", "Llamadas panda", "Gran bosque de bambú", "Club de pandas");
                break;
            case "fr":
                putCorePack(m,
                        "Grognement panda", "grogne comme un panda", "%1$s grogne comme un panda", "filme une vidéo panda", "Glisser pour sieste et annuler", "Vocal panda",
                        "grignote du bambou et écrit", "%1$s grignote du bambou et écrit", "%1$s grignotent du bambou", "réveillé avec du bambou", "vient de faire une sieste panda",
                        "fait rouler un fichier", "envoie une photo panda", "envoie une vidéo panda",
                        "Rouler et envoyer", "Écris un mot bambou...", "Réponse panda", "Transférer à un panda", "Copier à la patte", "Retoucher bambou", "Croquer et supprimer", "Épingler sur le bambou", "Chercher du bambou",
                        "Réserve secrète de bambou", "Grotte d'hibernation", "Réglages de la bambouseraie", "Mes pandas", "Appels panda", "Grande bambouseraie", "Tribu des pandas");
                break;
            case "de":
                putCorePack(m,
                        "Panda-Brummen", "brummt wie ein Panda", "%1$s brummt wie ein Panda", "filmt ein Panda-Video", "Zum Nickerchen & Abbrechen wischen", "Panda-Sprachnotiz",
                        "kaut Bambus und tippt", "%1$s kaut Bambus und tippt", "%1$s kauen Bambus", "wach beim Bambus", "machte gerade ein Panda-Nickerchen",
                        "rollt eine Datei", "sendet ein Panda-Foto", "sendet ein Panda-Video",
                        "Rollen & Senden", "Bambus-Notiz schreiben...", "Panda-Antwort", "An anderen Panda senden", "Mit Pfote kopieren", "Bambus bearbeiten", "Wegknabbern & löschen", "Am Bambus anpinnen", "Nach Bambus schnüffeln",
                        "Geheimes Bambuslager", "Schlafhöhle", "Bambuswald-Einstellungen", "Meine Pandas", "Panda-Anrufe", "Großer Bambuswald", "Panda-Runde");
                break;
            default: // en
                putCorePack(m,
                        "Panda grumble", "panda grumbling", "%1$s is panda grumbling", "recording a panda clip", "Slide to nap & cancel", "Panda Voice",
                        "munching bamboo & typing", "%1$s is munching bamboo & typing", "%1$s are munching bamboo", "awake with bamboo", "just took a panda nap",
                        "rolling a file over", "sending a panda snap", "sending a panda clip",
                        "Roll & Send", "Write a bamboo note...", "Panda Reply", "Pass to another panda", "Paw Copy", "Bamboo Edit", "Munch & Delete", "Pin to Bamboo", "Sniff for Bamboo",
                        "Secret Bamboo Stash", "Hibernation Cave", "Bamboo Forest Settings", "My Pandas", "Bamboo Calls", "Great Bamboo Grove", "Panda Hangout");
                break;
        }
    }

    private static void fillMeowiPack(Map<String, String> m, String lang) {
        switch (lang) {
            case "fa":
                putCorePack(m,
                        "میو میو کردن", "در حال میو میو کردن", "%1$s در حال میو میو کردن است", "در حال فیلم گربه‌ای گرفتن", "برای قهر کردن بکش", "ویس پیشی",
                        "در حال پنجه‌کشی", "%1$s در حال پنجه‌کشی است", "%1$s در حال پنجه‌کشی هستند", "بیدار و سرحال", "چرت زده به تازگی",
                        "در حال آوردن فایل پیشی", "در حال فرستادن عکس پیشی", "در حال فرستادن فیلم پیشی",
                        "بفرست میو", "یه میو بنویس...", "پاسخ میویی", "هدایت به پیشی دیگه", "کپی پنجه‌ای", "ویرایش میویی", "قهر و حذف", "سنجاق روی درختچه", "بو کشیدن و جستجو",
                        "لانه شخصی پیشی", "چت‌های زیر مبل", "تنظیمات کلبه پیشی", "پیشی‌های من", "میو تلفنی", "کلبه بزرگ پیشی‌ها", "دورهمی پیشی‌ها");
                break;
            case "ar":
                putCorePack(m,
                        "مواء صوتي", "يموء الآن", "%1$s يموء الآن", "يصور فيديو قطط", "اسحب للزعل والإلغاء", "صوت القطة",
                        "يخربش ويكتب", "%1$s يخربش ويكتب", "%1$s يخربشون ويكتبون", "صاحي ونشيط", "غفا قليلاً مؤخراً",
                        "يحضر ملفاً للقطة", "يرسل صورة قطة", "يرسل فيديو قطة",
                        "أرسل مياو", "اكتب مياو...", "رد قططي", "تحويل لقطة أخرى", "نسخ بالمخلب", "تعديل مياو", "زعل وحذف", "تثبيت على الشجرة", "شمشم وبحث",
                        "عش القطة الشخصي", "محادثات تحت الأريكة", "إعدادات بيت القطة", "قططي", "مكالمات مياو", "بيت القطط الكبير", "تجمع القطط");
                break;
            case "tr":
                putCorePack(m,
                        "Miyavlamak", "miyavlıyor", "%1$s miyavlıyor", "kedi videosu çekiyor", "Küsmek ve iptal için kaydır", "Pisi sesi",
                        "patiyle yazıyor", "%1$s patiyle yazıyor", "%1$s patiyle yazıyorlar", "uyanık ve mırlıyor", "az önce kestirdi",
                        "dosya getiriyor", "kedi fotoğrafı gönderiyor", "kedi videosu gönderiyor",
                        "Miyav Gönder", "Bir miyav yaz...", "Miyav yanıtı", "Başka kediye ilet", "Patiyle kopyala", "Miyav düzenle", "Küs ve sil", "Tırmalama ağacına sabitle", "Koklayıp ara",
                        "Kişisel Kedi Yuvası", "Koltuk Altı Sohbetleri", "Kedi Evi Ayarları", "Kedilerim", "Miyav Aramaları", "Büyük Kedi Kulübü", "Kedi Buluşması");
                break;
            case "ru":
                putCorePack(m,
                        "Мяукнуть", "мяукает", "%1$s мяукает", "снимает кошачье видео", "Смахните, чтобы обидеться", "Голос котика",
                        "царапает сообщение", "%1$s царапает сообщение", "%1$s царапают сообщения", "бодрствует и мурчит", "недавно дремал",
                        "несёт файл в зубах", "шлёт фото котика", "шлёт видео котика",
                        "Отправить мяу", "Напиши мяу...", "Мяу-ответ", "Переслать другому котику", "Копировать лапкой", "Править мяу", "Обидеться и удалить", "Прикрепить к когтеточке", "Вынюхать и найти",
                        "Личная лежанка", "Чаты под диваном", "Настройки кошачьего домика", "Мои котики", "Мяу-звонки", "Большой клуб котиков", "Тусовка котиков");
                break;
            case "es":
                putCorePack(m,
                        "Maullar", "maullando", "%1$s está maullando", "grabando video gatuno", "Desliza para cancelar", "Voz de michi",
                        "tecleando con patitas", "%1$s teclea con patitas", "%1$s teclean con patitas", "despierto y ronroneando", "tomó una siesta gatuna",
                        "trayendo un archivo", "enviando foto michi", "enviando video michi",
                        "Enviar miau", "Escribe un miau...", "Respuesta miau", "Reenviar a otro michi", "Copiar con patita", "Editar miau", "Arañar y borrar", "Fijar en el rascador", "Olfatear y buscar",
                        "Camita personal", "Chats bajo el sofá", "Ajustes del refugio michi", "Mis michis", "Llamadas miau", "Gran club de michis", "Reunión gatuna");
                break;
            case "fr":
                putCorePack(m,
                        "Miauler", "miaule", "%1$s miaule", "filme une vidéo féline", "Glisser pour bouder et annuler", "Vocal minou",
                        "tapote avec ses pattes", "%1$s tapote avec ses pattes", "%1$s tapotent avec leurs pattes", "réveillé et ronronne", "vient de faire une sieste",
                        "apporte un fichier", "envoie une photo minou", "envoie une vidéo minou",
                        "Envoyer miaou", "Écris un miaou...", "Réponse miaou", "Transférer à un minou", "Copier à la patte", "Éditer miaou", "Griffer et supprimer", "Épingler sur l'arbre à chat", "Renifler et chercher",
                        "Panier personnel", "Chats sous le canapé", "Réglages du nid minou", "Mes minous", "Appels miaou", "Grand repaire des chats", "Club des minous");
                break;
            case "de":
                putCorePack(m,
                        "Miauen", "miaut gerade", "%1$s miaut gerade", "nimmt Katzenvideo auf", "Zum Abbrechen wischen", "Miez-Sprachnotiz",
                        "tippt mit Pfoten", "%1$s tippt mit Pfoten", "%1$s tippen mit Pfoten", "wach und schnurrt", "machte gerade ein Katzenschläfchen",
                        "bringt eine Datei", "sendet ein Katzenfoto", "sendet ein Katzenvideo",
                        "Miau senden", "Schreib ein Miau...", "Miau-Antwort", "An andere Katze leiten", "Pfoten-Kopie", "Miau bearbeiten", "Wegkratzen & löschen", "Am Kratzbaum anpinnen", "Schnüffeln & suchen",
                        "Persönliches Körbchen", "Chats unterm Sofa", "Katzenhaus-Einstellungen", "Meine Miezen", "Miau-Anrufe", "Großer Katzenclub", "Katzentreff");
                break;
            default:
                putCorePack(m,
                        "Meow voice", "meowing", "%1$s is meowing", "recording a kitty clip", "Slide to hiss & cancel", "Kitty Voice",
                        "paw-typing", "%1$s is paw-typing", "%1$s are paw-typing", "awake & purring", "napped recently",
                        "fetching a file", "sending a kitty snap", "sending a kitty video",
                        "Send Meow", "Write a meow...", "Meow Reply", "Pass to another kitty", "Paw Copy", "Meow Edit", "Hiss & Delete", "Pin to Cat Tree", "Sniff & Search",
                        "Personal Cat Bed", "Under-the-Couch Chats", "Cat House Settings", "My Kitties", "Meow Calls", "Grand Cat Lounge", "Kitty Hangout");
                break;
        }
    }

    private static void fillJujuPack(Map<String, String> m, String lang) {
        switch (lang) {
            case "fa":
                putCorePack(m,
                        "جیک جیک کردن", "در حال جیک جیک کردن", "%1$s در حال جیک جیک کردن است", "در حال فیلم جوجویی گرفتن", "برای پریدن و لغو بکش", "صدای جیک‌جیک",
                        "در حال نوک زدن", "%1$s در حال نوک زدن است", "%1$s در حال نوک زدن هستند", "توی لانه و بیدار", "آخرین جیک‌جیک به تازگی",
                        "در حال حمل دونه و فایل", "در حال فرستادن عکس جوجویی", "در حال فرستادن فیلم جوجویی",
                        "پرتاب جوجویی", "جیک جیک بنویس...", "پاسخ جوجویی", "هدایت به لانه دیگه", "کپی جوجویی", "اصلاح نوک‌زدن", "پرپر کردن پیام", "سنجاق روی شاخه", "گشتن دنبال دونه",
                        "لانه ذخیره دونه", "تخم‌مرغ‌های بایگانی", "تنظیمات آشیانه", "جوجه‌های من", "جیک‌جیک تلفنی", "آشیانه بزرگ", "گله جوجه‌ها");
                break;
            case "ar":
                putCorePack(m,
                        "صوصوة صوتية", "يصوصو الآن", "%1$s يصوصو الآن", "يسجل فيديو كتكوت", "اسحب للطيران والإلغاء", "صوت الصوص",
                        "ينقر ويكتب", "%1$s ينقر ويكتب", "%1$s ينقرون ويكتبون", "في العش ومستيقظ", "آخر صوصوة مؤخراً",
                        "يحمل حبوباً وملفاً", "يرسل صورة كتكوت", "يرسل فيديو كتكوت",
                        "إرسال صوصو", "اكتب صوصوة...", "رد الكتكوت", "تحويل لعش آخر", "نسخ بالمنقار", "تعديل النقر", "تطيير الرسالة", "تثبيت على الغصن", "البحث عن الحبوب",
                        "عش حفظ الحبوب", "البيض المؤرشف", "إعدادات العش", "كتاكيتي", "مكالمات الصوصوة", "العش الكبير", "سرب الكتاكيت");
                break;
            case "tr":
                putCorePack(m,
                        "Cik cik demek", "cik cikliyor", "%1$s cik cikliyor", "civciv videosu çekiyor", "Uçup iptal için kaydır", "Cik cik sesi",
                        "gagalayıp yazıyor", "%1$s gagalayıp yazıyor", "%1$s gagalayıp yazıyorlar", "yuvada uyanık", "az önce cikledi",
                        "yem ve dosya taşıyor", "civciv fotoğrafı gönderiyor", "civciv videosu gönderiyor",
                        "Cik Gönder", "Bir cik cik yaz...", "Civciv yanıtı", "Başka yuvaya ilet", "Gagayla kopyala", "Cik düzenle", "Uçur ve sil", "Dala sabitle", "Yem ara",
                        "Yem Deposu Yuvası", "Arşivdeki Yumurtalar", "Yuva Ayarları", "Civcivlerim", "Cik Aramaları", "Büyük Yuva", "Civciv Sürüsü");
                break;
            case "ru":
                putCorePack(m,
                        "Чирикнуть", "чирикает", "%1$s чирикает", "снимает видео цыплёнка", "Смахните, чтобы улететь", "Голос цыплёнка",
                        "клюёт клавиатуру", "%1$s клюёт клавиатуру", "%1$s клюют клавиатуру", "в гнезде и бодр", "недавно чирикал",
                        "несёт зёрна и файл", "шлёт фото цыплёнка", "шлёт видео цыплёнка",
                        "Отправить чик-чирик", "Напиши чирик...", "Ответ цыплёнка", "Переслать в другое гнездо", "Копировать клювом", "Править чирик", "Сдуть и удалить", "Прикрепить на ветку", "Искать зёрнышки",
                        "Гнёздышко запасов", "Яйца в архиве", "Настройки гнезда", "Мои цыплята", "Чирик-звонки", "Большое гнездо", "Стайка цыплят");
                break;
            case "es":
                putCorePack(m,
                        "Piar", "piando", "%1$s está piando", "grabando video pollito", "Desliza para volar y cancelar", "Voz pío pío",
                        "picoteando teclas", "%1$s picotea teclas", "%1$s picotean teclas", "despierto en el nido", "pió hace poco",
                        "llevando semillas y archivo", "enviando foto pollito", "enviando video pollito",
                        "Enviar pío", "Escribe un pío pío...", "Respuesta pollito", "Reenviar a otro nido", "Copiar con piquito", "Editar pío", "Plumear y borrar", "Fijar en la rama", "Buscar semillitas",
                        "Nido de semillas", "Huevitos archivados", "Ajustes del nido", "Mis pollitos", "Llamadas pío", "Gran nido", "Bandada de pollitos");
                break;
            case "fr":
                putCorePack(m,
                        "Piailler", "piaille", "%1$s piaille", "filme une vidéo poussin", "Glisser pour s'envoler", "Vocal piou-piou",
                        "picore le clavier", "%1$s picore le clavier", "%1$s picorent le clavier", "réveillé au nid", "a piaillé récemment",
                        "porte graines et fichier", "envoie photo poussin", "envoie vidéo poussin",
                        "Envoyer piou", "Écris un piou-piou...", "Réponse poussin", "Transférer à un autre nid", "Copier au bec", "Éditer piou", "Envoler et supprimer", "Épingler sur la branche", "Chercher des graines",
                        "Nid à graines", "Œufs archivés", "Réglages du nid", "Mes poussins", "Appels piou", "Grand nid", "Bande de poussins");
                break;
            case "de":
                putCorePack(m,
                        "Piepsen", "piepst gerade", "%1$s piepst gerade", "filmt Küken-Video", "Zum Wegfliegen wischen", "Piep-Nachricht",
                        "pickt auf der Tastatur", "%1$s pickt auf der Tastatur", "%1$s picken auf der Tastatur", "wach im Nest", "piepste kürzlich",
                        "trägt Körner und Datei", "sendet Küken-Foto", "sendet Küken-Video",
                        "Piep senden", "Schreib ein Piep...", "Küken-Antwort", "An anderes Nest senden", "Mit Schnabel kopieren", "Piep bearbeiten", "Wegflattern & löschen", "Am Ast anpinnen", "Körner suchen",
                        "Körner-Versteck", "Archiv-Eier", "Nest-Einstellungen", "Meine Küken", "Piep-Anrufe", "Großes Nest", "Küken-Schar");
                break;
            default:
                putCorePack(m,
                        "Chirp voice", "chirping", "%1$s is chirping", "recording a chick clip", "Slide to fly & cancel", "Chirp Voice",
                        "pecking the keys", "%1$s is pecking the keys", "%1$s are pecking the keys", "awake in the nest", "chirped recently",
                        "carrying seeds & a file", "sending a chick snap", "sending a chick clip",
                        "Chirp Send", "Write a chirp...", "Chirp Reply", "Pass to another nest", "Beak Copy", "Peck Edit", "Flutter & Delete", "Pin to Branch", "Forage & Search",
                        "Seed Stash Nest", "Archived Eggs", "Nest Settings", "My Chicks", "Chirp Calls", "Grand Nest", "Chick Flock");
                break;
        }
    }

    private static void fillPiratePack(Map<String, String> m, String lang) {
        switch (lang) {
            case "fa":
                putCorePack(m,
                        "غرش کاپیتان", "در حال غرش کاپیتانی", "%1$s در حال غرش کاپیتانی است", "در حال فیلم‌برداری از عرشه", "برای انداختن لنگر و لغو بکش", "پیام صوتی کاپیتان",
                        "در حال کشیدن نقشه گنج", "%1$s در حال کشیدن نقشه گنج است", "%1$s در حال کشیدن نقشه گنج هستند", "روی عرشه و آماده", "آخرین حضور در بندر به تازگی",
                        "در حال بارگیری صندوق فایل", "در حال فرستادن تصویر از عرشه", "در حال فرستادن فیلم دریایی",
                        "شلیک توپ و ارسال", "آهوی! پیامت رو بنویس...", "پاسخ کاپیتان", "ارسال با طوطی به کشتی دیگه", "نسخه‌برداری از نقشه", "اصلاح نقشه گنج", "پرتاب به دریا و حذف", "میخکوب روی دکل", "گشتن دنبال گنج",
                        "صندوقچه گنج شخصی", "انبار زیر عرشه", "سکان و تنظیمات کشتی", "خدمه کشتی", "تماس با بوق کشتی", "ناوگان دریایی", "تجمع دزدان دریایی");
                break;
            case "ar":
                putCorePack(m,
                        "صيحة القبطان", "يصيح كالقبطان", "%1$s يصيح كالقبطان", "يصور من سطح السفينة", "اسحب لإلقاء المرساة والإلغاء", "صوت القبطان",
                        "يرسم خريطة الكنز", "%1$s يرسم خريطة الكنز", "%1$s يرسمون خريطة الكنز", "على سطح السفينة", "شوهد في الميناء مؤخراً",
                        "يحمل صندوق ملفات", "يرسل صورة من السفينة", "يرسل فيديو بحري",
                        "أطلق المدفع وأرسل", "آهوي! اكتب رسالتك...", "رد القبطان", "إرسال بالببغاء", "نسخ الخريطة", "تعديل الخريطة", "رمي في البحر وحذف", "تثبيت على الصارية", "البحث عن الكنز",
                        "صندوق الكنز الشخصي", "المخزن أسفل السطح", "دفة وإعدادات السفينة", "طاقم السفينة", "نداءات البحر", "أسطول القراصنة", "تجمع الطاقم");
                break;
            case "tr":
                putCorePack(m,
                        "Kaptan narası", "kaptan gibi ses kaydediyor", "%1$s kaptan gibi ses kaydediyor", "güverteden video çekiyor", "Çapa atıp iptal için kaydır", "Kaptan sesi",
                        "hazine haritası çiziyor", "%1$s hazine haritası çiziyor", "%1$s hazine haritası çiziyorlar", "güvertede hazır", "az önce limanda görüldü",
                        "sandık ve dosya yüklüyor", "güverteden fotoğraf yolluyor", "deniz videosu yolluyor",
                        "Topu Ateşle", "Ahoy! Mesajını yaz...", "Kaptan yanıtı", "Papağanla ilet", "Haritayı kopyala", "Haritayı düzenle", "Denize at ve sil", "Direğe çivile", "Hazine ara",
                        "Kişisel Hazine Sandığı", "Güverte Altı", "Gemi Dümeni Ayarları", "Mürettebatım", "Gemi Çağrıları", "Korsan Filosu", "Mürettebat Grubu");
                break;
            case "ru":
                putCorePack(m,
                        "Крик капитана", "рычит как капитан", "%1$s рычит как капитан", "снимает с палубы", "Смахните для якоря и отмены", "Голос капитана",
                        "чертит карту сокровищ", "%1$s чертит карту сокровищ", "%1$s чертят карту сокровищ", "на палубе, йо-хо-хо", "недавно был в порту",
                        "грузит сундук с файлом", "шлёт снимок с палубы", "шлёт морское видео",
                        "Пли из пушки", "Ахой! Пиши послание...", "Ответ капитана", "Переслать попугаем", "Скопировать карту", "Править карту", "За борт и удалить", "Прибить к мачте", "Искать клад",
                        "Личный сундук клада", "Трюм корабля", "Штурвал и настройки", "Моя команда", "Морские звонки", "Пиратский флот", "Сходка пиратов");
                break;
            case "es":
                putCorePack(m,
                        "Grito del capitán", "rugiendo como capitán", "%1$s ruge como capitán", "grabando desde cubierta", "Desliza para anclar y cancelar", "Voz del capitán",
                        "trazando mapa del tesoro", "%1$s traza mapa del tesoro", "%1$s trazan mapa del tesoro", "en cubierta, ahoy", "visto en puerto hace poco",
                        "cargando cofre de archivos", "enviando foto pirata", "enviando video pirata",
                        "Disparar cañón", "Ahoy, escribe tu mensaje...", "Respuesta pirata", "Enviar en loro", "Copiar mapa", "Editar mapa", "Tirar por la borda", "Clavar al mástil", "Buscar tesoro",
                        "Cofre del tesoro", "Bajo cubierta", "Timón y ajustes", "Mi tripulación", "Llamadas pirata", "Flota pirata", "Tripulación");
                break;
            case "fr":
                putCorePack(m,
                        "Cri du capitaine", "rugit comme un capitaine", "%1$s rugit comme un capitaine", "filme depuis le pont", "Glisser pour jeter l'ancre", "Vocal du capitaine",
                        "trace une carte au trésor", "%1$s trace une carte au trésor", "%1$s tracent une carte", "sur le pont, ohé", "vu au port récemment",
                        "charge un coffre-fichier", "envoie photo pirate", "envoie vidéo pirate",
                        "Tirer au canon", "Ohé ! Écris ton message...", "Réponse pirate", "Envoyer par perroquet", "Copier la carte", "Modifier la carte", "Jeter par-dessus bord", "Clouer au mât", "Chercher le trésor",
                        "Coffre au trésor", "Fond de cale", "Gouvernail & réglages", "Mon équipage", "Appels pirates", "Flotte pirate", "Équipage");
                break;
            case "de":
                putCorePack(m,
                        "Kapitänsruf", "brüllt wie ein Kapitän", "%1$s brüllt wie ein Kapitän", "filmt von Deck", "Zum Ankern & Abbrechen wischen", "Kapitäns-Sprachnotiz",
                        "zeichnet eine Schatzkarte", "%1$s zeichnet eine Schatzkarte", "%1$s zeichnen Schatzkarten", "an Deck, Ahoi!", "kürzlich im Hafen gesehen",
                        "lädt eine Schatzdatei", "sendet Piratenfoto", "sendet Piratenvideo",
                        "Kanone abfeuern", "Ahoi! Nachricht schreiben...", "Piraten-Antwort", "Per Papagei senden", "Karte kopieren", "Karte ändern", "Über Bord werfen", "An den Mast nageln", "Nach Schätzen suchen",
                        "Persönliche Schatztruhe", "Unter Deck", "Steuerrad-Einstellungen", "Meine Crew", "Piraten-Anrufe", "Piratenflotte", "Crew-Deck");
                break;
            default:
                putCorePack(m,
                        "Captain's Shout", "shouting on deck", "%1$s is shouting on deck", "filming from the deck", "Slide to drop anchor", "Captain's Voice",
                        "charting a treasure map", "%1$s is charting a treasure map", "%1$s are charting a treasure map", "on deck, ahoy!", "spotted at port recently",
                        "hauling a file chest", "sending a deck snap", "sending a sea clip",
                        "Fire the Cannon", "Ahoy! Write your message...", "Captain's Reply", "Send by Parrot", "Copy Map", "Edit Scroll", "Walk the Plank", "Nail to the Mast", "Hunt for Treasure",
                        "Personal Treasure Chest", "Below Deck", "Ship's Helm Settings", "My Crew", "Ship Horn Calls", "Pirate Fleet", "Crew Deck");
                break;
        }
    }

    private static void fillRobotPack(Map<String, String> m, String lang) {
        switch (lang) {
            case "fa":
                putCorePack(m,
                        "ارسال سیگنال صوتی", "در حال ارسال سیگنال صوتی", "%1$s در حال ارسال سیگنال صوتی است", "در حال ثبت هولوگرام ویدیویی", "برای لغو سیگنال بکشید", "داده صوتی",
                        "در حال پردازش داده‌های متنی", "%1$s در حال پردازش متن است", "%1$s در حال پردازش داده هستند", "سیستم آنلاین و عملیاتی", "آخرین سیگنال به تازگی",
                        "در حال انتقال بسته فایل", "در حال ارسال تصویر اسکن‌شده", "در حال ارسال استریم ویدیو",
                        "پرتاب کوانتومی", "دستور یا پیام را وارد کنید...", "پاسخ سایبری", "رله به گره دیگر", "کلون داده", "بازنویسی کد پیام", "پاکسازی لیزری", "قفل روی رادار", "اسکن کوانتومی",
                        "حافظه ابری خصوصی", "بخش قرنطینه مداری", "اتاق کنترل سفینه", "گره‌های شبکه من", "ارتباط رادیویی", "ایستگاه فضایی", "شبکه سایبری");
                break;
            case "ar":
                putCorePack(m,
                        "بث إشارة صوتية", "يبث إشارة صوتية", "%1$s يبث إشارة صوتية", "يسجل هولوغرام فيديو", "اسحب لإلغاء الإشارة", "حزمة صوتية",
                        "يعالج بيانات نصية", "%1$s يعالج بيانات نصية", "%1$s يعالجون بيانات نصية", "النظام متصل وجاهز", "آخر إشارة مؤخراً",
                        "ينقل حزمة ملف", "يرسل صورة ممسوحة", "يرسل بثاً مرئياً",
                        "إرسال كمومي", "أدخل الأمر أو الرسالة...", "رد سيبراني", "توجيه لعقدة أخرى", "استنساخ البيانات", "تعديل الشيفرة", "مسح بالليزر", "تثبيت على الرادار", "مسح ضوئي وبحث",
                        "خزنة البيانات الخاصة", "أرشيف التجميد المداري", "غرفة تحكم المركبة", "عقد الشبكة", "اتصالات لاسلكية", "المحطة الفضائية", "الشبكة السيبرانية");
                break;
            case "tr":
                putCorePack(m,
                        "Ses sinyali ilet", "ses sinyali iletiyor", "%1$s ses sinyali iletiyor", "hologram video kaydediyor", "Sinyali iptal için kaydır", "Ses paketi",
                        "metin verisi işliyor", "%1$s metin verisi işliyor", "%1$s veri işliyorlar", "sistem çevrimiçi", "son sinyal yakın zamanda",
                        "dosya paketi aktarıyor", "taranmış görüntü yolluyor", "video akışı yolluyor",
                        "Işınla Gönder", "Komut veya mesaj gir...", "Siber yanıt", "Başka düğüme aktar", "Veriyi klonla", "Kodu düzenle", "Lazerle sil", "Radara sabitle", "Kuantum tara",
                        "Özel Veri Kasası", "Yörünge Arşivi", "Gemi Kontrol Odası", "Ağ Düğümlerim", "Telsiz Aramaları", "Uzay İstasyonu", "Siber Ağ");
                break;
            case "ru":
                putCorePack(m,
                        "Передать аудиосигнал", "передаёт аудиосигнал", "%1$s передаёт аудиосигнал", "записывает голограмму", "Смахните для отмены сигнала", "Аудиопакет",
                        "компилирует текст", "%1$s компилирует текст", "%1$s компилируют данные", "система онлайн", "последний сигнал недавно",
                        "передаёт пакет файла", "отправляет скан-фото", "отправляет видеопоток",
                        "Варп-отправка", "Введите команду или текст...", "Кибер-ответ", "Ретрансляция", "Клон данных", "Правка кода", "Лазерная очистка", "Закрепить на радаре", "Квантовый поиск",
                        "Личное хранилище данных", "Крио-архив", "Мостик управления", "Узлы сети", "Радиосвязь", "Орбитальная станция", "Кибер-сеть");
                break;
            case "es":
                putCorePack(m,
                        "Transmitir señal de audio", "transmitiendo audio", "%1$s transmite señal de audio", "grabando holograma", "Desliza para abortar señal", "Paquete de audio",
                        "compilando paquetes de texto", "%1$s compila texto", "%1$s compilan datos", "sistema en línea", "última señal reciente",
                        "transfiriendo paquete", "enviando escaneo visual", "enviando flujo de video",
                        "Envío Warp", "Ingresa comando o mensaje...", "Respuesta cibernética", "Reenviar a otro nodo", "Clonar datos", "Reescribir código", "Purga láser", "Fijar en radar", "Escaneo cuántico",
                        "Bóveda de datos privada", "Archivo criogénico", "Controles del puente", "Mis nodos", "Comunicaciones de radio", "Estación orbital", "Red cibernética");
                break;
            case "fr":
                putCorePack(m,
                        "Transmettre signal audio", "transmet un signal audio", "%1$s transmet un signal audio", "enregistre un hologramme", "Glisser pour couper le signal", "Paquet audio",
                        "compile des données texte", "%1$s compile du texte", "%1$s compilent des données", "système en ligne", "dernier signal récent",
                        "transfère un paquet", "envoie un scan image", "envoie un flux vidéo",
                        "Envoi Warp", "Saisir commande ou message...", "Réponse cyber", "Relayer vers un nœud", "Cloner données", "Éditer le code", "Purge laser", "Verrouiller radar", "Scan quantique",
                        "Coffre de données privé", "Archive cryogénique", "Passerelle de commande", "Mes nœuds", "Liaisons radio", "Station orbitale", "Réseau cyber");
                break;
            case "de":
                putCorePack(m,
                        "Audiosignal senden", "sendet Audiosignal", "%1$s sendet Audiosignal", "zeichnet Hologramm auf", "Zum Abbrechen wischen", "Audiopaket",
                        "kompiliert Textpakete", "%1$s kompiliert Text", "%1$s kompilieren Daten", "System online", "letztes Signal kürzlich",
                        "überträgt Dateipaket", "sendet Bild-Scan", "sendet Videostream",
                        "Warp-Senden", "Befehl oder Nachricht...", "Cyber-Antwort", "An Knoten weiterleiten", "Daten klonen", "Code bearbeiten", "Laser-Löschung", "Auf Radar fixieren", "Quantensuche",
                        "Privater Datentresor", "Kryo-Archiv", "Brückensteuerung", "Meine Knoten", "Funkrufe", "Orbitalstation", "Cyber-Netz");
                break;
            default:
                putCorePack(m,
                        "Transmit Audio Signal", "transmitting audio signal", "%1$s is transmitting audio", "recording hologram clip", "Slide to abort signal", "Audio Packet",
                        "compiling text packets", "%1$s is compiling text packets", "%1$s are compiling packets", "system online", "last signal pinged recently",
                        "uploading data packet", "transmitting image scan", "streaming video feed",
                        "Warp Send", "Enter command or message...", "Cyber Reply", "Relay to Node", "Clone Data", "Patch Message", "Laser Purge", "Lock on Radar", "Quantum Scan",
                        "Private Data Vault", "Cryo Archive", "Bridge Controls", "Network Nodes", "Subspace Calls", "Orbital Broadcast", "Cyber Mesh");
                break;
        }
    }

    private static void fillRoyalPack(Map<String, String> m, String lang) {
        switch (lang) {
            case "fa":
                putCorePack(m,
                        "صدور فرمان صوتی", "در حال صدور فرمان صوتی", "%1$s در حال صدور فرمان صوتی است", "در حال ثبت تصویر همایونی", "برای انصراف از فرمان بکشید", "فرمان صوتی",
                        "در حال نگارش فرمان همایونی", "%1$s در حال نگارش فرمان است", "%1$s در حال نگارش فرمان هستند", "در بارگاه و آماده", "آخرین تشریف‌فرمایی به تازگی",
                        "در حال ارسال طومار فایل", "در حال تقدیم نگاره", "در حال ارسال نمایشنامه",
                        "ابلاغ به پیک شاهی", "عریضه یا فرمان خود را بنگارید...", "پاسخ همایونی", "ارسال به دربار دیگر", "رونوشت دیوانی", "تصحیح فرمان", "امحا به حکم شاه", "نصب بر سردر کاخ", "تفحص در دیوانخانه",
                        "خزانه خاصه همایونی", "بایگانی دیوانخانه", "دیوان تنظیمات شاهی", "درباریان و یاران", "احضار تلفنی", "تالار بارعام", "انجمن درباریان");
                break;
            case "ar":
                putCorePack(m,
                        "إصدار مرسوم صوتي", "يصدر مرسوماً صوتياً", "%1$s يصدر مرسوماً صوتياً", "يسجل مشهداً ملكياً", "اسحب لإلغاء المرسوم", "مرسوم صوتي",
                        "يدوّن مرسوماً ملكياً", "%1$s يدوّن مرسوماً ملكياً", "%1$s يدوّنون مراسيم ملكية", "في البلاط الملكي", "آخر تشريف مؤخراً",
                        "يرسل مخطوطة ملكية", "يقدم لوحة فنية", "يرسل عرضاً ملكياً",
                        "إرسال بالبريد الملكي", "اكتب مرسومك يا مولاي...", "رد ملكي", "توجيه لبلاط آخر", "نسخ ديواني", "تنقيح المرسوم", "إلغاء بأمر ملكي", "تعليق على باب القصر", "بحث في الديوان",
                        "الخزينة الملكية الخاصة", "أرشيف الديوان", "ديوان الإعدادات الملكية", "أهل البلاط", "استدعاء ملكي", "قاعة الديوان الكبرى", "مجلس النبلاء");
                break;
            case "tr":
                putCorePack(m,
                        "Sesli ferman ver", "sesli ferman veriyor", "%1$s sesli ferman veriyor", "saray videosu kaydediyor", "Fermanı iptal için kaydır", "Sesli ferman",
                        "ferman kaleme alıyor", "%1$s ferman yazıyor", "%1$s ferman yazıyorlar", "huzurda ve hazır", "az önce divanda görüldü",
                        "ferman dosyası yolluyor", "saray portresi yolluyor", "saray kaydı yolluyor",
                        "Ulağa Teslim Et", "Fermanınızı yazın...", "Saray yanıtı", "Başka divana ilet", "Divan kopyası", "Fermanı düzelt", "Fermanla sil", "Saray kapısına as", "Divanda ara",
                        "Has Hazine Odası", "Divan Arşivi", "Saray Ayarları", "Saray Erkanı", "Saray Çağrıları", "Büyük Divan", "Meclis Grubu");
                break;
            case "ru":
                putCorePack(m,
                        "Издать голосовой указ", "диктует царский указ", "%1$s диктует царский указ", "снимает царский портрет", "Смахните для отмены указа", "Царский глас",
                        "пишет грамоту", "%1$s пишет грамоту", "%1$s пишут грамоты", "во дворце на троне", "недавно изволил быть",
                        "шлёт свиток с файлом", "пожалует портрет", "шлёт придворную хронику",
                        "Послать гонца", "Начертайте грамоту...", "Царский ответ", "Передать другому двору", "Списать грамоту", "Исправить указ", "Упразднить указом", "Вывесить у врат", "Сыск в канцелярии",
                        "Личная казна", "Дворцовый архив", "Палата настроек", "Придворные", "Царский зов", "Тронный зал", "Боярская дума");
                break;
            case "es":
                putCorePack(m,
                        "Emitir decreto vocal", "dictando decreto real", "%1$s dicta decreto real", "grabando retrato real", "Desliza para anular decreto", "Decreto vocal",
                        "redactando pergamino real", "%1$s redacta un pergamino", "%1$s redactan pergaminos", "en la corte real", "visto en palacio hace poco",
                        "enviando pergamino", "enviando retrato real", "enviando crónica real",
                        "Despachar emisario", "Escribe tu decreto real...", "Respuesta real", "Enviar a otra corte", "Copiar pergamino", "Enmendar decreto", "Desterrar mensaje", "Fijar en el salón", "Buscar en palacio",
                        "Tesoro real privado", "Bóvedas de palacio", "Ajustes de la corte", "Mis nobles", "Llamados reales", "Gran heraldo", "Consejo real");
                break;
            case "fr":
                putCorePack(m,
                        "Émettre décret vocal", "dicte un décret royal", "%1$s dicte un décret royal", "filme un portrait royal", "Glisser pour annuler le décret", "Décret vocal",
                        "rédige un parchemin royal", "%1$s rédige un parchemin", "%1$s rédigent des parchemins", "tient sa cour", "vu au palais récemment",
                        "envoie un parchemin", "envoie un portrait royal", "envoie une chronique",
                        "Dépêcher le messager", "Rédigez votre décret...", "Réponse royale", "Transmettre à une autre cour", "Copier le parchemin", "Amender le décret", "Bannir le message", "Afficher au palais", "Fouiller les archives",
                        "Trésor royal privé", "Caveaux du palais", "Affaires de la cour", "Ma cour", "Appels royaux", "Grand héraut", "Conseil royal");
                break;
            case "de":
                putCorePack(m,
                        "Spracherlass verkünden", "verkündet einen Erlass", "%1$s verkündet einen Erlass", "filmt Hofporträt", "Zum Aufheben wischen", "Königliche Sprachnotiz",
                        "verfasst eine Pergamentrolle", "%1$s verfasst ein Pergament", "%1$s verfassen Pergamente", "hält Hof", "kürzlich am Hofe gesehen",
                        "sendet eine Aktenrolle", "sendet ein Hofbild", "sendet eine Hofchronik",
                        "Kurier entsenden", "Verfasst Eure Nachricht...", "Königliche Antwort", "An anderen Hof senden", "Abschrift erstellen", "Erlass ändern", "Nachricht verbannen", "Am Palasttor anheften", "Im Hofarchiv suchen",
                        "Königliche Schatzkammer", "Palastgewölbe", "Hof-Einstellungen", "Mein Hofstaat", "Hofrufe", "Großer Herold", "Kronrat");
                break;
            default:
                putCorePack(m,
                        "Issue Voice Decree", "issuing a voice decree", "%1$s is issuing a voice decree", "recording a royal portrait", "Slide to revoke decree", "Voice Decree",
                        "drafting a royal scroll", "%1$s is drafting a royal scroll", "%1$s are drafting scrolls", "holding court", "graced the court recently",
                        "dispatching a royal scroll", "presenting a royal portrait", "sending a royal chronicle",
                        "Dispatch Courier", "Compose your royal note...", "Royal Reply", "Dispatch to Another Court", "Scribe Copy", "Amend Decree", "Banish Message", "Post at Palace Gate", "Search the Archives",
                        "Royal Treasury", "Palace Vaults", "Court Settings", "My Courtiers", "Royal Summons", "Grand Herald", "Royal Council");
                break;
        }
    }

    private static void fillGamerPack(Map<String, String> m, String lang) {
        switch (lang) {
            case "fa":
                putCorePack(m,
                        "ویس چت اسکواد", "در حال صحبت در ویس چت", "%1$s در حال صحبت در ویس چت است", "در حال ثبت کلیپ گیم‌پلی", "برای لغو و ری‌اسپاون بکش", "ویس چت",
                        "در حال تایپ توی لابی", "%1$s در حال تایپ توی لابی است", "%1$s در حال تایپ در لابی هستند", "آنلاین توی مچ", "تازه از مچ خارج شد",
                        "در حال دراپ کردن لوت و فایل", "در حال ارسال اسکرین‌شات", "در حال ارسال کلیپ بازی",
                        "بفرست GG", "توی چت لابی بنویس...", "ریپلای سریع", "پاس به اسکواد دیگه", "کپی کد چیت", "ادیت بیلد پیام", "هدشات و حذف", "پین روی مینی‌مپ", "لوت و جستجو",
                        "صندوق لوت شخصی", "چت‌های AFK", "تنظیمات کنسول", "هم‌تیمی‌هام", "تماس ویس لابی", "سرور استریم", "لابی اسکواد");
                break;
            case "ar":
                putCorePack(m,
                        "دردشة صوتية للفريق", "يتحدث في المايك", "%1$s يتحدث في المايك", "يسجل لقطة لعب", "اسحب للإلغاء", "صوت الفريق",
                        "يكتب في اللوبي", "%1$s يكتب في اللوبي", "%1$s يكتبون في اللوبي", "متصل داخل القيم", "خرج من القيم مؤخراً",
                        "يرمي لوت وملف", "يرسل لقطة شاشة", "يرسل كليب قيمبلاي",
                        "أرسل GG", "اكتب في شات اللوبي...", "رد سريع", "تمرير لسكواد آخر", "نسخ الكود", "تعديل الرسالة", "هيدشوت وحذف", "تثبيت على الخريطة", "بحث عن لوت",
                        "صندوق اللوت الخاص", "محادثات AFK", "إعدادات القيم", "أعضاء السكواد", "مكالمات اللوبي", "سيرفر البث", "لوبي السكواد");
                break;
            case "tr":
                putCorePack(m,
                        "Takım sesli sohbeti", "sesli sohbette konuşuyor", "%1$s sesli sohbette konuşuyor", "oyun klibi çekiyor", "İptal için kaydır", "Takım sesi",
                        "lobide yazıyor", "%1$s lobide yazıyor", "%1$s lobide yazıyorlar", "oyunda ve çevrimiçi", "az önce maçtan çıktı",
                        "loot ve dosya atıyor", "ekran görüntüsü yolluyor", "oyun klibi yolluyor",
                        "GG Gönder", "Lobi sohbetine yaz...", "Hızlı yanıt", "Başka takıma pasla", "Kodu kopyala", "Mesajı düzenle", "Headshot & sil", "Haritaya sabitle", "Loot ara",
                        "Kişisel Loot Sandığı", "AFK Sohbetler", "Oyun Ayarları", "Takım Arkadaşlarım", "Lobi Aramaları", "Yayın Sunucusu", "Takım Lobisi");
                break;
            case "ru":
                putCorePack(m,
                        "Голосовой чат отряда", "говорит в войс-чат", "%1$s говорит в войс-чат", "записывает клип игры", "Смахните для отмены", "Войс отряда",
                        "печатает в лобби", "%1$s печатает в лобби", "%1$s печатают в лобби", "в катке, онлайн", "недавно вышел из катки",
                        "дропает лут и файл", "шлёт скриншот", "шлёт клип геймплея",
                        "Отправить GG", "Напиши в чат лобби...", "Быстрый ответ", "Передать другому отряду", "Копировать билд", "Править пост", "Хедшот и удалить", "Пин на миникарте", "Поиск лута",
                        "Личный сундук лута", "Чаты в AFK", "Настройки игры", "Тиммейты", "Звонки лобби", "Стрим-сервер", "Лобби отряда");
                break;
            case "es":
                putCorePack(m,
                        "Voz del escuadrón", "hablando por voz", "%1$s habla por voz", "grabando clip gamer", "Desliza para cancelar", "Audio de escuadrón",
                        "escribiendo en el lobby", "%1$s escribe en el lobby", "%1$s escriben en el lobby", "en partida y online", "salió de partida hace poco",
                        "soltando loot y archivo", "enviando captura", "enviando clip de juego",
                        "Enviar GG", "Escribe en el chat del lobby...", "Respuesta rápida", "Pasar a otro escuadrón", "Copiar código", "Editar jugada", "Headshot y borrar", "Fijar en el minimapa", "Buscar loot",
                        "Cofre de loot personal", "Chats AFK", "Ajustes del juego", "Mi escuadrón", "Llamadas de lobby", "Servidor de stream", "Lobby del escuadrón");
                break;
            case "fr":
                putCorePack(m,
                        "Vocal de l'escouade", "parle en vocal", "%1$s parle en vocal", "capture un clip gaming", "Glisser pour annuler", "Vocal escouade",
                        "écrit dans le lobby", "%1$s écrit dans le lobby", "%1$s écrivent dans le lobby", "en game & en ligne", "a quitté la partie récemment",
                        "drop un loot et fichier", "envoie une capture", "envoie un clip",
                        "Envoyer GG", "Écris dans le chat du lobby...", "Réponse rapide", "Passer à une escouade", "Copier le code", "Éditer le build", "Headshot & supprimer", "Ping sur la minimap", "Chercher du loot",
                        "Coffre à loot privé", "Chats AFK", "Paramètres du jeu", "Mes coéquipiers", "Appels du lobby", "Serveur stream", "Lobby d'escouade");
                break;
            case "de":
                putCorePack(m,
                        "Squad-Voicechat", "spricht im Voicechat", "%1$s spricht im Voicechat", "nimmt Gameplay-Clip auf", "Zum Abbrechen wischen", "Squad-Audio",
                        "tippt in der Lobby", "%1$s tippt in der Lobby", "%1$s tippen in der Lobby", "im Match & online", "war gerade noch im Match",
                        "droppt Loot & Datei", "sendet Screenshot", "sendet Gameplay-Clip",
                        "GG senden", "In den Lobby-Chat schreiben...", "Schnellantwort", "An anderen Squad senden", "Code kopieren", "Build bearbeiten", "Headshot & löschen", "Auf Minimap pinnen", "Nach Loot suchen",
                        "Persönliche Loot-Truhe", "AFK-Chats", "Spieleinstellungen", "Meine Teammates", "Lobby-Anrufe", "Stream-Server", "Squad-Lobby");
                break;
            default:
                putCorePack(m,
                        "Squad Voice Comms", "talking on voice comms", "%1$s is on voice comms", "recording gameplay clip", "Slide to cancel", "Squad Voice",
                        "typing in lobby", "%1$s is typing in lobby", "%1$s are typing in lobby", "in-game & online", "just left a match",
                        "dropping loot & a file", "sending a screenshot", "sending a gameplay clip",
                        "Send GG", "Type in lobby chat...", "Quick Reply", "Pass to Another Squad", "Copy Cheat Code", "Edit Loadout", "Headshot Delete", "Pin to Minimap", "Loot Search",
                        "Personal Loot Chest", "AFK Chats", "Game Settings", "My Teammates", "Lobby Calls", "Broadcast Server", "Squad Lobby");
                break;
        }
    }

    private static void fillClassicFunPack(Map<String, String> m, String lang) {
        switch (lang) {
            case "fa":
                putCorePack(m,
                        "زر زدن", "در حال زر زدن", "%1$s در حال زر زدن است", "در حال فیلم گرفتن الکی", "برای پشیمون شدن بکش", "ویس باحال",
                        "در حال قصه نوشتن", "%1$s در حال قصه نوشتن است", "%1$s در حال قصه نوشتن هستند", "بیداره", "یه سر زد و رفت",
                        "در حال فرستادن بار و بندیل", "در حال فرستادن عکس خفن", "در حال فرستادن فیلم خفن",
                        "بفرست بره", "یه چیزی بنویس دیگه...", "جواب دادن", "پخش کردن بین بقیه", "کش رفتن متن", "غلط‌گیری", "بنداز دور", "بچسبون بالا", "بگرد پیدا کن",
                        "انباری شخصی", "چت‌های خاک‌خورده", "پیچ و مهره‌ها", "رفیقا و آشناها", "زنگ زدن‌ها", "بلندگو", "دورهمی");
                break;
            case "ar":
                putCorePack(m,
                        "ثرثرة صوتية", "يثرثر صوتياً", "%1$s يثرثر صوتياً", "يصور فيديو سريع", "اسحب للتراجع", "رسالة ثرثرة",
                        "يكتب قصة طويلة", "%1$s يكتب قصة طويلة", "%1$s يكتبون قصصاً", "صاحي وموجود", "مر سريعاً واختفى",
                        "يرسل ملفاً ثقيلاً", "يرسل صورة رهيبة", "يرسل فيديو رهيب",
                        "أرسل وخلاص", "اكتب شيئاً هنا...", "رد سريع", "نشر للبقية", "نسخ سريع", "تصحيح", "ارمِ في السلة", "ثبّت فوق", "فتّش وابحث",
                        "المخزن الشخصي", "المحادثات المنسية", "المسامير والإعدادات", "الربع والأصدقاء", "مكالمات", "مكبر الصوت", "جمعة الأصدقاء");
                break;
            case "tr":
                putCorePack(m,
                        "Çene çalmak", "çene çalıyor", "%1$s çene çalıyor", "video çekiyor", "Vazgeçmek için kaydır", "Sohbet sesi",
                        "roman yazıyor", "%1$s roman yazıyor", "%1$s roman yazıyorlar", "ayakta ve uyanık", "az önce uğrayıp gitti",
                        "dosya yolluyor", "havalı foto yolluyor", "havalı video yolluyor",
                        "Yolla Gitsin", "Bir şeyler karala...", "Cevap ver", "Herkese yay", "Metni arakla", "Düzelt", "Çöpe at", "Tepeye yapıştır", "Kurcala bul",
                        "Kişisel Kiler", "Tozlu Sohbetler", "Ayar Vidaları", "Tanıdıklar", "Aramalar", "Megafon", "Meclis");
                break;
            case "ru":
                putCorePack(m,
                        "Болтать голосом", "болтает голосом", "%1$s болтает голосом", "снимает кружок", "Смахните, чтобы передумать", "Болтовня",
                        "пишет целый роман", "%1$s пишет целый роман", "%1$s пишут романы", "не спит", "заглянул и пропал",
                        "тащит файл", "шлёт классное фото", "шлёт классное видео",
                        "Пульнуть", "Напиши что-нибудь...", "Ответить", "Раскидать дальше", "Утащить текст", "Подправить", "Выкинуть", "Прилепить сверху", "Порыться и найти",
                        "Личная кладовка", "Пыльные чаты", "Винтики и настройки", "Знакомые", "Звонки", "Громкоговоритель", "Посиделки");
                break;
            case "es":
                putCorePack(m,
                        "Charlar por voz", "charlando sin parar", "%1$s está charlando", "grabando un clip", "Desliza si te arrepientes", "Audio charlatán",
                        "escribiendo una novela", "%1$s escribe una novela", "%1$s escriben novelas", "bien despierto", "se asomó hace poco",
                        "mandando paquete", "mandando fotaza", "mandando videazo",
                        "Mándalo ya", "Escribe algo por aquí...", "Contestar", "Pasar el chisme", "Robar texto", "Corregir", "Tirar a la basura", "Pegar arriba", "Curiosear",
                        "Trastero personal", "Chats polvorientos", "Tuercas y ajustes", "Mi gente", "Llamadas", "Megáfono", "Tertulia");
                break;
            case "fr":
                putCorePack(m,
                        "Papoter en vocal", "papote en vocal", "%1$s papote en vocal", "filme un clip", "Glisser pour annuler", "Vocal bavard",
                        "écrit tout un roman", "%1$s écrit un roman", "%1$s écrivent des romans", "bien réveillé", "est passé vite fait",
                        "envoie un colis", "envoie une super photo", "envoie une vidéo",
                        "Envoie ça", "Écris un petit truc...", "Répondre", "Faire tourner", "Piquer le texte", "Corriger", "Mettre à la poubelle", "Coller en haut", "Fouiller",
                        "Grenier personnel", "Chats poussiéreux", "Boulons & réglages", "Les copains", "Appels", "Mégaphone", "Bande d'amis");
                break;
            case "de":
                putCorePack(m,
                        "Drauflosplappern", "plappert gerade", "%1$s plappert gerade", "filmt kurz was", "Zum Abbrechen wischen", "Quassel-Audio",
                        "schreibt einen ganzen Roman", "%1$s schreibt einen Roman", "%1$s schreiben Romane", "hellwach", "schaute kurz vorbei",
                        "schickt ein Paket", "schickt ein cooles Foto", "schickt ein cooles Video",
                        "Raus damit", "Schreib mal was...", "Antworten", "Weitertratschen", "Text stibitzen", "Ausbessern", "Ab in die Tonne", "Oben anpappen", "Stöbern",
                        "Geheime Abstellkammer", "Verstaubte Chats", "Schrauben & Regler", "Meine Leute", "Anrufe", "Megafon", "Stammtisch");
                break;
            default:
                putCorePack(m,
                        "Yapping", "yapping away", "%1$s is yapping away", "recording a random clip", "Slide to chicken out", "Yap Note",
                        "writing a whole novel", "%1$s is writing a whole novel", "%1$s are writing novels", "wide awake", "popped in recently",
                        "shipping a parcel", "sending a cool snap", "sending a cool clip",
                        "Yeet & Send", "Type something already...", "Clap Back", "Spread the Word", "Yoink Text", "Fix Typos", "Toss It Out", "Stick to the Top", "Dig Around",
                        "Secret Attic", "Dusty Chats", "Nuts & Bolts", "My Folks", "Ring-a-Ling", "Megaphone", "Hangout Spot");
                break;
        }
    }

    private static String adaptFormatPlaceholders(String original, String custom) {
        if (TextUtils.isEmpty(original) || TextUtils.isEmpty(custom)) {
            return custom;
        }
        boolean origHasPlaceholder = original.contains("%1$s") || original.contains("%s") || original.contains("%1$d") || original.contains("%d");
        boolean customHasPercent = custom.indexOf('%') >= 0;
        if (origHasPlaceholder && !customHasPercent) {
            if (original.contains("%1$s")) {
                return "%1$s " + custom;
            }
            if (original.contains("%s")) {
                return "%s " + custom;
            }
        }
        if (!origHasPlaceholder && customHasPercent) {
            return custom.replace("%", "%%");
        }
        return custom;
    }

    private static String replaceNormalized(String source, String find, String replace) {
        String normFind = normalizeFa(find);
        if (normFind.isEmpty()) return null;
        String normSource = normalizeFa(source);
        int idx = normSource.indexOf(normFind);
        if (idx < 0) return null;
        int origStart = -1;
        int origEnd = -1;
        int normPos = 0;
        for (int i = 0, n = source.length(); i < n; i++) {
            char c = source.charAt(i);
            if (c == '\u200C' || c == '\u200D' || c == '\u0640' || (c >= '\u064B' && c <= '\u065F')) {
                continue;
            }
            if (normPos == idx && origStart == -1) {
                origStart = i;
            }
            normPos++;
            if (normPos == idx + normFind.length()) {
                origEnd = i + 1;
                break;
            }
        }
        if (origStart >= 0 && origEnd > origStart && origEnd <= source.length()) {
            return source.substring(0, origStart) + replace + source.substring(origEnd);
        }
        return null;
    }

    public static Map<String, String> getKeyOverrides() {
        ensureLoaded();
        return new LinkedHashMap<>(keyOverrides);
    }

    public static String getEffectiveDisplayValue(String key, String fallbackSample) {
        ensureLoaded();
        if (!TextUtils.isEmpty(key)) {
            String manual = keyOverrides.get(key);
            if (!TextUtils.isEmpty(manual)) {
                return manual;
            }
            if (!TextUtils.isEmpty(activePackId)) {
                ensurePackCache(activePackId, getActiveLanguageCode());
                String packVal = cachedPackMap.get(key);
                if (!TextUtils.isEmpty(packVal)) {
                    return packVal;
                }
            }
        }
        return fallbackSample;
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

    public static void applyBuiltInPack(String packId) {
        ensureLoaded();
        keyOverrides.clear();
        wordRules = new ArrayList<>();
        activePackId = packId == null ? PACK_NONE : packId;
        cachedPackLangKey = "";
        enabled = !TextUtils.isEmpty(activePackId);
        persist();
    }

    public static void applyPandaPreset() {
        applyBuiltInPack(PACK_PANDA);
    }

    public static void applyFunPersianPreset() {
        applyBuiltInPack(PACK_FUN);
    }

    public static void applyMeowiPreset() {
        applyBuiltInPack(PACK_MEOWI);
    }

    public static void applyJujuPreset() {
        applyBuiltInPack(PACK_JUJU);
    }

    public static void resetAll() {
        ensureLoaded();
        keyOverrides.clear();
        wordRules = Collections.emptyList();
        activePackId = PACK_NONE;
        cachedPackLangKey = "";
        cachedPackMap = Collections.emptyMap();
        cachedPackRules = Collections.emptyList();
        enabled = false;
        persist();
    }

    public static List<PresetItem> searchKnownStrings(String query) {
        ensureLoaded();
        String q = (query == null ? "" : query.trim().toLowerCase(Locale.ROOT));
        String qNorm = normalizeFa(q);
        List<PresetItem> out = new ArrayList<>();
        Set<String> added = new HashSet<>();
        for (PresetItem p : POPULAR_ITEMS) {
            if (TextUtils.isEmpty(q)
                    || p.key.toLowerCase(Locale.ROOT).contains(q)
                    || p.labelEn.toLowerCase(Locale.ROOT).contains(q)
                    || p.sampleEn.toLowerCase(Locale.ROOT).contains(q)
                    || normalizeFa(p.labelFa).contains(qNorm)
                    || normalizeFa(p.sampleFa).contains(qNorm)) {
                out.add(p);
                added.add(p.key);
            }
        }
        if (!TextUtils.isEmpty(q)) {
            for (Map.Entry<String, String> e : seenRuntimeStrings.entrySet()) {
                if (added.contains(e.getKey()) || isProtectedKey(e.getKey())) continue;
                if (e.getKey().toLowerCase(Locale.ROOT).contains(q)
                        || e.getValue().toLowerCase(Locale.ROOT).contains(q)
                        || normalizeFa(e.getValue()).contains(qNorm)) {
                    out.add(new PresetItem(e.getKey(), "متون برنامه", "App Strings", e.getValue(), e.getValue(), e.getValue(), e.getValue()));
                    added.add(e.getKey());
                    if (out.size() >= 60) break;
                }
            }
        }
        return out;
    }

    public static int getActiveRulesCount() {
        ensureLoaded();
        int packCount = 0;
        if (!TextUtils.isEmpty(activePackId)) {
            ensurePackCache(activePackId, getActiveLanguageCode());
            packCount = Math.max(1, cachedPackMap.size());
        }
        return packCount + keyOverrides.size() + wordRules.size();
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
                .putString(KEY_ACTIVE_PACK, activePackId)
                .putString(KEY_OVERRIDES, kObj.toString())
                .putString(KEY_REPLACEMENTS, rArr.toString())
                .apply();
    }

    public static String exportToJsonString() {
        ensureLoaded();
        try {
            JSONObject root = new JSONObject();
            root.put("format", "saragram_custom_lang_v2");
            if (!TextUtils.isEmpty(activePackId)) {
                root.put("active_pack_id", activePackId);
            }
            JSONObject kObj = new JSONObject();
            if (!TextUtils.isEmpty(activePackId)) {
                ensurePackCache(activePackId, getActiveLanguageCode());
                for (Map.Entry<String, String> e : cachedPackMap.entrySet()) {
                    kObj.put(e.getKey(), e.getValue());
                }
            }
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
            String impPack = root.optString("active_pack_id", "").trim();
            JSONObject keysObj = root.optJSONObject("keys");
            JSONArray repArr = root.optJSONArray("replacements");
            if (TextUtils.isEmpty(impPack) && keysObj == null && repArr == null) return false;
            ensureLoaded();
            if (!TextUtils.isEmpty(impPack)) {
                activePackId = impPack;
                cachedPackLangKey = "";
            }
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

package org.telegram.saragram;

import android.text.TextUtils;

import org.telegram.messenger.LocaleController;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class SaragramStrings {

    private static final Map<String, String> FA = new HashMap<>();
    private static final Map<String, String> EN = new HashMap<>();

    static {
        put("app_name", "ساراگرام", "Saragram");
        put("settings_title", "تنظیمات ساراگرام", "Saragram Settings");
        put("settings_subtitle", "دسترس‌پذیری، تقویم شمسی، فوروارد و ویس", "Accessibility, Persian calendar, forward & voice");
        put("settings_help_header", "پشتیبانی و درباره ساراگرام", "Saragram Support & Info");

        put("intro_1_title", "ساراگرام", "Saragram");
        put("intro_1_msg", "پیام‌رسان سریع، ایمن و اختصاصی؛ طراحی‌شده با تمرکز ویژه بر دسترس‌پذیری کامل کاربران نابینا و صفحه‌خوان‌های TalkBack و Jieshuo.", "A fast, secure messenger crafted specifically for screen-reader users with deep TalkBack and Jieshuo accessibility.");
        put("intro_2_title", "دسترس‌پذیری عمیق", "Built for Screen Readers");
        put("intro_2_msg", "خوانش دقیق پیام‌ها و لیست چت‌ها، اعلام چت‌های پین‌شده و اکشن‌های سریع کپی، پاسخ و فوروارد بدون منوهای اضافه.", "Accurate message dates, pinned chat announcements, and direct TalkBack actions for copy, reply, and forwarding.");
        put("intro_3_title", "تقویم شمسی یکپارچه", "Persian Calendar");
        put("intro_3_msg", "نمایش و خوانش خودکار تاریخ چت‌ها، پیام‌ها و آخرین بازدید به صورت شمسی در زبان فارسی با قابلیت تنظیم دلخواه.", "Automatic Persian (Jalali) dates across chats, messages, and last-seen timestamps whenever Persian is active.");
        put("intro_4_title", "کنترل پیشرفته ویس", "Smart Voice Controls");
        put("intro_4_msg", "عقب و جلو بردن دقیق پیام‌های صوتی، سرعت پخش تا ۲.۵ برابر و اعلام صوتی وضعیت پخش برای صفحه‌خوان.", "Precision voice rewind and fast-forward, playback speeds up to 2.5x, and clear screen-reader announcements.");
        put("intro_5_title", "فوروارد پیشرفته", "Flexible Forwarding");
        put("intro_5_msg", "فوروارد پیام‌ها بدون نام فرستنده یا بدون کپشن با یک لمس از منوی پیام یا اکشن‌های TalkBack.", "Forward messages without sender quotes or media captions in a single tap from the menu or TalkBack actions.");
        put("intro_6_title", "ساخته‌شده در آوانت", "Crafted by Avanet Team");
        put("intro_6_msg", "پروژه متن‌باز با به‌روزرسانی مستقیم درون‌برنامه‌ای؛ اخبار و نسخه‌های جدید در کانال @avanet_team.", "Open-source with built-in GitHub updates. Follow news and releases on @avanet_team.");

        put("sec_accessibility", "دسترس‌پذیری TalkBack و Jieshuo", "TalkBack & Jieshuo Accessibility");
        put("sec_accessibility_info", "تنظیمات اختصاصی صفحه‌خوان برای خوانش دقیق‌تر پیام‌ها، لیست چت‌ها و کنترل سریع بدون منوهای اضافه.", "Screen-reader options for clearer message reading, chat lists, and direct quick actions.");

        put("fix_wrong_today", "اصلاح تاریخ پیام‌ها در صفحه‌خوان", "Fix message dates for screen readers");
        put("quick_msg_actions", "اکشن‌های سریع روی پیام‌ها", "Quick actions on messages");
        put("announce_pinned", "اعلام چت‌های پین شده", "Announce pinned chats");
        put("announce_playback", "اعلام صوتی تغییرات پخش ویس", "Announce voice seek & speed");
        put("hide_read_status", "مخفی کردن «خوانده شده» در خوانش پیام", "Omit \"Read\" status in messages");
        put("hide_views", "مخفی کردن تعداد بازدید در خوانش پیام", "Omit view count in messages");
        put("hide_reactions", "مخفی کردن ری‌اکشن‌ها در خوانش پیام", "Omit reactions in messages");
        put("compact_chat_list", "خوانش فشرده لیست چت‌ها", "Compact chat list reading");

        put("sec_calendar", "تقویم شمسی", "Persian Calendar");
        put("jalali_mode", "تقویم شمسی (جلالی)", "Persian (Jalali) calendar");
        put("jalali_auto", "خودکار در زبان فارسی", "Auto for Persian");
        put("jalali_always", "همیشه فعال", "Always on");
        put("jalali_off", "خاموش", "Off");
        put("sec_calendar_info", "در حالت خودکار، هر زمان زبان برنامه فارسی باشد تاریخ چت‌ها، پیام‌ها و آخرین بازدید به صورت شمسی نمایش داده و خوانده می‌شود.", "In auto mode, chat dates, message timestamps, and last seen use the Persian calendar whenever Persian is selected.");

        put("sec_forward_voice", "فوروارد پیشرفته و پخش ویس", "Forwarding & Voice Playback");
        put("show_fwd_no_quote", "نمایش «فوروارد بدون نقل‌قول» در منو", "Show \"Forward without quote\" in menu");
        put("fwd_no_quote_default", "حذف خودکار نام فرستنده هنگام فوروارد", "Hide sender name by default");
        put("fwd_hide_caption_default", "حذف خودکار کپشن هنگام فوروارد", "Hide media caption by default");
        put("voice_skip_step", "گام جلو و عقب بردن ویس", "Voice seek step");
        put("voice_skip_seconds_fmt", "%d ثانیه", "%d seconds");
        put("extended_voice_speeds", "سرعت‌های گسترده پخش ویس (تا 2.5x)", "Extended voice speeds (up to 2.5x)");
        put("sec_forward_voice_info", "از اکشن‌های TalkBack روی پیام صوتی یا دکمه‌های نوار پخش برای پرش سریع و تغییر سرعت استفاده کنید.", "Use TalkBack message actions or player controls to skip forward/back and change playback speed.");

        put("sec_updates_about", "به‌روزرسانی و درباره ساراگرام", "Updates & About Saragram");
        put("auto_check_updates", "بررسی خودکار به‌روزرسانی", "Check for updates automatically");
        put("check_updates_now", "بررسی به‌روزرسانی همین حالا", "Check for updates now");
        put("open_channel", "کانال رسمی آوانت (@avanet_team)", "Official Channel (@avanet_team)");
        put("open_github", "مخزن متن‌باز در گیتهاب", "Open-source repository on GitHub");
        put("about_footer_fmt", "ساراگرام نسخه %s\nطراحی‌شده با تمرکز بر دسترس‌پذیری نابینایان توسط محمد مهدی هاشم‌بیگی (@avanet_team)", "Saragram v%s\nAccessibility-focused messenger by Mohamad Mehdi Hashembeigi (@avanet_team)");

        put("forward_no_quote", "فوروارد بدون نقل‌قول", "Forward without quote");
        put("acc_copy_text", "کپی متن پیام", "Copy message text");
        put("acc_reply_msg", "پاسخ به پیام", "Reply to message");
        put("acc_fwd_no_quote", "فوروارد بدون نقل‌قول", "Forward without quote");
        put("acc_voice_back_fmt", "عقب بردن %d ثانیه", "Rewind %d seconds");
        put("acc_voice_forward_fmt", "جلو بردن %d ثانیه", "Fast forward %d seconds");
        put("acc_voice_speed_fmt", "تغییر سرعت پخش (فعلی %s)", "Change playback speed (current %s)");
        put("acc_pinned_chat", "پین شده", "Pinned");
        put("acc_copied_announcement", "متن پیام کپی شد", "Message text copied");
        put("acc_replying_announcement", "آماده نوشتن پاسخ", "Replying to message");
        put("acc_playing_now", "در حال پخش", "Playing");
        put("acc_paused_now", "متوقف شده", "Paused");
        put("acc_speed_fmt", "سرعت %s", "Speed %s");
        put("acc_position_fmt", "%s از %s", "%s of %s");
        put("acc_player_speed_fmt", "سرعت پخش، فعلی %s", "Playback speed, currently %s");
        put("acc_speed_changed_fmt", "سرعت پخش %s برابر", "Playback speed %sx");
        put("acc_seek_start", "ابتدای فایل صوتی", "Start of audio");
        put("acc_speed_25x", "خیلی سریع (2.5x)", "Ultra fast (2.5x)");

        put("update_checking", "در حال بررسی نسخه جدید ساراگرام...", "Checking for Saragram updates...");
        put("update_up_to_date", "جدیدترین نسخه ساراگرام روی گوشی شما نصب است.", "You already have the latest version of Saragram.");
        put("update_check_failed", "امکان بررسی به‌روزرسانی نبود. اتصال اینترنت را بررسی کنید.", "Could not check for updates. Check your internet connection.");
        put("update_available_title_fmt", "نسخه جدید ساراگرام (%s)", "Saragram Update Available (%s)");
        put("update_size_fmt", "حجم فایل: %s", "File size: %s");
        put("update_no_notes", "توضیحات این نسخه در گیتهاب ثبت شده است.", "Release notes are available on GitHub.");
        put("update_download_install", "دانلود و نصب", "Download & Install");
        put("update_later", "بعداً", "Later");
        put("update_skip", "رد کردن این نسخه", "Skip this version");
        put("update_downloading_title", "در حال دانلود ساراگرام", "Downloading Saragram");
        put("update_downloading_progress_fmt", "در حال دانلود... %d%% (%s از %s)", "Downloading... %d%% (%s of %s)");
        put("update_downloading_unknown_fmt", "در حال دانلود... %s", "Downloading... %s");
        put("update_download_failed", "دانلود به‌روزرسانی ناموفق بود. دوباره تلاش کنید.", "Update download failed. Please try again.");
        put("update_install_error", "فایل دانلود شد اما باز کردن نصب‌کننده ناموفق بود.", "APK downloaded, but launching the installer failed.");
        put("cancel", "لغو", "Cancel");
        put("ok", "باشه", "OK");
    }

    private SaragramStrings() {
    }

    private static void put(String key, String fa, String en) {
        FA.put(key, fa);
        EN.put(key, en);
    }

    public static boolean isPersian() {
        try {
            LocaleController lc = LocaleController.getInstance();
            if (lc != null) {
                LocaleController.LocaleInfo info = lc.getCurrentLocaleInfo();
                if (info != null) {
                    if (isPersianCode(info.shortName) || isPersianCode(info.pluralLangCode) || isPersianCode(info.baseLangCode)) {
                        return true;
                    }
                }
                Locale locale = lc.getCurrentLocale();
                if (locale != null && isPersianCode(locale.getLanguage())) {
                    return true;
                }
            }
        } catch (Throwable ignore) {
        }
        Locale def = Locale.getDefault();
        return def != null && isPersianCode(def.getLanguage());
    }

    private static boolean isPersianCode(String code) {
        if (TextUtils.isEmpty(code)) {
            return false;
        }
        String lower = code.toLowerCase(Locale.US);
        return lower.equals("fa") || lower.startsWith("fa_") || lower.startsWith("fa-");
    }

    public static String get(String key) {
        Map<String, String> table = isPersian() ? FA : EN;
        String value = table.get(key);
        if (value == null) {
            value = EN.get(key);
        }
        return value != null ? value : key;
    }

    public static String format(String key, Object... args) {
        String template = get(key);
        try {
            String formatted = String.format(isPersian() ? new Locale("fa") : Locale.US, template, args);
            return isPersian() ? toPersianDigits(formatted) : formatted;
        } catch (Throwable e) {
            return template;
        }
    }

    public static String toPersianDigits(String input) {
        if (TextUtils.isEmpty(input)) {
            return input;
        }
        StringBuilder sb = new StringBuilder(input.length());
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c >= '0' && c <= '9') {
                sb.append((char) ('۰' + (c - '0')));
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}

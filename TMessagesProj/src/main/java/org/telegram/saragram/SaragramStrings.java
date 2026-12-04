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
        put("settings_subtitle", "پروکسی هوشمند، تقویم شمسی، شخصی‌سازی و امکانات پیشرفته", "Auto-proxy, calendar, customization & tools");
        put("settings_help_header", "پشتیبانی و درباره ساراگرام", "Saragram Support & Info");

        // Universal flagship onboarding slides
        put("intro_1_title", "ساراگرام", "Saragram");
        put("intro_1_msg", "پیام‌رسان سریع، ایمن و هوشمند با امکانات کاربردی و تجربه کاربری روان برای همه.", "A fast, secure, and smart messenger packed with practical tools and a smooth experience for everyone.");
        put("intro_2_title", "اتصال هوشمند و پروکسی خودکار", "Smart Auto-Proxy");
        put("intro_2_msg", "پروکسی‌های سالم را به صورت خودکار از چندین منبع پیدا و تست می‌کند و هر زمان نیاز باشد به سریع‌ترین سرور وصل می‌شود.", "Automatically discovers and benchmarks fresh proxies from multiple sources, connecting to the fastest one whenever needed.");
        put("intro_3_title", "تقویم شمسی و شخصی‌سازی", "Persian Calendar & Customization");
        put("intro_3_msg", "تقویم شمسی یکپارچه در تمام بخش‌ها، مخفی‌کردن شماره یا استوری‌ها، نمایش شناسه عددی و استفاده از فونت سیستم.", "Native Persian calendar across chats, optional phone and stories hiding, profile numeric IDs, and system font support.");
        put("intro_4_title", "کنترل حرفه‌ای ویس و فوروارد", "Pro Voice & Forwarding");
        put("intro_4_msg", "عقب و جلو بردن دقیق پیام‌های صوتی، سرعت پخش تا ۲.۵ برابر، کنترل سنسور مجاورت و فوروارد بدون نقل‌قول یا کپشن.", "Precision voice seeking, playback speeds up to 2.5x, proximity sensor control, and forwarding without quotes or captions.");
        put("intro_5_title", "ایمنی بیشتر در چت و تماس", "Smart Safeguards");
        put("intro_5_msg", "تأیید قبل از تماس صوتی و تصویری، تأیید قبل از ارسال استیکر و گیف و جلوگیری از پرش ناخواسته به کانال بعدی.", "Optional confirmations before placing calls or sending stickers and GIFs, plus protection against accidental channel swipes.");
        put("intro_6_title", "آزاد، شفاف و همیشه به‌روز", "Open & Always Up to Date");
        put("intro_6_msg", "متن‌باز، ایمن و مجهز به سامانه بررسی و دریافت مستقیم نسخه‌های جدید درون خود برنامه.", "Open-source, reliable, and equipped with seamless built-in update notifications and direct installation.");

        // Hub categories
        put("sec_categories", "امکانات ساراگرام", "Saragram Features");
        put("cat_proxy", "اتصال هوشمند و پروکسی خودکار", "Smart Connection & Auto-Proxy");
        put("cat_general", "عمومی و ظاهر", "General & Appearance");
        put("cat_chat", "چت، فوروارد و رسانه", "Chats, Forwarding & Media");
        put("cat_accessibility", "دسترس‌پذیری", "Accessibility");
        put("sec_categories_info", "تمام قابلیت‌های اختصاصی ساراگرام را بر اساس دسته‌بندی به سادگی مدیریت کنید.", "Manage all Saragram features cleanly by category.");

        // Smart Auto-Proxy screen
        put("sec_proxy_mode", "وضعیت اتصال خودکار", "Auto-Proxy Mode");
        put("proxy_mode", "حالت پروکسی خودکار", "Auto-proxy mode");
        put("proxy_mode_smart", "هوشمند (فقط در صورت قطع اتصال)", "Smart (only when blocked)");
        put("proxy_mode_always", "همیشه فعال", "Always on");
        put("proxy_mode_off", "خاموش", "Off");
        put("proxy_status_label", "وضعیت فعلی", "Current status");
        put("proxy_status_searching", "در حال جستجو...", "Searching...");
        put("proxy_status_fetching", "در حال دریافت لیست پروکسی‌ها...", "Fetching proxy lists...");
        put("proxy_status_testing_fmt", "در حال تست سرعت %d پروکسی...", "Testing %d proxies...");
        put("proxy_status_connected", "متصل به پروکسی", "Connected via proxy");
        put("proxy_status_connected_ping_fmt", "متصل (%d میلی‌ثانیه)", "Connected (%d ms)");
        put("proxy_status_fetch_failed", "دریافت لیست پروکسی ناموفق بود", "Failed to fetch proxy lists");
        put("proxy_status_none_reachable", "پروکسی پاسخ‌گو پیدا نشد؛ دوباره تلاش کنید", "No reachable proxy found; try again");
        put("sec_proxy_actions", "کنترل و منابع پروکسی", "Controls & Sources");
        put("proxy_find_now", "یافتن و اتصال به قوی‌ترین پروکسی همین حالا", "Find & connect fastest proxy now");
        put("proxy_disable_now", "قطع پروکسی فعلی", "Disconnect current proxy");
        put("proxy_open_list", "مشاهده لیست پروکسی‌ها", "Open proxy list");
        put("proxy_custom_source", "لینک منبع اختصاصی پروکسی", "Custom proxy source URL");
        put("proxy_custom_source_hint", "https://example.com/proxies.txt", "https://example.com/proxies.txt");
        put("proxy_custom_source_unset", "تنظیم نشده", "Not set");
        put("proxy_info_footer", "در حالت هوشمند، ساراگرام ابتدا اتصال مستقیم یا فیلترشکن شما را بررسی می‌کند و فقط در صورت اختلال، به صورت خودکار از چندین منبع معتبر و آینه CDN سریع‌ترین پروکسی را پیدا و متصل می‌کند.", "In Smart mode, Saragram respects your direct connection or VPN and only searches multi-source CDN mirrors for the fastest MTProto proxy when direct connection stalls.");

        // General & Appearance screen
        put("sec_calendar", "تقویم و زمان", "Calendar & Time");
        put("jalali_mode", "تقویم شمسی (جلالی)", "Persian (Jalali) calendar");
        put("jalali_auto", "خودکار در زبان فارسی", "Auto for Persian");
        put("jalali_always", "همیشه فعال", "Always on");
        put("jalali_off", "خاموش", "Off");
        put("show_time_seconds", "نمایش ثانیه در ساعت پیام‌ها", "Show seconds in message timestamps");
        put("sec_calendar_info", "در حالت خودکار، هر زمان زبان برنامه فارسی باشد تاریخ چت‌ها، پیام‌ها و آخرین بازدید به صورت شمسی نمایش داده می‌شود.", "In auto mode, chat dates, message timestamps, and last seen use the Persian calendar whenever Persian is selected.");

        put("sec_general_ui", "حریم خصوصی و ظاهر", "Privacy & Interface");
        put("hide_phone_settings", "مخفی کردن شماره تلفن در تنظیمات", "Hide phone number in Settings");
        put("show_id_profile", "نمایش شناسه عددی (ID) در پروفایل", "Show numeric ID in profiles");
        put("hide_stories", "مخفی کردن نوار استوری‌ها در لیست چت", "Hide Stories bar in chat list");
        put("use_system_font", "استفاده از فونت پیش‌فرض سیستم", "Use system font");
        put("sec_general_ui_info", "شناسه عددی در صفحه پروفایل کاربران، گروه‌ها و کانال‌ها نمایش داده می‌شود و با یک لمس کپی خواهد شد. برای اعمال کامل فونت سیستم روی تمام بخش‌ها، برنامه را یک بار ببندید و دوباره باز کنید.", "Numeric IDs appear in user, group, and channel profiles with tap-to-copy. Restart Saragram once to apply the system font across every view.");
        put("profile_id_label", "شناسه عددی (ID)", "Numeric ID");
        put("profile_id_copied", "شناسه عددی کپی شد", "Numeric ID copied");

        // Chat, Forward & Media screen
        put("sec_forward", "فوروارد پیشرفته", "Advanced Forwarding");
        put("show_fwd_no_quote", "نمایش «فوروارد بدون نقل‌قول» در منو", "Show \"Forward without quote\" in menu");
        put("fwd_no_quote_default", "حذف خودکار نام فرستنده هنگام فوروارد", "Hide sender name by default");
        put("fwd_hide_caption_default", "حذف خودکار کپشن هنگام فوروارد", "Hide media caption by default");

        put("sec_voice_media", "پخش ویس و رسانه", "Voice & Media Playback");
        put("voice_skip_step", "گام جلو و عقب بردن ویس", "Voice seek step");
        put("voice_skip_seconds_fmt", "%d ثانیه", "%d seconds");
        put("extended_voice_speeds", "سرعت‌های گسترده پخش ویس (تا 2.5x)", "Extended voice speeds (up to 2.5x)");
        put("disable_proximity", "غیرفعال کردن سنسور مجاورت هنگام پخش ویس", "Disable proximity sensor during voice playback");

        put("sec_chat_safety", "ایمنی و کنترل چت", "Chat Safeguards");
        put("confirm_call", "تأیید قبل از برقراری تماس", "Confirm before placing calls");
        put("confirm_sticker_gif", "تأیید قبل از ارسال استیکر و گیف", "Confirm before sending stickers & GIFs");
        put("disable_next_channel", "غیرفعال کردن رفتن به کانال بعدی با کشیدن صفحه", "Disable pull-up to next channel");
        put("sec_forward_voice_info", "این گزینه‌ها از تماس یا ارسال ناخواسته جلوگیری می‌کنند و کنترل دقیق‌تری روی پخش پیام‌های صوتی و فوروارد به شما می‌دهند.", "These options prevent accidental calls or sends and give you finer control over voice playback and forwarding.");

        // Confirmation dialogs
        put("confirm_call_title", "تأیید برقراری تماس", "Confirm Call");
        put("confirm_call_msg_fmt", "آیا می‌خواهید با %s تماس صوتی برقرار کنید؟", "Start a voice call with %s?");
        put("confirm_video_call_msg_fmt", "آیا می‌خواهید با %s تماس تصویری برقرار کنید؟", "Start a video call with %s?");
        put("confirm_group_call_msg_fmt", "آیا می‌خواهید تماس صوتی در «%s» را شروع کنید؟", "Start a voice chat in \"%s\"?");
        put("call_action", "تماس", "Call");
        put("confirm_sticker_title", "ارسال استیکر", "Send Sticker");
        put("confirm_sticker_msg", "آیا این استیکر ارسال شود؟", "Send this sticker?");
        put("confirm_gif_title", "ارسال گیف", "Send GIF");
        put("confirm_gif_msg", "آیا این گیف ارسال شود؟", "Send this GIF?");
        put("send_action", "ارسال", "Send");

        // Accessibility screen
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

        // Updates & About
        put("sec_updates_about", "به‌روزرسانی و درباره ساراگرام", "Updates & About Saragram");
        put("auto_check_updates", "بررسی خودکار به‌روزرسانی", "Check for updates automatically");
        put("check_updates_now", "بررسی به‌روزرسانی همین حالا", "Check for updates now");
        put("open_channel", "کانال رسمی آوانت (@avanet_team)", "Official Channel (@avanet_team)");
        put("open_github", "مخزن متن‌باز در گیتهاب", "Open-source repository on GitHub");
        put("about_footer_fmt", "ساراگرام نسخه %s\nطراحی و توسعه‌یافته توسط محمد مهدی هاشم‌بیگی (@avanet_team)", "Saragram v%s\nDesigned and developed by Mohamad Mehdi Hashembeigi (@avanet_team)");

        // Runtime actions & announcements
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

        // Auto-updater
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
        put("save", "ذخیره", "Save");
        put("clear", "پاک کردن", "Clear");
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

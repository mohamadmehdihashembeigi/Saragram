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
        put("settings_subtitle", "پروکسی خودکار، فونت، تقویم شمسی و شخصی‌سازی", "Auto-proxy, fonts, calendar & customization");
        put("settings_help_header", "پشتیبانی و درباره", "Support & About");

        // Onboarding slides
        put("intro_1_title", "ساراگرام", "Saragram");
        put("intro_1_msg", "پیام‌رسان سریع، ایمن و سبک با ابزارهای کاربردی برای استفاده روزمره.", "A fast, secure, and clean messenger packed with practical everyday tools.");
        put("intro_2_title", "اتصال هوشمند", "Smart Connection");
        put("intro_2_msg", "پروکسی‌های سالم را خودکار پیدا و اتصال واقعی‌شان را تست می‌کند تا همیشه آنلاین بمانید.", "Automatically finds fresh proxies and verifies real connectivity so you stay online.");
        put("intro_3_title", "فونت و تقویم شمسی", "Fonts & Persian Calendar");
        put("intro_3_msg", "تقویم شمسی یکپارچه، فونت‌های فارسی آماده یا فایل فونت دلخواه و شخصی‌سازی کامل ظاهر.", "Built-in Persian calendar, curated or custom device fonts, and deep UI customization.");
        put("intro_4_title", "کنترل ویس و فوروارد", "Voice & Forwarding");
        put("intro_4_msg", "عقب و جلو بردن دقیق ویس، سرعت پخش تا ۲.۵ برابر، کنترل سنسور مجاورت و فوروارد بدون نقل‌قول.", "Precision voice seeking, up to 2.5x playback speed, proximity control, and quote-free forwarding.");
        put("intro_5_title", "ایمنی و سرعت بیشتر", "Safeguards & Speed");
        put("intro_5_msg", "تأیید قبل از تماس یا ارسال استیکر و ویس، دانلود خودکار خاموش و سرعت بالاتر در دریافت فایل‌ها.", "Optional confirmations before calls or sends, auto-download off by default, and faster downloads.");
        put("intro_6_title", "متن‌باز و همیشه به‌روز", "Open & Up to Date");
        put("intro_6_msg", "آزاد، شفاف و مجهز به دریافت مستقیم نسخه‌های جدید از داخل خود برنامه.", "Open-source and equipped with seamless built-in update checks and direct installation.");

        // Hub categories
        put("sec_categories", "دسته‌بندی‌ها", "Categories");
        put("cat_proxy", "اتصال هوشمند", "Smart Connection");
        put("cat_general", "ظاهر و فونت", "Appearance & Fonts");
        put("cat_chat", "چت و رسانه", "Chats & Media");
        put("cat_accessibility", "دسترس‌پذیری", "Accessibility");
        put("sec_categories_info", "امکانات ساراگرام را بر اساس هر بخش تنظیم کنید.", "Configure Saragram features by category.");

        // Smart Connection screen
        put("sec_proxy_mode", "حالت اتصال", "Connection Mode");
        put("proxy_mode", "پروکسی خودکار", "Auto-proxy");
        put("proxy_mode_smart", "هوشمند (هنگام قطع اتصال)", "Smart (when blocked)");
        put("proxy_mode_always", "همیشه روشن", "Always on");
        put("proxy_mode_off", "خاموش", "Off");
        put("proxy_status_label", "وضعیت", "Status");
        put("proxy_status_searching", "در حال جستجو...", "Searching...");
        put("proxy_status_fetching", "در حال دریافت پروکسی‌ها...", "Fetching proxies...");
        put("proxy_status_testing_fmt", "بررسی %d پروکسی...", "Testing %d proxies...");
        put("proxy_status_verifying_fmt", "تست سرور %d از %d (%d میلی‌ثانیه)...", "Verifying %d/%d (%d ms)...");
        put("proxy_status_connecting", "در حال اتصال...", "Connecting...");
        put("proxy_status_connected", "متصل", "Connected");
        put("proxy_status_connected_ping_fmt", "متصل (%d میلی‌ثانیه)", "Connected (%d ms)");
        put("proxy_status_fetch_failed", "دریافت لیست پروکسی ناموفق بود", "Failed to fetch proxy lists");
        put("proxy_status_none_reachable", "پروکسی سالمی پیدا نشد؛ دوباره تلاش کنید", "No reachable proxy found; try again");
        put("proxy_status_connect_failed", "اتصال پایدار برقرار نشد؛ دوباره امتحان کنید", "Could not establish connection; retry");
        put("sec_proxy_actions", "ابزارها و منابع", "Controls & Sources");
        put("proxy_find_now", "اتصال به سریع‌ترین پروکسی", "Connect to fastest proxy");
        put("proxy_disable_now", "قطع پروکسی", "Disconnect proxy");
        put("proxy_open_list", "لیست پروکسی‌ها", "Proxy list");
        put("proxy_custom_source", "منبع اختصاصی پروکسی", "Custom proxy source");
        put("proxy_custom_source_hint", "https://example.com/proxies.txt", "https://example.com/proxies.txt");
        put("proxy_custom_source_unset", "تنظیم نشده", "Not set");
        put("proxy_info_footer", "پروکسی‌های سالم را خودکار پیدا و اتصال واقعی‌شان را تست می‌کند. پروکسی‌های از کار افتاده حذف می‌شوند و در صورت تمام شدن لیست، پروکسی جدید جایگزین می‌شود.", "Finds working proxies automatically and verifies real datacenter connectivity. Unavailable entries are pruned automatically and replaced with fresh ones when needed.");

        // Appearance & Fonts screen
        put("sec_fonts", "فونت", "Font");
        put("app_font", "فونت برنامه", "App font");
        put("import_custom_font", "انتخاب فایل فونت از گوشی", "Pick font file from device");
        put("font_default", "پیش‌فرض ساراگرام", "Saragram Default");
        put("font_system", "فونت سیستم", "System Font");
        put("font_vazirmatn", "وزیرمتن (Vazirmatn)", "Vazirmatn");
        put("font_sahel", "ساحل (Sahel)", "Sahel");
        put("font_estedad", "استعداد (Estedad)", "Estedad");
        put("font_shabnam", "شبنم (Shabnam)", "Shabnam");
        put("font_custom", "فونت انتخابی", "Custom Font");
        put("font_imported_ok", "فونت اعمال شد. برای تغییر در همه صفحات، برنامه را یک بار ببندید و باز کنید.", "Font applied. Restart Saragram once to update every screen.");
        put("font_import_failed", "فایل انتخاب‌شده فونت معتبر TTF یا OTF نیست.", "Selected file is not a valid TTF or OTF font.");
        put("sec_fonts_info", "از فونت‌های فارسی آماده استفاده کنید یا فایل فونت TTF/OTF دلخواه خود را انتخاب کنید.", "Choose a built-in Persian font or pick any TTF/OTF file from your device.");

        put("sec_calendar", "تقویم و ساعت", "Calendar & Time");
        put("jalali_mode", "تقویم شمسی", "Persian calendar");
        put("jalali_auto", "خودکار در زبان فارسی", "Auto for Persian");
        put("jalali_always", "همیشه روشن", "Always on");
        put("jalali_off", "خاموش", "Off");
        put("show_time_seconds", "نمایش ثانیه در ساعت پیام‌ها", "Show seconds in timestamps");
        put("sec_calendar_info", "در حالت خودکار، هر زمان زبان برنامه فارسی باشد تاریخ‌ها به صورت شمسی نمایش داده می‌شوند.", "In auto mode, dates use the Persian calendar whenever Persian language is active.");

        put("sec_header_chatlist", "لیست چت‌ها و نوار بالا", "Chat List & Header");
        put("show_name_in_header", "نمایش نام شما در نوار بالا", "Show your name in header");
        put("hide_stories", "مخفی کردن نوار استوری‌ها", "Hide Stories bar");
        put("hide_fab", "مخفی کردن دکمه چت جدید", "Hide compose button");
        put("disable_swipe_archive", "غیرفعال کردن آرشیو با کشیدن", "Disable swipe to archive");
        put("disable_folder_swipe", "غیرفعال کردن تغییر پوشه با کشیدن", "Disable folder swipe gesture");
        put("hide_all_chats_tab", "مخفی کردن تب «همه چت‌ها»", "Hide \"All Chats\" tab");

        put("sec_general_ui", "پروفایل و ظاهر", "Profile & Interface");
        put("hide_phone_settings", "مخفی کردن شماره در تنظیمات", "Hide phone in Settings");
        put("hide_phone_profile", "مخفی کردن شماره در پروفایل من", "Hide phone in My Profile");
        put("show_id_profile", "نمایش شناسه عددی در پروفایل", "Show numeric ID in profiles");
        put("show_dc_profile", "نمایش دیتاسنتر (DC) در پروفایل", "Show datacenter (DC) in profiles");
        put("hide_chat_avatars", "مخفی کردن آواتارها در گروه", "Hide avatars in groups");
        put("disable_sticker_emoji_autoplay", "توقف انیمیشن خودکار استیکر و ایموجی", "Disable sticker & emoji autoplay");
        put("exact_file_size", "نمایش حجم دقیق فایل‌ها", "Show exact file sizes");
        put("confirm_exit_app", "تأیید خروج با دوبار برگشت", "Double-tap back to exit");
        put("use_system_font", "استفاده از فونت سیستم", "Use system font");
        put("sec_general_ui_info", "شناسه عددی و دیتاسنتر در پروفایل کاربران، گروه‌ها و کانال‌ها نمایش داده می‌شود و با لمس کپی خواهد شد.", "Numeric ID and datacenter appear in user, group, and channel profiles with tap-to-copy.");
        put("profile_id_label", "شناسه عددی", "Numeric ID");
        put("profile_dc_label", "دیتاسنتر", "Datacenter");
        put("profile_id_dc_label", "شناسه و دیتاسنتر", "ID & Datacenter");
        put("profile_id_copied", "کپی شد", "Copied");

        put("sec_links", "لینک‌ها و مرورگر", "Links & Browser");
        put("open_links_external", "باز کردن لینک‌ها در مرورگر گوشی", "Open links in external browser");
        put("clean_tracking_links", "حذف کدهای ردیابی از لینک‌ها", "Strip tracking parameters from links");
        put("sec_links_info", "پارامترهای ردیابی مانند utm و igsh قبل از باز شدن لینک به صورت خودکار پاک می‌شوند.", "Tracking parameters such as utm and igsh are removed automatically before opening links.");

        // Chats & Media screen
        put("sec_speed_media", "سرعت و کیفیت رسانه", "Speed & Media Quality");
        put("download_speed_boost", "افزایش سرعت دانلود", "Download speed boost");
        put("send_hq_photos", "ارسال پیش‌فرض عکس با کیفیت بالا", "Send photos in HD by default");
        put("keep_original_filename", "حفظ نام اصلی فایل هنگام ذخیره", "Keep original filename on save");

        put("sec_forward", "منوی پیام و فوروارد", "Message Menu & Forwarding");
        put("double_tap_action", "عملکرد دو بار لمس پیام", "Message double-tap action");
        put("dt_reaction", "واکنش سریع (پیش‌فرض)", "Quick reaction (Default)");
        put("dt_reply", "پاسخ به پیام", "Reply");
        put("dt_copy", "کپی متن", "Copy text");
        put("dt_forward", "فوروارد", "Forward");
        put("dt_save", "ذخیره در پیام‌های ذخیره‌شده", "Save to Saved Messages");
        put("dt_none", "غیرفعال", "Disabled");
        put("saved_to_cloud", "در پیام‌های ذخیره‌شده ذخیره شد", "Saved to Saved Messages");
        put("show_jump_first_msg", "گزینه «رفتن به اولین پیام» در منوی چت", "\"Jump to first message\" in chat menu");
        put("jump_first_msg", "رفتن به اولین پیام", "Jump to first message");
        put("show_fwd_no_quote", "گزینه «فوروارد بدون نقل‌قول» در منو", "\"Forward without quote\" in menu");
        put("menu_save_cloud", "گزینه «ذخیره در پیام‌های ذخیره‌شده» در منو", "\"Save to Saved Messages\" in menu");
        put("menu_repeat_msg", "گزینه «تکرار پیام» در منو", "\"Repeat message\" in menu");
        put("menu_msg_details", "گزینه «جزئیات پیام» در منو", "\"Message details\" in menu");
        put("fwd_no_quote_default", "حذف خودکار نام فرستنده هنگام فوروارد", "Hide sender name by default");
        put("fwd_hide_caption_default", "حذف خودکار کپشن هنگام فوروارد", "Hide caption by default");

        put("sec_voice_media", "ویس و ویدیو", "Voice & Video");
        put("voice_skip_step", "گام جلو و عقب بردن ویس", "Voice seek step");
        put("voice_skip_seconds_fmt", "%d ثانیه", "%d seconds");
        put("extended_voice_speeds", "سرعت پخش ویس تا ۲.۵ برابر", "Extended voice speeds (up to 2.5x)");
        put("disable_proximity", "غیرفعال کردن سنسور مجاورت", "Disable proximity sensor");
        put("disable_next_voice_autoplay", "توقف پخش خودکار ویس بعدی", "Disable next voice autoplay");
        put("rear_camera_round_video", "شروع ویدیومسیج با دوربین پشت", "Start video messages with rear camera");
        put("dont_pause_music_video", "عدم قطع موزیک هنگام دیدن ویدیو", "Keep music playing during videos");

        put("sec_chat_safety", "چت و ایمنی", "Chat & Safeguards");
        put("hide_channel_bottom_bar", "مخفی کردن نوار پایین کانال‌ها", "Hide channel bottom bar");
        put("hide_chat_gift_button", "مخفی کردن دکمه هدیه در کادر چت", "Hide gift button in input bar");
        put("confirm_call", "تأیید قبل از تماس", "Confirm before calls");
        put("confirm_sticker_gif", "تأیید قبل از ارسال استیکر و گیف", "Confirm before stickers & GIFs");
        put("confirm_voice_video_msg", "تأیید قبل از ارسال ویس و ویدیومسیج", "Confirm before voice & video notes");
        put("disable_next_channel", "غیرفعال کردن رفتن به کانال بعدی", "Disable pull-up to next channel");
        put("sec_forward_voice_info", "دانلود خودکار رسانه در نصب اولیه خاموش است و در بخش داده‌ها و حافظه قابل تغییر است.", "Media auto-download is off by default on fresh installs and can be changed in Data and Storage.");

        // Confirmation & Details dialogs
        put("confirm_call_title", "تأیید تماس", "Confirm Call");
        put("confirm_call_msg_fmt", "با %s تماس صوتی برقرار شود؟", "Start a voice call with %s?");
        put("confirm_video_call_msg_fmt", "با %s تماس تصویری برقرار شود؟", "Start a video call with %s?");
        put("confirm_group_call_msg_fmt", "تماس صوتی در «%s» شروع شود؟", "Start a voice chat in \"%s\"?");
        put("call_action", "تماس", "Call");
        put("confirm_sticker_title", "ارسال استیکر", "Send Sticker");
        put("confirm_sticker_msg", "این استیکر ارسال شود؟", "Send this sticker?");
        put("confirm_gif_title", "ارسال گیف", "Send GIF");
        put("confirm_gif_msg", "این گیف ارسال شود؟", "Send this GIF?");
        put("confirm_voice_title", "ارسال پیام ضبط‌شده", "Send Recorded Message");
        put("confirm_voice_msg", "این پیام ارسال شود؟", "Send this recorded message?");
        put("discard_action", "حذف", "Discard");
        put("send_action", "ارسال", "Send");

        put("save_to_cloud_action", "ذخیره در پیام‌های ذخیره‌شده", "Save to Saved Messages");
        put("repeat_msg_action", "تکرار پیام", "Repeat message");
        put("msg_details_action", "جزئیات پیام", "Message details");
        put("msg_details_title", "جزئیات پیام", "Message Details");
        put("msg_details_id", "شناسه پیام", "Message ID");
        put("msg_details_chat_id", "شناسه چت", "Chat ID");
        put("msg_details_sender_id", "شناسه فرستنده", "Sender ID");
        put("msg_details_date", "تاریخ و ساعت", "Date & Time");
        put("msg_details_edit_date", "آخرین ویرایش", "Edited");
        put("msg_details_file", "نام فایل", "File name");
        put("msg_details_mime", "نوع فایل", "File type");
        put("msg_details_size", "حجم فایل", "File size");
        put("msg_details_dc", "دیتاسنتر", "Datacenter");
        put("copy_action", "کپی", "Copy");
        put("press_back_again_exit", "برای خروج دوباره دکمه برگشت را بزنید", "Press back again to exit");

        // Accessibility screen
        put("sec_accessibility", "دسترس‌پذیری", "Accessibility");
        put("sec_accessibility_info", "تنظیمات اختصاصی TalkBack و Jieshuo برای خوانش دقیق‌تر پیام‌ها و کنترل سریع.", "Screen-reader options for TalkBack and Jieshuo for clearer reading and direct actions.");
        put("fix_wrong_today", "اصلاح تاریخ پیام‌ها در صفحه‌خوان", "Fix message dates for screen readers");
        put("quick_msg_actions", "اکشن‌های سریع روی پیام‌ها", "Quick actions on messages");
        put("announce_pinned", "اعلام چت‌های پین شده", "Announce pinned chats");
        put("announce_playback", "اعلام صوتی تغییرات پخش ویس", "Announce voice seek & speed");
        put("hide_read_status", "مخفی کردن «خوانده شده» در خوانش پیام", "Omit \"Read\" status in messages");
        put("hide_views", "مخفی کردن تعداد بازدید در خوانش پیام", "Omit view count in messages");
        put("hide_reactions", "مخفی کردن ری‌اکشن‌ها در خوانش پیام", "Omit reactions in messages");
        put("compact_chat_list", "خوانش فشرده لیست چت‌ها", "Compact chat list reading");

        // Updates & About
        put("sec_updates_about", "به‌روزرسانی و درباره", "Updates & About");
        put("auto_check_updates", "بررسی خودکار به‌روزرسانی", "Auto-check for updates");
        put("check_updates_now", "بررسی به‌روزرسانی", "Check for updates");
        put("open_channel", "کانال آوانت (@avanet_team)", "Official Channel (@avanet_team)");
        put("open_github", "گیتهاب ساراگرام", "Saragram on GitHub");
        put("about_footer_fmt", "ساراگرام نسخه %s\nتوسعه‌یافته توسط محمد مهدی هاشم‌بیگی (@avanet_team)", "Saragram v%s\nDeveloped by Mohamad Mehdi Hashembeigi (@avanet_team)");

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
        put("update_checking", "در حال بررسی نسخه جدید...", "Checking for updates...");
        put("update_up_to_date", "جدیدترین نسخه ساراگرام روی گوشی شما نصب است.", "You already have the latest version of Saragram.");
        put("update_check_failed", "بررسی به‌روزرسانی ناموفق بود. اتصال اینترنت را بررسی کنید.", "Could not check for updates. Check your internet connection.");
        put("update_available_title_fmt", "نسخه جدید ساراگرام (%s)", "Saragram Update (%s)");
        put("update_size_fmt", "حجم فایل: %s", "File size: %s");
        put("update_no_notes", "توضیحات این نسخه در گیتهاب ثبت شده است.", "Release notes are available on GitHub.");
        put("update_download_install", "دانلود و نصب", "Download & Install");
        put("update_later", "بعداً", "Later");
        put("update_skip", "رد کردن این نسخه", "Skip this version");
        put("update_downloading_title", "در حال دانلود ساراگرام", "Downloading Saragram");
        put("update_downloading_progress_fmt", "در حال دانلود... %d%% (%s از %s)", "Downloading... %d%% (%s of %s)");
        put("update_downloading_unknown_fmt", "در حال دانلود... %s", "Downloading... %s");
        put("update_download_failed", "دانلود ناموفق بود. دوباره تلاش کنید.", "Download failed. Please try again.");
        put("update_install_error", "فایل دانلود شد اما نصب‌کننده باز نشد.", "APK downloaded, but launching the installer failed.");
        put("cancel", "لغو", "Cancel");
        put("ok", "باشه", "OK");
        put("save", "ذخیره", "Save");
        put("clear", "پاک کردن", "Clear");

        // Phase 5 Pro Features & Voice Changer
        put("upload_speed_boost", "افزایش سرعت آپلود", "Upload speed boost");
        put("show_google_translate", "گزینه «ترجمه با گوگل» در منوی پیام", "\"Google Translate\" in message menu");
        put("gtranslate_action", "ترجمه با گوگل", "Translate (Google)");
        put("gtranslate_title", "ترجمه", "Translation");
        put("gtranslate_to_en", "به انگلیسی", "To English");
        put("gtranslate_to_fa", "به فارسی", "To Persian");
        put("gtranslate_failed", "ترجمه ناموفق بود؛ اتصال اینترنت را بررسی کنید", "Translation failed; check connection");

        put("show_user_msgs_filter", "گزینه «پیام‌های این کاربر» در گروه‌ها", "\"User messages\" in group menu");
        put("user_msgs_action", "پیام‌های این کاربر", "User's messages");
        put("show_delete_my_msgs", "گزینه «حذف همه پیام‌های من» در گروه‌ها", "\"Delete all my messages\" in group menu");
        put("delete_my_msgs_action", "حذف همه پیام‌های من", "Delete all my messages");
        put("delete_my_msgs_title", "حذف پیام‌های من", "Delete My Messages");
        put("delete_my_msgs_confirm", "تمام پیام‌هایی که در این گروه ارسال کرده‌اید حذف شوند؟ این عمل قابل بازگشت نیست.", "Delete all messages you sent in this group? This cannot be undone.");
        put("delete_action", "حذف", "Delete");
        put("delete_my_msgs_done_fmt", "%d پیام شما حذف شد", "Deleted %d of your messages");
        put("delete_my_msgs_none", "پیامی از شما در این گروه پیدا نشد", "No messages from you found in this group");

        put("show_direct_phone_chat", "گزینه «چت با شماره تلفن» در منوی اصلی", "\"Chat by phone\" in main menu");
        put("direct_phone_title", "چت با شماره تلفن", "Chat by phone number");
        put("direct_phone_desc", "شماره را بدون نیاز به ذخیره در مخاطبین وارد کنید.", "Enter a phone number to open a chat without saving it.");
        put("direct_phone_hint", "0912... یا +98912...", "+98912...");
        put("open_chat_action", "باز کردن چت", "Open chat");
        put("direct_phone_invalid", "شماره واردشده معتبر نیست", "Invalid phone number");
        put("direct_phone_not_found", "کاربری با این شماره پیدا نشد یا دسترسی شماره را بسته است", "No user found or phone lookup is restricted");

        put("show_mark_all_read", "گزینه «خوانده‌شده کردن همه چت‌ها» در منو", "\"Mark all as read\" in main menu");
        put("mark_all_read_action", "خوانده‌شده کردن همه چت‌ها", "Mark all chats as read");
        put("mark_all_read_confirm", "همه چت‌های خوانده‌نشده این پوشه به عنوان خوانده‌شده علامت بخورند؟", "Mark all unread chats in this folder as read?");
        put("mark_all_read_done_fmt", "%d چت خوانده‌شده شد", "Marked %d chats as read");
        put("mark_all_read_none", "چت خوانده‌نشده‌ای در این پوشه نیست", "No unread chats in this folder");

        put("show_account_age", "نمایش تاریخ تقریبی ساخت اکانت در پروفایل", "Show estimated account age in profile");
        put("profile_account_age_label", "ساخت اکانت (تقریبی)", "Account created (est.)");
        put("account_age_older", "قبل از ۱۳۹۳ (۲۰۱۴)", "Before 2014");
        put("account_age_newer", "۱۴۰۵ یا جدیدتر", "2026 or newer");
        put("account_age_jalali_fmt", "حدود %s (%d)", "Around %s (%d)");
        put("account_age_greg_fmt", "~%s %d", "~%s %d");

        put("hide_channel_share_btn", "مخفی کردن دکمه اشتراک‌گذاری کنار پست‌های کانال", "Hide channel share button");
        put("disable_heavy_blur", "حالت فوق‌سریع (حذف بلور سنگین)", "Performance mode (disable heavy blur)");

        put("sec_backup", "پشتیبان‌گیری", "Backup & Restore");
        put("backup_export", "ذخیره تنظیمات ساراگرام (JSON)", "Export Saragram settings (JSON)");
        put("backup_import", "بازیابی تنظیمات ساراگرام", "Restore Saragram settings");
        put("backup_export_ok", "فایل پشتیبان تنظیمات ذخیره شد", "Settings backup saved");
        put("backup_export_failed", "ذخیره فایل پشتیبان ناموفق بود", "Failed to save backup");
        put("backup_import_ok", "تنظیمات ساراگرام با موفقیت بازیابی شد", "Saragram settings restored");
        put("backup_import_failed", "فایل انتخاب‌شده پشتیبان معتبر ساراگرام نیست", "Selected file is not a valid Saragram backup");

        put("voice_changer", "تغییر صدا", "Voice Changer");
        put("show_voice_changer_menu", "گزینه «تغییر صدا» در منوی چت‌ها", "\"Voice Changer\" in chat menu");
        put("vc_normal", "عادی (خاموش)", "Normal (Off)");
        put("vc_robot", "ربات", "Robot");
        put("vc_deep", "بم / عمیق", "Deep / Bass");
        put("vc_high", "زیر / کودک", "High / Chipmunk");
        put("vc_echo", "اکو / سالن", "Echo / Hall");
        put("vc_radio", "رادیو / تلفن", "Radio / Phone");
        put("vc_selected_fmt", "تغییر صدا: %s", "Voice Changer: %s");

        // Phase 6 Studio Voice Quality & 20 New Features
        put("voice_quality", "کیفیت ضبط ویس", "Voice recording quality");
        put("vq_standard", "عادی (30 kbps)", "Standard (30 kbps)");
        put("vq_hd", "باکیفیت (64 kbps)", "HD (64 kbps)");
        put("vq_studio", "استودیویی (96 kbps)", "Studio (96 kbps)");
        put("clean_mic_source", "ضبط شفاف میکروفون (بدون فیلتر خفه‌کننده)", "Clean microphone capture");
        put("voice_noise_suppression", "حذف نویز هوشمند (RNNoise)", "Noise suppression (RNNoise)");
        put("use_legacy_voice_recorder", "استفاده از موتور ضبط کلاسیک ویس", "Use classic voice recorder");

        put("qr_login_btn", "ورود سریع با کد QR", "Log in with QR Code");
        put("qr_login_title", "ورود با کد QR", "QR Code Login");
        put("qr_login_loading", "در حال ساخت کد QR...", "Generating QR code...");
        put("qr_login_hint", "در دستگاه دیگر (گوشی یا کامپیوتر) وارد تنظیمات ← دستگاه‌ها ← اتصال دستگاه جدید شوید و این کد را اسکن کنید.", "On another logged-in device, open Settings > Devices > Link Desktop Device and scan this code.");
        put("qr_login_2fa_note", "رمز دوم (تأیید دو مرحله‌ای) فعال است؛ لطفاً با شماره وارد شوید.", "Two-step password is enabled; please sign in using your phone number.");
        put("qr_login_failed", "ساخت کد QR ناموفق بود. اتصال اینترنت یا پروکسی را بررسی کنید.", "Failed to generate QR code. Check connection or proxy.");
        put("login_app_code_tip", "نکته: کد ورود به پیام‌های تلگرام شما در دستگاه یا نسخه دیگر ارسال شده است.", "Note: The code was sent to your Telegram messages on another active session.");

        put("show_mention_all", "گزینه «منشن همه (@all)» در گروه‌ها", "\"Mention all (@all)\" in group menu");
        put("mention_all_action", "منشن همه اعضا (@all)", "Mention all (@all)");
        put("mention_all_no_members", "لیست اعضای گروه هنوز بارگذاری نشده است", "Group members list is not loaded yet");
        put("mention_all_inserted_fmt", "%d عضو در کادر پیام منشن شدند", "Inserted mentions for %d members");

        put("enable_profile_notes", "یادداشت شخصی محلی در پروفایل چت‌ها", "Local private notes in profiles");
        put("profile_note_label", "یادداشت شخصی", "Personal Note");
        put("profile_note_empty", "افزودن یادداشت...", "Add a note...");
        put("profile_note_hint", "یادداشت خصوصی (فقط روی گوشی شما ذخیره می‌شود)", "Private note (stored locally on your device)");
        put("profile_note_saved", "یادداشت ذخیره شد", "Note saved");

        put("remember_video_speed", "حفظ سرعت پخش ویدیو برای ویدیوهای بعدی", "Remember video playback speed");
        put("video_swipe_gestures", "تنظیم نور و صدا با کشیدن روی صفحه ویدیو", "Swipe for brightness & volume on videos");
        put("gesture_brightness_fmt", "روشنایی: %d%%", "Brightness: %d%%");
        put("gesture_volume_fmt", "صدا: %d%%", "Volume: %d%%");

        put("disable_swipe_reply", "غیرفعال کردن کشیدن پیام برای پاسخ", "Disable swipe to reply");
        put("disable_haptic_feedback", "غیرفعال کردن لرزش و ویبره دکمه‌ها", "Disable haptic vibration");

        put("show_jump_msg_id", "گزینه «پرش به شماره پیام» در منوی چت", "\"Jump to message ID\" in chat menu");
        put("jump_msg_id_action", "پرش به شماره پیام", "Jump to message ID");
        put("jump_msg_id_hint", "شماره پیام (مثلاً 1250)", "Message ID (e.g. 1250)");
        put("jump_action", "برو", "Go");

        put("hide_join_leave_msgs", "مخفی کردن پیام‌های عضویت و خروج در گروه‌ها", "Hide join & leave messages in groups");
        put("show_save_voice_downloads", "گزینه «ذخیره ویس/ویدیومسیج در Downloads»", "\"Save voice/video note\" in menu");
        put("save_voice_action", "ذخیره در Downloads", "Save to Downloads");
        put("save_voice_not_downloaded", "ابتدا ویس یا ویدیومسیج را دانلود کنید", "Please download the voice/video note first");
        put("save_voice_done_fmt", "ذخیره شد: %s", "Saved: %s");
        put("save_voice_failed", "ذخیره فایل ناموفق بود", "Failed to save file");

        put("hide_keyboard_on_scroll", "مخفی کردن خودکار کیبورد هنگام اسکرول چت", "Hide keyboard when scrolling chat");
        put("confirm_external_links", "تأیید و نمایش دامنه قبل از باز کردن لینک خارجی", "Confirm external links (anti-phishing)");
        put("confirm_link_title", "باز کردن لینک خارجی", "Open External Link");
        put("confirm_link_msg_fmt", "دامنه: %s\n\nآدرس کامل:\n%s", "Domain: %s\n\nFull URL:\n%s");
        put("open_link_action", "باز کردن", "Open");

        put("unlimited_photo_zoom", "زوم نامحدود عکس‌ها (تا ۱۰ برابر)", "Unlimited photo zoom (up to 10x)");
        put("show_weekday_dates", "نمایش نام روز هفته در تاریخ جداکننده چت‌ها", "Show weekday in chat date headers");
        put("always_show_proxy_icon", "نمایش دائمی آیکون پروکسی در نوار بالا", "Always show proxy icon in header");

        put("sticker_size", "اندازه استیکرها در چت", "Sticker size in chats");
        put("sticker_size_normal", "عادی (۱۰۰٪)", "Normal (100%)");
        put("sticker_size_medium", "متوسط (۷۸٪)", "Medium (78%)");
        put("sticker_size_small", "کوچک (۶۰٪)", "Small (60%)");
        put("disable_big_emojis", "غیرفعال کردن بزرگ‌نمایی ایموجی‌های تکی", "Disable big single emojis");
        put("hide_similar_channels", "مخفی کردن باکس «کانال‌های مشابه»", "Hide \"Similar Channels\" box");
        put("disable_video_gif_autoplay", "توقف پخش خودکار ویدیوها و گیف‌ها", "Disable video & GIF autoplay");

        put("quick_cache_clean", "پاکسازی سریع کش", "Quick cache cleaner");
        put("cache_calculating", "در حال محاسبه...", "Calculating...");
        put("cache_clean_confirm_fmt", "حدود %s فایل کش موقت پاک شود؟ (پیام‌ها و حساب کاربری شما دست نمی‌خورند.)", "Clear approximately %s of temporary cache? (Your messages and accounts remain intact.)");
        put("cache_clean_done_fmt", "%s فضای خالی آزاد شد", "Freed %s of storage");
        put("cache_already_clean", "کش برنامه خالی است", "Cache is already clean");

        // Phase 7: Search, Stereo/48kHz/256kbps Voice, Progress %, Privacy/Ghost/Anti-Delete, Accessibility & 19 Pro Tools
        put("settings_search_hint", "جستجو در تنظیمات ساراگرام...", "Search Saragram settings...");
        put("settings_search_empty", "تنظیمی با این عبارت پیدا نشد", "No matching settings found");
        put("settings_search_results_fmt", "نتایج جستجو (%d)", "Search results (%d)");
        put("cat_privacy", "حریم خصوصی و حالت روح", "Privacy & Ghost Mode");
        put("cat_privacy_on", "حالت روح فعال", "Ghost active");

        // Studio voice stereo, sample rate, extended bitrates, boost, output, sleep timer
        put("vq_ultra", "فوق‌استودیویی (۱۲۸ کیلوبیت)", "Ultra Studio (128 kbps)");
        put("vq_master", "مسترینگ (۱۹۲ کیلوبیت)", "Mastering (192 kbps)");
        put("vq_max", "حداکثر کیفیت (۲۵۶ کیلوبیت)", "Maximum (256 kbps)");
        put("voice_channel_mode", "حالت کانال ضبط ویس", "Voice recording channels");
        put("vch_auto", "خودکار (استریو در گوشی‌های پشتیبان)", "Auto (Stereo if supported)");
        put("vch_stereo", "استریو (۲ کاناله)", "Stereo (2-channel)");
        put("vch_mono", "مونو (تک‌کاناله)", "Mono (1-channel)");
        put("voice_sample_rate", "سمپل‌ریت ضبط ویس", "Voice sample rate");
        put("voice_volume_boost", "تقویت صدای ویس‌ها و ویدیومسیج‌های کم‌صدا (تا ۲۰۰٪)", "Boost quiet voice & video notes (up to 200%)");
        put("voice_output_mode", "خروجی پخش ویس", "Voice playback output");
        put("vout_auto", "خودکار", "Auto");
        put("vout_speaker", "همیشه بلندگو", "Always speaker");
        put("vout_earpiece", "همیشه گوشی تماس", "Always earpiece");

        put("sleep_timer_title", "تایمر خواب پخش صدا", "Audio sleep timer");
        put("sleep_off", "خاموش", "Off");
        put("sleep_15m", "۱۵ دقیقه", "15 minutes");
        put("sleep_30m", "۳۰ دقیقه", "30 minutes");
        put("sleep_60m", "۶۰ دقیقه", "60 minutes");
        put("sleep_end_track", "پایان همین فایل", "End of current track");
        put("sleep_remaining_fmt", "%d دقیقه باقی‌مانده", "%d min remaining");
        put("sleep_set_fmt", "تایمر خواب تنظیم شد: %s", "Sleep timer: %s");
        put("sleep_triggered", "تایمر خواب تمام شد و پخش متوقف گردید", "Sleep timer finished, playback paused");

        // Upload & download progress %
        put("show_progress_percent", "نمایش و خوانش درصد دانلود و آپلود رسانه‌ها", "Show & announce upload/download percentage");
        put("acc_downloading_pct_fmt", "در حال دانلود %d درصد", "Downloading %d%%");

        // Accessibility: Screen curtain & exact counts
        put("hide_chat_appearance", "مخفی کردن ظاهر گفتگوها و پیام‌ها", "Hide chat & message appearance");
        put("hide_chat_appearance_info", "از ترسیم گفتگوها و پیام‌ها صرف‌نظر می‌کند؛ صفحه‌خوان سریع‌تر می‌شود و صفحه از دید اطرافیان پنهان می‌ماند، در حالی که همه‌چیز برای صفحه‌خوان خوانا است.", "Skips visual drawing of chat lists and messages for faster screen-reader response and visual privacy while keeping everything readable.");
        put("exact_counts", "اعلام تعداد دقیق اعضا و بازدیدها", "Show & announce exact member and view counts");

        // Composer hides, pinned bar, custom download folder, account switcher
        put("hide_send_as_btn", "پنهان کردن دکمه «ارسال به عنوان»", "Hide \"Send As\" button");
        put("hide_ai_editor_btn", "پنهان کردن دکمه ویرایشگر هوش مصنوعی", "Hide AI editor button");
        put("hide_rich_editor_btn", "پنهان کردن دکمه ویرایشگر پیشرفته", "Hide advanced editor button");
        put("hide_pinned_msg", "پنهان کردن پیام سنجاق‌شده در گفتگوها", "Hide pinned message bar in chats");
        put("hide_visual_reactions", "مخفی کردن ری‌اکشن‌های زیر پیام‌ها", "Hide reactions under messages");

        put("custom_download_dir", "پوشه ذخیره فایل‌های دانلودی", "Custom downloads folder");
        put("custom_download_dir_default", "پیش‌فرض سیستم (Downloads)", "System default (Downloads)");
        put("custom_download_dir_saved", "پوشه ذخیره فایل‌ها تنظیم شد", "Custom downloads folder saved");
        put("custom_download_dir_reset", "پوشه دانلود به حالت پیش‌فرض برگشت", "Reset downloads folder to default");
        put("custom_download_dir_reset_action", "بازگشت به پیش‌فرض", "Reset to default");
        put("custom_download_dir_pick_action", "انتخاب پوشه جدید", "Choose folder");

        put("show_account_switcher", "نمایش دکمه تعویض سریع حساب در نوار بالا", "Show quick account switcher in header");
        put("switch_account_title", "تعویض حساب", "Switch Account");
        put("add_account_action", "افزودن حساب جدید", "Add account");

        // Privacy, Ghost, Anti-Delete, Edit History, Sponsor, Ads
        put("sec_ghost_mode", "حالت روح (پیش‌فرض خاموش)", "Ghost Mode (default off)");
        put("ghost_dont_read", "نخواندن پیام‌ها (ارسال نشدن تیک دوم)", "Don't send read receipts");
        put("ghost_dont_type", "مخفی کردن وضعیت در حال نوشتن و ضبط ویس", "Hide typing & recording status");
        put("ghost_stay_offline", "آنلاین نشدن (ماندن در وضعیت آفلاین)", "Stay offline (don't appear online)");
        put("ghost_read_on_send", "خوانده شدن خودکار هنگام ارسال پاسخ", "Mark as read when I reply");
        put("sec_ghost_info", "تمامی گزینه‌های حالت روح به صورت پیش‌فرض خاموش هستند و هر زمان می‌توانید جداگانه روشن یا خاموش کنید.", "All ghost mode options are off by default and can be toggled individually at any time.");

        put("sec_anti_delete", "ضد حذف و تاریخچه ویرایش (آنتی‌دلیت)", "Anti-Delete & Edit History");
        put("anti_delete_enabled", "جلوگیری از حذف پیام‌ها توسط دیگران (آنتی‌دلیت)", "Keep deleted messages locally (Anti-Delete)");
        put("save_edit_history", "ذخیره متن قبلی پیام‌های ویرایش‌شده", "Save previous text of edited messages");
        put("clear_antidelete_data", "پاک‌سازی آرشیو پیام‌های حذف و ویرایش‌شده", "Clear deleted & edit history archive");
        put("clear_antidelete_confirm", "تمام نشانگرهای حذف و تاریخچه ویرایش‌های ذخیره‌شده پاک شوند؟", "Clear all saved deleted markers and edit history?");
        put("clear_antidelete_done", "آرشیو ضد حذف و ویرایش پاک شد", "Anti-delete & edit history cleared");
        put("sec_antidelete_info", "پیام‌هایی که پس از فعال‌سازی حذف شوند با برچسب «حذف‌شده» روی گوشی شما باقی می‌مانند و نسخه‌های قبلی پیام‌های ویرایش‌شده از منوی «تاریخچه ویرایش» و «جزئیات پیام» قابل مشاهده هستند.", "Messages deleted after enabling remain locally with a Deleted tag, and edited versions are viewable in Edit History and Message Details.");
        put("msg_deleted_tag", "حذف‌شده", "Deleted");
        put("msg_details_status", "وضعیت محلی", "Local status");
        put("edit_history_title", "تاریخچه ویرایش‌ها", "Edit History");
        put("edit_history_version_fmt", "نسخه %d (%s):", "Version %d (%s):");
        put("edit_history_current", "نسخه فعلی:", "Current version:");

        put("sec_local_privacy", "حریم خصوصی محلی", "Local Privacy");
        put("local_chat_lock", "قفل اختصاصی چت‌های منتخب با رمز پین", "Per-chat local PIN lock");
        put("chat_lock_change_pin", "تنظیم یا تغییر رمز قفل چت‌ها", "Set or change chat lock PIN");
        put("chat_lock_pin_set", "تنظیم شده", "Set");
        put("chat_lock_pin_not_set", "تنظیم نشده", "Not set");
        put("chat_lock_set_pin_title", "تعیین رمز قفل چت", "Set Chat Lock PIN");
        put("chat_lock_set_pin_hint", "حداقل ۴ رقم وارد کنید", "Enter at least 4 digits");
        put("chat_lock_pin_short", "رمز باید حداقل ۴ رقم باشد", "PIN must be at least 4 digits");
        put("chat_lock_pin_saved", "رمز قفل چت ذخیره شد", "Chat lock PIN saved");
        put("chat_lock_enter_pin_title", "ورود رمز قفل چت", "Enter Chat Lock PIN");
        put("chat_lock_enter_pin_hint", "رمز پین را وارد کنید", "Enter PIN");
        put("chat_lock_wrong_pin", "رمز اشتباه است", "Incorrect PIN");
        put("chat_lock_lock_action", "قفل کردن این گفتگو", "Lock this chat");
        put("chat_lock_unlock_action", "برداشتن قفل این گفتگو", "Unlock this chat");
        put("chat_lock_locked_done", "این گفتگو قفل شد", "Chat locked");
        put("chat_lock_unlocked_done", "قفل این گفتگو برداشته شد", "Chat unlocked");

        put("strip_photo_exif", "حذف اطلاعات محرمانه EXIF (لوکیشن و مدل گوشی) از عکس‌ها", "Strip EXIF metadata (GPS/camera) from photos");
        put("disable_cloud_drafts", "غیرفعال کردن همگام‌سازی پیش‌نویس‌های ابری", "Disable cloud draft synchronization");
        put("disable_search_history", "غیرفعال کردن ذخیره تاریخچه جستجوها", "Disable saving search history");
        put("clear_search_history", "پاک‌سازی یک‌ضربه تاریخچه جستجو", "Clear search history now");
        put("search_history_cleared", "تاریخچه جستجو پاک شد", "Search history cleared");

        put("sec_ads_sponsor", "اسپانسر و تبلیغات (اختیاری)", "Sponsor & Ads (Optional)");
        put("hide_proxy_sponsor", "مخفی کردن کانال اسپانسر پروکسی", "Hide proxy sponsor channel");
        put("disable_ads", "غیرفعال کردن پیام‌های تبلیغاتی تلگرام", "Disable sponsored messages & ads");
        put("sec_ads_sponsor_info", "این گزینه‌ها پیش‌فرض خاموش هستند و صرفاً نمایش محلی کانال حامی پروکسی و تبلیغات را کنترل می‌کنند.", "These options are off by default and control local display of proxy sponsor channels and ads.");

        // 19 Pro Tools strings
        put("auto_split_long_msgs", "تقسیم خودکار پیام‌های طولانی‌تر از ۴۰۹۶ کاراکتر", "Auto-split messages longer than 4096 chars");
        put("show_outgoing_translate", "گزینه «ترجمه متن کادر» قبل از ارسال در منوی چت", "\"Translate draft\" before sending in chat menu");
        put("outgoing_translate_target", "زبان مقصد ترجمه قبل از ارسال", "Outgoing translate target language");
        put("outgoing_translate_action", "ترجمه متن کادر", "Translate draft text");
        put("outgoing_translate_empty", "ابتدا متنی در کادر پیام بنویسید", "Type a message in the input box first");
        put("outgoing_translate_done", "متن کادر ترجمه شد", "Draft text translated");

        put("enable_inline_calc", "ماشین‌حساب هوشمند داخل کادر چت (مثل =250000*12)", "Inline calculator in chat (=250000*12)");
        put("show_text_tools", "ابزار اصلاح سریع متن (اعداد و فاصله‌ها) در منوی چت", "Quick text tools (digits & spacing) in chat menu");
        put("text_tools_title", "ابزارهای اصلاح متن", "Quick Text Tools");
        put("text_tools_empty", "کادر پیام خالی است", "Message input is empty");
        put("text_tool_to_fa_digits", "تبدیل اعداد به فارسی (۱۲۳)", "Convert digits to Persian");
        put("text_tool_to_en_digits", "تبدیل اعداد به انگلیسی (123)", "Convert digits to English");
        put("text_tool_clean_spaces", "حذف فاصله‌های اضافه و مرتب‌سازی خطوط", "Clean extra spaces & blank lines");
        put("text_tool_eval_calc", "محاسبه عبارت ریاضی (=)", "Evaluate math expression");
        put("text_tool_calc_invalid", "عبارت ریاضی معتبر نیست", "Invalid math expression");
        put("text_tools_applied", "اصلاح متن اعمال شد", "Text updated");

        put("show_bookmarks_feature", "فعال کردن بوک‌مارک (نشانه‌گذاری) پیام‌ها", "Enable message bookmarks");
        put("bookmarks_title", "پیام‌های نشانه‌گذاری‌شده", "Bookmarked Messages");
        put("bookmarks_empty", "هنوز پیامی نشانه‌گذاری نکرده‌اید. با فعال کردن بوک‌مارک، از منوی هر پیام می‌توانید آن را اینجا ذخیره کنید.", "No bookmarked messages yet. Enable bookmarks and save any message from its popup menu.");
        put("bookmarks_count_fmt", "نشانه‌ها (%d)", "Bookmarks (%d)");
        put("bookmarks_hint", "برای پرش مستقیم به اصل پیام لمس کنید؛ برای حذف، طولانی نگه دارید.", "Tap a bookmark to jump to the original message; long-press to remove.");
        put("bookmark_add_action", "نشانه‌گذاری پیام", "Bookmark message");
        put("bookmark_remove_action", "حذف نشانه", "Remove bookmark");
        put("bookmark_added", "پیام نشانه‌گذاری شد", "Message bookmarked");
        put("bookmark_removed", "نشانه پیام حذف شد", "Bookmark removed");
        put("bookmark_remove_title", "حذف نشانه پیام", "Remove Bookmark");
        put("bookmark_media_fallback", "پیام رسانه‌ای", "Media message");

        put("enable_reading_pos_memory", "حافظه موقعیت خواندن (برگشت به محل قبلی در چت)", "Reading position memory (return to previous spot)");
        put("read_pos_back_action", "برگشت به محل قبلی خواندن", "Return to previous reading spot");
        put("read_pos_none", "هنوز موقعیت قبلی در این گفتگو ثبت نشده است", "No previous reading position saved in this chat yet");

        put("show_qr_generator", "ساخت سریع QR Code برای پیام، کاربر و کانال", "Quick QR Code generator for messages & profiles");
        put("qr_gen_title", "کد QR", "QR Code");
        put("qr_gen_action", "ساخت کد QR", "Generate QR Code");

        put("show_unread_header", "نمایش تعداد چت‌های خوانده‌نشده در عنوان هدر", "Show unread chats count in header");
        put("show_proxy_ping_header", "نمایش پینگ زنده پروکسی در عنوان هدر", "Show live proxy ping in header");

        put("sec_menu_customizer", "شخصی‌سازی منوی اصلی و تنظیمات", "Menu Customizer");
        put("hide_menu_wallet", "مخفی کردن کیف پول (Wallet)", "Hide Wallet");
        put("hide_menu_premium", "مخفی کردن گزینه پرمیوم در تنظیمات", "Hide Premium in Settings");
        put("hide_menu_calls", "مخفی کردن «تماس‌ها» از منوی اصلی", "Hide Calls from main menu");
        put("hide_menu_contacts", "مخفی کردن «مخاطبین» از منوی اصلی", "Hide Contacts from main menu");
        put("hide_menu_saved", "مخفی کردن «پیام‌های ذخیره‌شده» از منوی اصلی", "Hide Saved Messages from main menu");

        put("selective_cache_clean", "پاک‌سازی انتخابی کش", "Selective cache cleaner");
        put("cache_cat_images", "فقط عکس‌ها", "Photos only");
        put("cache_cat_videos", "فقط ویدیوها", "Videos only");
        put("cache_cat_audio", "فقط ویس‌ها و صداها", "Voices & audio only");
        put("cache_cat_docs", "فقط اسناد و فایل‌ها", "Documents & files only");
        put("cache_cat_older_7d", "فایل‌های کش قدیمی‌تر از ۷ روز", "Cached files older than 7 days");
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

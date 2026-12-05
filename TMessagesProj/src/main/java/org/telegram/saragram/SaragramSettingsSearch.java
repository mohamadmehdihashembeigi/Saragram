package org.telegram.saragram;

import android.text.TextUtils;

import org.telegram.ui.ActionBar.BaseFragment;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Bilingual keyword search engine across all Saragram settings.
 */
public final class SaragramSettingsSearch {

    public interface BoolGetter {
        boolean get();
    }

    public interface BoolSetter {
        void set(boolean v);
    }

    public interface ActionRunner {
        void run(BaseFragment host);
    }

    public static final class Entry {
        public final int id;
        public final String titleKey;
        public final String categoryKey;
        public final String keywords;
        public final BoolGetter getter;
        public final BoolSetter setter;
        public final ActionRunner action;

        public Entry(int id, String titleKey, String categoryKey, String keywords, BoolGetter getter, BoolSetter setter, ActionRunner action) {
            this.id = id;
            this.titleKey = titleKey;
            this.categoryKey = categoryKey;
            this.keywords = keywords == null ? "" : keywords.toLowerCase(Locale.ROOT);
            this.getter = getter;
            this.setter = setter;
            this.action = action;
        }

        public boolean isToggle() {
            return getter != null && setter != null;
        }
    }

    private static List<Entry> entries;

    private SaragramSettingsSearch() {
    }

    private static List<Entry> getEntries() {
        if (entries != null) {
            return entries;
        }
        List<Entry> list = new ArrayList<>();
        int id = 5000;

        // Categories & pickers
        addNav(list, id++, "cat_proxy", "sec_categories", "پروکسی اتصال هوشمند فیلترشکن mtproto proxy smart auto", f -> f.presentFragment(new SaragramProxySettingsActivity()));
        addNav(list, id++, "app_font", "cat_general", "فونت قلم وزیر ساحل استعداد شبنم فونت دلخواه font ttf", f -> f.presentFragment(new SaragramGeneralSettingsActivity()));
        addNav(list, id++, "jalali_mode", "cat_general", "تقویم شمسی تاریخ جلالی فارسی calendar jalali persian date", f -> f.presentFragment(new SaragramGeneralSettingsActivity()));
        addNav(list, id++, "custom_download_dir", "cat_general", "پوشه دانلود مسیر ذخیره فایل فولدر download folder directory", f -> f.presentFragment(new SaragramGeneralSettingsActivity()));
        addNav(list, id++, "voice_quality", "cat_chat", "کیفیت ویس صدا بیت ریت استودیو 96 128 192 256 opus bitrate voice quality", f -> f.presentFragment(new SaragramChatSettingsActivity()));
        addNav(list, id++, "voice_channel_mode", "cat_chat", "استریو مونو ضبط صدا دو کاناله stereo mono voice record", f -> f.presentFragment(new SaragramChatSettingsActivity()));
        addNav(list, id++, "voice_sample_rate", "cat_chat", "سمپل ریت 48000 هرتز sample rate khz voice", f -> f.presentFragment(new SaragramChatSettingsActivity()));
        addNav(list, id++, "voice_output_mode", "cat_chat", "بلندگو اسپیکر گوشی تماس خروجی صدا speaker earpiece voice", f -> f.presentFragment(new SaragramChatSettingsActivity()));
        addNav(list, id++, "sleep_timer_title", "cat_chat", "تایمر خواب پخش ویس پادکست موزیک sleep timer", f -> SaragramSleepTimer.showPickerDialog(f.getParentActivity(), f, null));
        addNav(list, id++, "voice_changer", "cat_chat", "تغییر صدا ربات بم نازک اکو رادیو voice changer", f -> SaragramVoiceChanger.showPickerDialog(f.getParentActivity(), f, null));
        addNav(list, id++, "bookmarks_title", "cat_chat", "بوک مارک نشانه گذاری پیام مهم bookmark saved", f -> f.presentFragment(new SaragramBookmarksActivity()));
        addNav(list, id++, "selective_cache_clean", "sec_backup", "کش حافظه پاکسازی حذف ویدیو عکس فایل cache clean storage", f -> SaragramCacheCleaner.showSelectiveCleanerDialog(f.getParentActivity(), f, null));
        addNav(list, id++, "double_tap_action", "cat_chat", "دو بار ضربه ریپلای ری اکشن double tap", f -> f.presentFragment(new SaragramChatSettingsActivity()));
        addNav(list, id++, "sticker_size", "cat_general", "اندازه استیکر سایز بزرگ کوچک sticker size", f -> f.presentFragment(new SaragramGeneralSettingsActivity()));

        // Privacy, Ghost, Anti-Delete, Sponsor, Ads
        addToggle(list, id++, "ghost_dont_read", "cat_privacy", "حالت روح نخواندن پیام تیک دوم ghost read receipt", SaragramConfig::isGhostDontRead, SaragramConfig::setGhostDontRead);
        addToggle(list, id++, "ghost_dont_type", "cat_privacy", "حالت روح تایپینگ نوشتن ضبط ghost typing", SaragramConfig::isGhostDontType, SaragramConfig::setGhostDontType);
        addToggle(list, id++, "ghost_stay_offline", "cat_privacy", "حالت روح آنلاین نشدن آفلاین ghost offline online", SaragramConfig::isGhostStayOffline, SaragramConfig::setGhostStayOffline);
        addToggle(list, id++, "ghost_read_on_send", "cat_privacy", "حالت روح خواندن هنگام ارسال پاسخ ghost read on send", SaragramConfig::isGhostReadOnSend, SaragramConfig::setGhostReadOnSend);
        addToggle(list, id++, "anti_delete_enabled", "cat_privacy", "آنتی دلیت ضد حذف پیام پاک شده anti delete deleted", SaragramConfig::isAntiDeleteEnabled, SaragramConfig::setAntiDeleteEnabled);
        addToggle(list, id++, "save_edit_history", "cat_privacy", "تاریخچه ویرایش ادیت پیام قبلی edit history", SaragramConfig::isSaveEditHistoryEnabled, SaragramConfig::setSaveEditHistoryEnabled);
        addToggle(list, id++, "local_chat_lock", "cat_privacy", "قفل چت رمز پین خصوصی chat lock pin", SaragramConfig::isLocalChatLockEnabled, SaragramConfig::setLocalChatLockEnabled);
        addToggle(list, id++, "strip_photo_exif", "cat_privacy", "حذف اطلاعات عکس متادیتا لوکیشن دوربین exif metadata gps", SaragramConfig::isStripPhotoExif, SaragramConfig::setStripPhotoExif);
        addToggle(list, id++, "disable_cloud_drafts", "cat_privacy", "پیش نویس ابری درفت cloud draft sync", SaragramConfig::isDisableCloudDrafts, SaragramConfig::setDisableCloudDrafts);
        addToggle(list, id++, "disable_search_history", "cat_privacy", "تاریخچه جستجو ذخیره جستجو recent search history", SaragramConfig::isDisableSaveSearchHistory, SaragramConfig::setDisableSaveSearchHistory);
        addToggle(list, id++, "hide_proxy_sponsor", "cat_privacy", "کانال اسپانسر پروکسی حامی مخفی proxy sponsor channel", SaragramConfig::isHideProxySponsor, SaragramConfig::setHideProxySponsor);
        addToggle(list, id++, "disable_ads", "cat_privacy", "تبلیغات اسپانسر حذف تبلیغ ads sponsored", SaragramConfig::isDisableAds, SaragramConfig::setDisableAds);

        // Accessibility
        addToggle(list, id++, "hide_chat_appearance", "cat_accessibility", "مخفی کردن ظاهر گفتگو پیام پرده صفحه نابینا حریم خصوصی screen curtain hide chat", SaragramConfig::isHideChatAppearance, SaragramConfig::setHideChatAppearance);
        addToggle(list, id++, "exact_counts", "cat_accessibility", "تعداد دقیق اعضا بازدید عدد گرد exact count members views", SaragramConfig::isExactCounts, SaragramConfig::setExactCounts);
        addToggle(list, id++, "show_progress_percent", "cat_chat", "درصد دانلود آپلود پیشرفت فایل ویس progress percent upload download", SaragramConfig::isShowProgressPercent, SaragramConfig::setShowProgressPercent);
        addToggle(list, id++, "fix_wrong_today", "cat_accessibility", "اصلاح تاریخ امروز صفحه خوان تاک بک talkback date today", SaragramConfig::isFixWrongTodayEnabled, SaragramConfig::setFixWrongTodayEnabled);
        addToggle(list, id++, "quick_msg_actions", "cat_accessibility", "اکشن سریع پیام تاک بک quick actions talkback", SaragramConfig::isQuickMessageActionsEnabled, SaragramConfig::setQuickMessageActionsEnabled);
        addToggle(list, id++, "compact_chat_list", "cat_accessibility", "خوانش فشرده لیست چت صفحه خوان compact chat list", SaragramConfig::isCompactChatListReading, SaragramConfig::setCompactChatListReading);

        // Chat & Media
        addToggle(list, id++, "download_speed_boost", "cat_chat", "سرعت دانلود افزایش download speed boost", SaragramConfig::isDownloadSpeedBoostEnabled, SaragramConfig::setDownloadSpeedBoostEnabled);
        addToggle(list, id++, "upload_speed_boost", "cat_chat", "سرعت آپلود افزایش upload speed boost", SaragramConfig::isUploadSpeedBoostEnabled, SaragramConfig::setUploadSpeedBoostEnabled);
        addToggle(list, id++, "clean_mic_source", "cat_chat", "میکروفون تمیز کیفیت ویس mic clean audio", SaragramConfig::isCleanMicSource, SaragramConfig::setCleanMicSource);
        addToggle(list, id++, "voice_noise_suppression", "cat_chat", "نویزگیر rnnoise حذف نویز صدا noise suppression", SaragramConfig::isVoiceNoiseSuppression, SaragramConfig::setVoiceNoiseSuppression);
        addToggle(list, id++, "voice_volume_boost", "cat_chat", "تقویت صدا ویس بلندتر 200 درصد volume boost loud", SaragramConfig::isVoiceVolumeBoost, SaragramConfig::setVoiceVolumeBoost);
        addToggle(list, id++, "confirm_voice_video_msg", "cat_chat", "تایید قبل از ارسال ویس ویدیومسیج confirm voice video", SaragramConfig::isConfirmBeforeVoiceVideoMsg, SaragramConfig::setConfirmBeforeVoiceVideoMsg);
        addToggle(list, id++, "confirm_call", "cat_chat", "تایید قبل از تماس زنگ confirm call", SaragramConfig::isConfirmBeforeCall, SaragramConfig::setConfirmBeforeCall);
        addToggle(list, id++, "confirm_sticker_gif", "cat_chat", "تایید استیکر گیف confirm sticker gif", SaragramConfig::isConfirmBeforeStickerGif, SaragramConfig::setConfirmBeforeStickerGif);
        addToggle(list, id++, "auto_split_long_msgs", "cat_chat", "تقسیم خودکار پیام طولانی 4096 split long message", SaragramConfig::isAutoSplitLongMessages, SaragramConfig::setAutoSplitLongMessages);
        addToggle(list, id++, "show_outgoing_translate", "cat_chat", "ترجمه متن قبل ارسال مترجم کادر چت translate outgoing", SaragramConfig::isShowOutgoingTranslate, SaragramConfig::setShowOutgoingTranslate);
        addToggle(list, id++, "enable_inline_calc", "cat_chat", "ماشین حساب محاسبه گر کادر چت calculator math", SaragramConfig::isEnableInlineCalculator, SaragramConfig::setEnableInlineCalculator);
        addToggle(list, id++, "show_text_tools", "cat_chat", "اصلاح متن اعداد فارسی انگلیسی فاصله text tools digits", SaragramConfig::isShowTextTools, SaragramConfig::setShowTextTools);
        addToggle(list, id++, "show_bookmarks_feature", "cat_chat", "بوک مارک نشانه گذاری پیام bookmark", SaragramConfig::isShowBookmarksFeature, SaragramConfig::setShowBookmarksFeature);
        addToggle(list, id++, "enable_reading_pos_memory", "cat_chat", "حافظه موقعیت خواندن برگشت محل قبلی reading position scroll", SaragramConfig::isEnableReadingPositionMemory, SaragramConfig::setEnableReadingPositionMemory);
        addToggle(list, id++, "hide_send_as_btn", "cat_chat", "پنهان دکمه ارسال به عنوان فرستنده send as hide", SaragramConfig::isHideSendAsButton, SaragramConfig::setHideSendAsButton);
        addToggle(list, id++, "hide_ai_editor_btn", "cat_chat", "پنهان ویرایشگر هوش مصنوعی ai editor hide", SaragramConfig::isHideAiEditorButton, SaragramConfig::setHideAiEditorButton);
        addToggle(list, id++, "hide_rich_editor_btn", "cat_chat", "پنهان ویرایشگر پیشرفته متن rich article editor hide", SaragramConfig::isHideRichEditorButton, SaragramConfig::setHideRichEditorButton);
        addToggle(list, id++, "hide_pinned_msg", "cat_chat", "پنهان پیام سنجاق شده پین pinned message hide", SaragramConfig::isHidePinnedMessage, SaragramConfig::setHidePinnedMessage);
        addToggle(list, id++, "hide_visual_reactions", "cat_chat", "مخفی ری اکشن زیر پیام واکنش reactions hide", SaragramConfig::isHideVisualReactions, SaragramConfig::setHideVisualReactions);
        addToggle(list, id++, "show_google_translate", "cat_chat", "ترجمه گوگل رایگان پیام translate google", SaragramConfig::isShowGoogleTranslate, SaragramConfig::setShowGoogleTranslate);
        addToggle(list, id++, "show_mention_all", "cat_chat", "منشن همگانی تگ همه اعضا گروه mention all", SaragramConfig::isShowMentionAll, SaragramConfig::setShowMentionAll);
        addToggle(list, id++, "show_save_voice_downloads", "cat_chat", "ذخیره ویس ویدیومسیج دانلود save voice downloads", SaragramConfig::isShowSaveVoiceDownloads, SaragramConfig::setShowSaveVoiceDownloads);
        addToggle(list, id++, "show_jump_msg_id", "cat_chat", "پرش به شماره پیام آیدی jump message id", SaragramConfig::isShowJumpToMessageId, SaragramConfig::setShowJumpToMessageId);
        addToggle(list, id++, "hide_join_leave_msgs", "cat_chat", "مخفی پیام عضویت خروج گروه join leave", SaragramConfig::isHideJoinLeaveMessages, SaragramConfig::setHideJoinLeaveMessages);
        addToggle(list, id++, "hide_keyboard_on_scroll", "cat_chat", "بستن کیبورد اسکرول keyboard scroll", SaragramConfig::isHideKeyboardOnScroll, SaragramConfig::setHideKeyboardOnScroll);
        addToggle(list, id++, "disable_swipe_reply", "cat_chat", "کشیدن برای ریپلای غیرفعال swipe reply", SaragramConfig::isDisableSwipeToReply, SaragramConfig::setDisableSwipeToReply);
        addToggle(list, id++, "remember_video_speed", "cat_chat", "حفظ سرعت پخش ویدیو remember video speed", SaragramConfig::isRememberVideoSpeed, SaragramConfig::setRememberVideoSpeed);
        addToggle(list, id++, "video_swipe_gestures", "cat_chat", "ژست نور صدا ویدیو brightness volume gesture", SaragramConfig::isVideoSwipeGestures, SaragramConfig::setVideoSwipeGestures);
        addToggle(list, id++, "disable_video_gif_autoplay", "cat_chat", "پخش خودکار ویدیو گیف autoplay video gif", SaragramConfig::isDisableVideoGifAutoplay, SaragramConfig::setDisableVideoGifAutoplay);

        // General & Appearance & Header & Menu Customizer
        addToggle(list, id++, "show_account_switcher", "cat_general", "دکمه تعویض حساب اکانت switch account", SaragramConfig::isShowAccountSwitcherBtn, SaragramConfig::setShowAccountSwitcherBtn);
        addToggle(list, id++, "show_unread_header", "cat_general", "تعداد خوانده نشده عنوان هدر unread count header", SaragramConfig::isShowUnreadInHeader, SaragramConfig::setShowUnreadInHeader);
        addToggle(list, id++, "show_proxy_ping_header", "cat_general", "پینگ زنده پروکسی هدر proxy ping header ms", SaragramConfig::isShowProxyPingInHeader, SaragramConfig::setShowProxyPingInHeader);
        addToggle(list, id++, "show_qr_generator", "cat_general", "ساخت کیو آر کد پیام کاربر کانال qr code generator", SaragramConfig::isShowQrGenerator, SaragramConfig::setShowQrGenerator);
        addToggle(list, id++, "show_weekday_dates", "cat_general", "روز هفته تاریخ شنبه جمعه weekday date", SaragramConfig::isShowWeekdayInDates, SaragramConfig::setShowWeekdayInDates);
        addToggle(list, id++, "always_show_proxy_icon", "cat_general", "آیکون سپر پروکسی هدر proxy shield icon", SaragramConfig::isAlwaysShowProxyIcon, SaragramConfig::setAlwaysShowProxyIcon);
        addToggle(list, id++, "enable_profile_notes", "cat_general", "یادداشت پروفایل کاربر گروه note profile", SaragramConfig::isEnableProfileNotes, SaragramConfig::setEnableProfileNotes);
        addToggle(list, id++, "confirm_external_links", "cat_general", "تایید لینک بیرونی ضد فیشینگ confirm external link phishing", SaragramConfig::isConfirmExternalLinks, SaragramConfig::setConfirmExternalLinks);
        addToggle(list, id++, "unlimited_photo_zoom", "cat_general", "زوم نامحدود عکس ده برابر photo zoom 10x", SaragramConfig::isUnlimitedPhotoZoom, SaragramConfig::setUnlimitedPhotoZoom);
        addToggle(list, id++, "disable_haptic_feedback", "cat_general", "ویبره لرزش لمسی haptic vibration", SaragramConfig::isDisableHapticFeedback, SaragramConfig::setDisableHapticFeedback);
        addToggle(list, id++, "hide_menu_wallet", "cat_general", "مخفی کیف پول منو wallet menu hide", SaragramConfig::isHideMenuWallet, SaragramConfig::setHideMenuWallet);
        addToggle(list, id++, "hide_menu_premium", "cat_general", "مخفی پرمیوم منو premium menu hide", SaragramConfig::isHideMenuPremium, SaragramConfig::setHideMenuPremium);
        addToggle(list, id++, "hide_menu_calls", "cat_general", "مخفی تماس ها منو calls menu hide", SaragramConfig::isHideMenuCalls, SaragramConfig::setHideMenuCalls);
        addToggle(list, id++, "hide_menu_contacts", "cat_general", "مخفی مخاطبین منو contacts menu hide", SaragramConfig::isHideMenuContacts, SaragramConfig::setHideMenuContacts);
        addToggle(list, id++, "hide_menu_saved", "cat_general", "مخفی پیام های ذخیره منو saved messages hide", SaragramConfig::isHideMenuSaved, SaragramConfig::setHideMenuSaved);

        entries = list;
        return entries;
    }

    private static void addToggle(List<Entry> list, int id, String titleKey, String catKey, String kw, BoolGetter g, BoolSetter s) {
        list.add(new Entry(id, titleKey, catKey, kw, g, s, null));
    }

    private static void addNav(List<Entry> list, int id, String titleKey, String catKey, String kw, ActionRunner action) {
        list.add(new Entry(id, titleKey, catKey, kw, null, null, action));
    }

    public static List<Entry> search(String rawQuery) {
        List<Entry> out = new ArrayList<>();
        if (TextUtils.isEmpty(rawQuery)) {
            return out;
        }
        String q = normalize(rawQuery);
        if (q.isEmpty()) {
            return out;
        }
        String[] tokens = q.split("\\s+");
        for (Entry e : getEntries()) {
            String title = normalize(SaragramStrings.get(e.titleKey));
            String cat = normalize(SaragramStrings.get(e.categoryKey));
            String haystack = title + " " + cat + " " + normalize(e.keywords);
            boolean allMatch = true;
            for (String tok : tokens) {
                if (!tok.isEmpty() && !haystack.contains(tok)) {
                    allMatch = false;
                    break;
                }
            }
            if (allMatch) {
                out.add(e);
            }
        }
        return out;
    }

    public static Entry findById(int id) {
        for (Entry e : getEntries()) {
            if (e.id == id) {
                return e;
            }
        }
        return null;
    }

    private static String normalize(String s) {
        if (s == null) return "";
        return s.toLowerCase(Locale.ROOT)
                .replace('\u064A', '\u06CC') // Arabic Yeh -> Persian Yeh
                .replace('\u0643', '\u06A9') // Arabic Kaf -> Persian Kaf
                .replace('\u200C', ' ')      // ZWNJ -> space for forgiving search
                .trim();
    }
}

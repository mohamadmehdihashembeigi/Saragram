package org.telegram.saragram;

import android.content.Context;
import android.content.SharedPreferences;

import org.telegram.messenger.ApplicationLoader;

public final class SaragramConfig {

    private static final String PREFS_NAME = "saragram_config";

    public static final int JALALI_AUTO_PERSIAN = 0;
    public static final int JALALI_ALWAYS_ON = 1;
    public static final int JALALI_OFF = 2;

    public static final int PROXY_MODE_SMART = 0;
    public static final int PROXY_MODE_ALWAYS = 1;
    public static final int PROXY_MODE_OFF = 2;

    public static final int FONT_DEFAULT = 0;
    public static final int FONT_SYSTEM = 1;
    public static final int FONT_VAZIRMATN = 2;
    public static final int FONT_SAHEL = 3;
    public static final int FONT_ESTEDAD = 4;
    public static final int FONT_SHABNAM = 5;
    public static final int FONT_CUSTOM = 6;

    public static final int DOUBLE_TAP_REACTION = 0;
    public static final int DOUBLE_TAP_REPLY = 1;
    public static final int DOUBLE_TAP_COPY = 2;
    public static final int DOUBLE_TAP_FORWARD = 3;
    public static final int DOUBLE_TAP_SAVE = 4;
    public static final int DOUBLE_TAP_NONE = 5;

    private static final String KEY_JALALI_MODE = "jalali_mode";
    private static final String KEY_FIX_WRONG_TODAY = "fix_wrong_today";
    private static final String KEY_QUICK_MSG_ACTIONS = "quick_msg_actions";
    private static final String KEY_ANNOUNCE_PINNED = "announce_pinned";
    private static final String KEY_ANNOUNCE_PLAYBACK = "announce_playback";
    private static final String KEY_HIDE_READ_STATUS = "hide_read_status";
    private static final String KEY_HIDE_VIEWS = "hide_views";
    private static final String KEY_HIDE_REACTIONS = "hide_reactions";
    private static final String KEY_COMPACT_CHAT_LIST = "compact_chat_list";
    private static final String KEY_SHOW_FWD_NO_QUOTE = "show_fwd_no_quote";
    private static final String KEY_FWD_NO_QUOTE_DEFAULT = "fwd_no_quote_default";
    private static final String KEY_FWD_HIDE_CAPTION_DEFAULT = "fwd_hide_caption_default";
    private static final String KEY_VOICE_SKIP_SECONDS = "voice_skip_seconds";
    private static final String KEY_EXTENDED_VOICE_SPEEDS = "extended_voice_speeds";
    private static final String KEY_AUTO_CHECK_UPDATES = "auto_check_updates";
    private static final String KEY_LAST_UPDATE_CHECK = "last_update_check";
    private static final String KEY_SKIPPED_UPDATE_TAG = "skipped_update_tag";

    // Auto-proxy & universal power-user settings
    private static final String KEY_PROXY_MODE = "proxy_mode";
    private static final String KEY_PROXY_CUSTOM_URL = "proxy_custom_url";
    private static final String KEY_DISABLE_PROXIMITY = "disable_proximity";
    private static final String KEY_CONFIRM_CALL = "confirm_call";
    private static final String KEY_CONFIRM_STICKER_GIF = "confirm_sticker_gif";
    private static final String KEY_HIDE_PHONE_SETTINGS = "hide_phone_settings";
    private static final String KEY_HIDE_PHONE_PROFILE = "hide_phone_profile";
    private static final String KEY_SHOW_ID_PROFILE = "show_id_profile";
    private static final String KEY_HIDE_STORIES = "hide_stories";
    private static final String KEY_DISABLE_NEXT_CHANNEL = "disable_next_channel";
    private static final String KEY_SHOW_TIME_SECONDS = "show_time_seconds";
    private static final String KEY_USE_SYSTEM_FONT = "use_system_font";

    // Phase 3 customization, fonts & performance
    private static final String KEY_FONT_MODE = "font_mode";
    private static final String KEY_CUSTOM_FONT_NAME = "custom_font_name";
    private static final String KEY_SHOW_NAME_IN_HEADER = "show_name_in_header";
    private static final String KEY_HIDE_FAB = "hide_fab";
    private static final String KEY_DISABLE_SWIPE_ARCHIVE = "disable_swipe_archive";
    private static final String KEY_HIDE_ALL_CHATS_TAB = "hide_all_chats_tab";
    private static final String KEY_DOUBLE_TAP_ACTION = "double_tap_action";
    private static final String KEY_SHOW_JUMP_FIRST_MSG = "show_jump_first_msg";
    private static final String KEY_KEEP_ORIGINAL_FILENAME = "keep_original_filename";
    private static final String KEY_DISABLE_NEXT_VOICE_AUTOPLAY = "disable_next_voice_autoplay";
    private static final String KEY_CONFIRM_VOICE_VIDEO_MSG = "confirm_voice_video_msg";
    private static final String KEY_EXACT_FILE_SIZE = "exact_file_size";
    private static final String KEY_HIDE_CHAT_AVATARS = "hide_chat_avatars";
    private static final String KEY_DISABLE_STICKER_EMOJI_AUTOPLAY = "disable_sticker_emoji_autoplay";
    private static final String KEY_DOWNLOAD_SPEED_BOOST = "download_speed_boost";

    // Phase 4 power features (all default OFF)
    private static final String KEY_MENU_SAVE_CLOUD = "menu_save_cloud";
    private static final String KEY_MENU_REPEAT_MSG = "menu_repeat_msg";
    private static final String KEY_MENU_MSG_DETAILS = "menu_msg_details";
    private static final String KEY_SHOW_DC_PROFILE = "show_dc_profile";
    private static final String KEY_CONFIRM_EXIT_APP = "confirm_exit_app";
    private static final String KEY_DISABLE_FOLDER_SWIPE = "disable_folder_swipe";
    private static final String KEY_HIDE_CHANNEL_BOTTOM_BAR = "hide_channel_bottom_bar";
    private static final String KEY_OPEN_LINKS_EXTERNAL = "open_links_external";
    private static final String KEY_CLEAN_TRACKING_LINKS = "clean_tracking_links";
    private static final String KEY_REAR_CAMERA_ROUND_VIDEO = "rear_camera_round_video";
    private static final String KEY_DONT_PAUSE_MUSIC_VIDEO = "dont_pause_music_video";
    private static final String KEY_HIDE_CHAT_GIFT_BUTTON = "hide_chat_gift_button";

    // Phase 5 pro features (10 feature toggles default OFF; voice changer mode defaults NORMAL)
    private static final String KEY_SHOW_GOOGLE_TRANSLATE = "show_google_translate";
    private static final String KEY_UPLOAD_SPEED_BOOST = "upload_speed_boost";
    private static final String KEY_SHOW_DIRECT_PHONE_CHAT = "show_direct_phone_chat";
    private static final String KEY_SHOW_DELETE_MY_MSGS = "show_delete_my_msgs";
    private static final String KEY_SHOW_USER_MSGS_FILTER = "show_user_msgs_filter";
    private static final String KEY_SHOW_ACCOUNT_AGE = "show_account_age";
    private static final String KEY_SHOW_MARK_ALL_READ = "show_mark_all_read";
    private static final String KEY_HIDE_CHANNEL_SHARE_BTN = "hide_channel_share_btn";
    private static final String KEY_DISABLE_HEAVY_BLUR = "disable_heavy_blur";
    private static final String KEY_VOICE_CHANGER_MODE = "voice_changer_mode";
    private static final String KEY_SHOW_VOICE_CHANGER_MENU = "show_voice_changer_menu";

    // Phase 6 studio voice quality & 20 new features
    private static final String KEY_VOICE_QUALITY_MODE = "voice_quality_mode";
    private static final String KEY_CLEAN_MIC_SOURCE = "clean_mic_source";
    private static final String KEY_VOICE_NOISE_SUPPRESSION = "voice_noise_suppression";
    private static final String KEY_USE_LEGACY_VOICE_RECORDER = "use_legacy_voice_recorder";

    private static final String KEY_SHOW_MENTION_ALL = "show_mention_all";
    private static final String KEY_ENABLE_PROFILE_NOTES = "enable_profile_notes";
    private static final String KEY_REMEMBER_VIDEO_SPEED = "remember_video_speed";
    private static final String KEY_SAVED_VIDEO_SPEED = "saved_video_speed";
    private static final String KEY_VIDEO_SWIPE_GESTURES = "video_swipe_gestures";
    private static final String KEY_DISABLE_SWIPE_REPLY = "disable_swipe_reply";
    private static final String KEY_DISABLE_HAPTIC = "disable_haptic";
    private static final String KEY_SHOW_JUMP_MSG_ID = "show_jump_msg_id";
    private static final String KEY_HIDE_JOIN_LEAVE_MSGS = "hide_join_leave_msgs";
    private static final String KEY_SHOW_SAVE_VOICE_DOWNLOADS = "show_save_voice_downloads";
    private static final String KEY_HIDE_KEYBOARD_ON_SCROLL = "hide_keyboard_on_scroll";
    private static final String KEY_CONFIRM_EXTERNAL_LINKS = "confirm_external_links";
    private static final String KEY_UNLIMITED_PHOTO_ZOOM = "unlimited_photo_zoom";
    private static final String KEY_SHOW_WEEKDAY_DATES = "show_weekday_dates";
    private static final String KEY_ALWAYS_SHOW_PROXY_ICON = "always_show_proxy_icon";
    private static final String KEY_STICKER_SIZE_MODE = "sticker_size_mode";
    private static final String KEY_DISABLE_BIG_EMOJIS = "disable_big_emojis";
    private static final String KEY_HIDE_SIMILAR_CHANNELS = "hide_similar_channels";
    private static final String KEY_DISABLE_VIDEO_GIF_AUTOPLAY = "disable_video_gif_autoplay";

    private static volatile SharedPreferences prefs;

    // Incremented when TalkBack formatting toggles change so cached message accessibility text invalidates immediately.
    private static volatile int accessibilityVersion = 1;

    private SaragramConfig() {
    }

    private static SharedPreferences getPrefs() {
        if (prefs == null) {
            synchronized (SaragramConfig.class) {
                if (prefs == null && ApplicationLoader.applicationContext != null) {
                    prefs = ApplicationLoader.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                }
            }
        }
        return prefs;
    }

    public static int getAccessibilityVersion() {
        return accessibilityVersion;
    }

    public static void bumpAccessibilityVersion() {
        accessibilityVersion++;
    }

    // --- Persian Calendar ---

    public static int getJalaliMode() {
        SharedPreferences p = getPrefs();
        return p != null ? p.getInt(KEY_JALALI_MODE, JALALI_AUTO_PERSIAN) : JALALI_AUTO_PERSIAN;
    }

    public static void setJalaliMode(int mode) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putInt(KEY_JALALI_MODE, mode).apply();
        }
        bumpAccessibilityVersion();
    }

    public static boolean isJalaliEnabled() {
        int mode = getJalaliMode();
        if (mode == JALALI_ALWAYS_ON) {
            return true;
        }
        if (mode == JALALI_OFF) {
            return false;
        }
        return SaragramStrings.isPersian();
    }

    // --- Smart Auto-Proxy ---

    public static int getProxyMode() {
        SharedPreferences p = getPrefs();
        return p != null ? p.getInt(KEY_PROXY_MODE, PROXY_MODE_SMART) : PROXY_MODE_SMART;
    }

    public static void setProxyMode(int mode) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putInt(KEY_PROXY_MODE, mode).apply();
        }
    }

    public static String getCustomProxySourceUrl() {
        SharedPreferences p = getPrefs();
        return p != null ? p.getString(KEY_PROXY_CUSTOM_URL, "") : "";
    }

    public static void setCustomProxySourceUrl(String url) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putString(KEY_PROXY_CUSTOM_URL, url == null ? "" : url.trim()).apply();
        }
    }

    // --- Fonts ---

    public static int getFontMode() {
        SharedPreferences p = getPrefs();
        if (p == null) {
            return FONT_DEFAULT;
        }
        if (p.contains(KEY_FONT_MODE)) {
            return p.getInt(KEY_FONT_MODE, FONT_DEFAULT);
        }
        return p.getBoolean(KEY_USE_SYSTEM_FONT, false) ? FONT_SYSTEM : FONT_DEFAULT;
    }

    public static void setFontMode(int mode) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit()
                    .putInt(KEY_FONT_MODE, mode)
                    .putBoolean(KEY_USE_SYSTEM_FONT, mode == FONT_SYSTEM)
                    .apply();
        }
        SaragramFontManager.invalidateCache();
    }

    public static String getCustomFontName() {
        SharedPreferences p = getPrefs();
        return p != null ? p.getString(KEY_CUSTOM_FONT_NAME, "") : "";
    }

    public static void setCustomFontName(String name) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putString(KEY_CUSTOM_FONT_NAME, name == null ? "" : name.trim()).apply();
        }
    }

    public static boolean isUseSystemFont() {
        return getFontMode() == FONT_SYSTEM;
    }

    public static void setUseSystemFont(boolean value) {
        setFontMode(value ? FONT_SYSTEM : FONT_DEFAULT);
    }

    // --- Universal General, Header & Appearance Settings ---

    public static boolean isHidePhoneInSettings() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_HIDE_PHONE_SETTINGS, false);
    }

    public static void setHidePhoneInSettings(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_HIDE_PHONE_SETTINGS, value).apply();
        }
    }

    public static boolean isHidePhoneInProfile() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_HIDE_PHONE_PROFILE, false);
    }

    public static void setHidePhoneInProfile(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_HIDE_PHONE_PROFILE, value).apply();
        }
    }

    public static boolean isShowIdInProfile() {
        SharedPreferences p = getPrefs();
        return p == null || p.getBoolean(KEY_SHOW_ID_PROFILE, true);
    }

    public static void setShowIdInProfile(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_SHOW_ID_PROFILE, value).apply();
        }
    }

    public static boolean isHideStories() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_HIDE_STORIES, false);
    }

    public static void setHideStories(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_HIDE_STORIES, value).apply();
        }
    }

    public static boolean isShowTimeSeconds() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_SHOW_TIME_SECONDS, false);
    }

    public static void setShowTimeSeconds(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_SHOW_TIME_SECONDS, value).apply();
        }
        bumpAccessibilityVersion();
    }

    public static boolean isShowNameInHeader() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_SHOW_NAME_IN_HEADER, false);
    }

    public static void setShowNameInHeader(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_SHOW_NAME_IN_HEADER, value).apply();
        }
    }

    public static boolean isHideFab() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_HIDE_FAB, false);
    }

    public static void setHideFab(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_HIDE_FAB, value).apply();
        }
    }

    public static boolean isDisableSwipeArchive() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_DISABLE_SWIPE_ARCHIVE, false);
    }

    public static void setDisableSwipeArchive(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_DISABLE_SWIPE_ARCHIVE, value).apply();
        }
    }

    public static boolean isHideAllChatsTab() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_HIDE_ALL_CHATS_TAB, false);
    }

    public static void setHideAllChatsTab(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_HIDE_ALL_CHATS_TAB, value).apply();
        }
    }

    public static boolean isHideChatAvatars() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_HIDE_CHAT_AVATARS, false);
    }

    public static void setHideChatAvatars(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_HIDE_CHAT_AVATARS, value).apply();
        }
    }

    public static boolean isDisableStickerEmojiAutoplay() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_DISABLE_STICKER_EMOJI_AUTOPLAY, false);
    }

    public static void setDisableStickerEmojiAutoplay(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_DISABLE_STICKER_EMOJI_AUTOPLAY, value).apply();
        }
    }

    public static boolean isExactFileSize() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_EXACT_FILE_SIZE, false);
    }

    public static void setExactFileSize(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_EXACT_FILE_SIZE, value).apply();
        }
    }

    // --- Chat, Forward, Media & Performance Settings ---

    public static int getDoubleTapAction() {
        SharedPreferences p = getPrefs();
        return p != null ? p.getInt(KEY_DOUBLE_TAP_ACTION, DOUBLE_TAP_REACTION) : DOUBLE_TAP_REACTION;
    }

    public static void setDoubleTapAction(int action) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putInt(KEY_DOUBLE_TAP_ACTION, action).apply();
        }
    }

    public static boolean isShowJumpToFirstMessage() {
        SharedPreferences p = getPrefs();
        return p == null || p.getBoolean(KEY_SHOW_JUMP_FIRST_MSG, true);
    }

    public static void setShowJumpToFirstMessage(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_SHOW_JUMP_FIRST_MSG, value).apply();
        }
    }

    public static boolean isKeepOriginalFilename() {
        SharedPreferences p = getPrefs();
        return p == null || p.getBoolean(KEY_KEEP_ORIGINAL_FILENAME, true);
    }

    public static void setKeepOriginalFilename(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_KEEP_ORIGINAL_FILENAME, value).apply();
        }
    }

    public static boolean isDisableNextVoiceAutoplay() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_DISABLE_NEXT_VOICE_AUTOPLAY, false);
    }

    public static void setDisableNextVoiceAutoplay(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_DISABLE_NEXT_VOICE_AUTOPLAY, value).apply();
        }
    }

    public static boolean isConfirmBeforeVoiceVideoMsg() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_CONFIRM_VOICE_VIDEO_MSG, false);
    }

    public static void setConfirmBeforeVoiceVideoMsg(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_CONFIRM_VOICE_VIDEO_MSG, value).apply();
        }
    }

    public static boolean isDownloadSpeedBoostEnabled() {
        SharedPreferences p = getPrefs();
        return p == null || p.getBoolean(KEY_DOWNLOAD_SPEED_BOOST, true);
    }

    public static void setDownloadSpeedBoostEnabled(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_DOWNLOAD_SPEED_BOOST, value).apply();
        }
    }

    public static boolean isDisableProximitySensor() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_DISABLE_PROXIMITY, false);
    }

    public static void setDisableProximitySensor(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_DISABLE_PROXIMITY, value).apply();
        }
    }

    public static boolean isConfirmBeforeCall() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_CONFIRM_CALL, false);
    }

    public static void setConfirmBeforeCall(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_CONFIRM_CALL, value).apply();
        }
    }

    public static boolean isConfirmBeforeStickerGif() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_CONFIRM_STICKER_GIF, false);
    }

    public static void setConfirmBeforeStickerGif(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_CONFIRM_STICKER_GIF, value).apply();
        }
    }

    public static boolean isDisableNextChannelSwipe() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_DISABLE_NEXT_CHANNEL, false);
    }

    public static void setDisableNextChannelSwipe(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_DISABLE_NEXT_CHANNEL, value).apply();
        }
    }

    public static boolean showForwardNoQuoteInMenu() {
        SharedPreferences p = getPrefs();
        return p == null || p.getBoolean(KEY_SHOW_FWD_NO_QUOTE, true);
    }

    public static void setShowForwardNoQuoteInMenu(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_SHOW_FWD_NO_QUOTE, value).apply();
        }
    }

    public static boolean isForwardNoQuoteDefault() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_FWD_NO_QUOTE_DEFAULT, false);
    }

    public static void setForwardNoQuoteDefault(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_FWD_NO_QUOTE_DEFAULT, value).apply();
        }
    }

    public static boolean isForwardHideCaptionDefault() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_FWD_HIDE_CAPTION_DEFAULT, false);
    }

    public static void setForwardHideCaptionDefault(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_FWD_HIDE_CAPTION_DEFAULT, value).apply();
        }
    }

    public static int getVoiceSkipSeconds() {
        SharedPreferences p = getPrefs();
        int seconds = p != null ? p.getInt(KEY_VOICE_SKIP_SECONDS, 5) : 5;
        if (seconds != 5 && seconds != 10 && seconds != 15) {
            return 5;
        }
        return seconds;
    }

    public static void setVoiceSkipSeconds(int seconds) {
        if (seconds != 5 && seconds != 10 && seconds != 15) {
            seconds = 5;
        }
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putInt(KEY_VOICE_SKIP_SECONDS, seconds).apply();
        }
    }

    public static boolean isExtendedVoiceSpeedsEnabled() {
        SharedPreferences p = getPrefs();
        return p == null || p.getBoolean(KEY_EXTENDED_VOICE_SPEEDS, true);
    }

    public static void setExtendedVoiceSpeedsEnabled(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_EXTENDED_VOICE_SPEEDS, value).apply();
        }
    }

    // --- Accessibility Settings ---

    public static boolean isFixWrongTodayEnabled() {
        SharedPreferences p = getPrefs();
        return p == null || p.getBoolean(KEY_FIX_WRONG_TODAY, true);
    }

    public static void setFixWrongTodayEnabled(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_FIX_WRONG_TODAY, value).apply();
        }
        bumpAccessibilityVersion();
    }

    public static boolean isQuickMessageActionsEnabled() {
        SharedPreferences p = getPrefs();
        return p == null || p.getBoolean(KEY_QUICK_MSG_ACTIONS, true);
    }

    public static void setQuickMessageActionsEnabled(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_QUICK_MSG_ACTIONS, value).apply();
        }
        bumpAccessibilityVersion();
    }

    public static boolean isAnnouncePinnedChatsEnabled() {
        SharedPreferences p = getPrefs();
        return p == null || p.getBoolean(KEY_ANNOUNCE_PINNED, true);
    }

    public static void setAnnouncePinnedChatsEnabled(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_ANNOUNCE_PINNED, value).apply();
        }
        bumpAccessibilityVersion();
    }

    public static boolean isAnnouncePlaybackChangesEnabled() {
        SharedPreferences p = getPrefs();
        return p == null || p.getBoolean(KEY_ANNOUNCE_PLAYBACK, true);
    }

    public static void setAnnouncePlaybackChangesEnabled(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_ANNOUNCE_PLAYBACK, value).apply();
        }
    }

    public static boolean isHideReadStatusInMessages() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_HIDE_READ_STATUS, false);
    }

    public static void setHideReadStatusInMessages(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_HIDE_READ_STATUS, value).apply();
        }
        bumpAccessibilityVersion();
    }

    public static boolean isHideViewsInMessages() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_HIDE_VIEWS, false);
    }

    public static void setHideViewsInMessages(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_HIDE_VIEWS, value).apply();
        }
        bumpAccessibilityVersion();
    }

    public static boolean isHideReactionsInMessages() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_HIDE_REACTIONS, false);
    }

    public static void setHideReactionsInMessages(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_HIDE_REACTIONS, value).apply();
        }
        bumpAccessibilityVersion();
    }

    public static boolean isCompactChatListReading() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_COMPACT_CHAT_LIST, false);
    }

    public static void setCompactChatListReading(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_COMPACT_CHAT_LIST, value).apply();
        }
        bumpAccessibilityVersion();
    }

    // --- Auto-Updater ---

    public static boolean isAutoCheckUpdatesEnabled() {
        SharedPreferences p = getPrefs();
        return p == null || p.getBoolean(KEY_AUTO_CHECK_UPDATES, true);
    }

    public static void setAutoCheckUpdatesEnabled(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_AUTO_CHECK_UPDATES, value).apply();
        }
    }

    public static long getLastUpdateCheckTime() {
        SharedPreferences p = getPrefs();
        return p != null ? p.getLong(KEY_LAST_UPDATE_CHECK, 0L) : 0L;
    }

    public static void setLastUpdateCheckTime(long millis) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putLong(KEY_LAST_UPDATE_CHECK, millis).apply();
        }
    }

    public static String getSkippedUpdateTag() {
        SharedPreferences p = getPrefs();
        return p != null ? p.getString(KEY_SKIPPED_UPDATE_TAG, "") : "";
    }

    public static void setSkippedUpdateTag(String tag) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putString(KEY_SKIPPED_UPDATE_TAG, tag == null ? "" : tag).apply();
        }
    }

    // --- Phase 4 Power Features (all default OFF) ---

    public static boolean isShowMenuSaveCloud() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_MENU_SAVE_CLOUD, false);
    }

    public static void setShowMenuSaveCloud(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_MENU_SAVE_CLOUD, value).apply();
        }
    }

    public static boolean isShowMenuRepeatMsg() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_MENU_REPEAT_MSG, false);
    }

    public static void setShowMenuRepeatMsg(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_MENU_REPEAT_MSG, value).apply();
        }
    }

    public static boolean isShowMenuMsgDetails() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_MENU_MSG_DETAILS, false);
    }

    public static void setShowMenuMsgDetails(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_MENU_MSG_DETAILS, value).apply();
        }
    }

    public static boolean isShowDcInProfile() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_SHOW_DC_PROFILE, false);
    }

    public static void setShowDcInProfile(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_SHOW_DC_PROFILE, value).apply();
        }
    }

    public static boolean isConfirmExitApp() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_CONFIRM_EXIT_APP, false);
    }

    public static void setConfirmExitApp(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_CONFIRM_EXIT_APP, value).apply();
        }
    }

    public static boolean isDisableFolderSwipe() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_DISABLE_FOLDER_SWIPE, false);
    }

    public static void setDisableFolderSwipe(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_DISABLE_FOLDER_SWIPE, value).apply();
        }
    }

    public static boolean isHideChannelBottomBar() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_HIDE_CHANNEL_BOTTOM_BAR, false);
    }

    public static void setHideChannelBottomBar(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_HIDE_CHANNEL_BOTTOM_BAR, value).apply();
        }
    }

    public static boolean isOpenLinksExternal() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_OPEN_LINKS_EXTERNAL, false);
    }

    public static void setOpenLinksExternal(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_OPEN_LINKS_EXTERNAL, value).apply();
        }
    }

    public static boolean isCleanTrackingLinks() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_CLEAN_TRACKING_LINKS, false);
    }

    public static void setCleanTrackingLinks(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_CLEAN_TRACKING_LINKS, value).apply();
        }
    }

    public static boolean isRearCameraRoundVideo() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_REAR_CAMERA_ROUND_VIDEO, false);
    }

    public static void setRearCameraRoundVideo(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_REAR_CAMERA_ROUND_VIDEO, value).apply();
        }
    }

    public static boolean isDontPauseMusicOnVideo() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_DONT_PAUSE_MUSIC_VIDEO, false);
    }

    public static void setDontPauseMusicOnVideo(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_DONT_PAUSE_MUSIC_VIDEO, value).apply();
        }
    }

    public static boolean isHideChatGiftButton() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_HIDE_CHAT_GIFT_BUTTON, false);
    }

    public static void setHideChatGiftButton(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_HIDE_CHAT_GIFT_BUTTON, value).apply();
        }
    }

    // --- Phase 5 Pro Features ---

    public static boolean isShowGoogleTranslate() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_SHOW_GOOGLE_TRANSLATE, false);
    }

    public static void setShowGoogleTranslate(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_SHOW_GOOGLE_TRANSLATE, value).apply();
        }
    }

    public static boolean isUploadSpeedBoostEnabled() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_UPLOAD_SPEED_BOOST, false);
    }

    public static void setUploadSpeedBoostEnabled(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_UPLOAD_SPEED_BOOST, value).apply();
        }
    }

    public static boolean isShowDirectChatByPhone() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_SHOW_DIRECT_PHONE_CHAT, false);
    }

    public static void setShowDirectChatByPhone(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_SHOW_DIRECT_PHONE_CHAT, value).apply();
        }
    }

    public static boolean isShowDeleteMyMessages() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_SHOW_DELETE_MY_MSGS, false);
    }

    public static void setShowDeleteMyMessages(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_SHOW_DELETE_MY_MSGS, value).apply();
        }
    }

    public static boolean isShowUserMessagesFilter() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_SHOW_USER_MSGS_FILTER, false);
    }

    public static void setShowUserMessagesFilter(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_SHOW_USER_MSGS_FILTER, value).apply();
        }
    }

    public static boolean isShowAccountAgeInProfile() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_SHOW_ACCOUNT_AGE, false);
    }

    public static void setShowAccountAgeInProfile(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_SHOW_ACCOUNT_AGE, value).apply();
        }
    }

    public static boolean isShowMarkAllRead() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_SHOW_MARK_ALL_READ, false);
    }

    public static void setShowMarkAllRead(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_SHOW_MARK_ALL_READ, value).apply();
        }
    }

    public static boolean isHideChannelShareButton() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_HIDE_CHANNEL_SHARE_BTN, false);
    }

    public static void setHideChannelShareButton(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_HIDE_CHANNEL_SHARE_BTN, value).apply();
        }
    }

    public static boolean isDisableHeavyBlur() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_DISABLE_HEAVY_BLUR, false);
    }

    public static void setDisableHeavyBlur(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_DISABLE_HEAVY_BLUR, value).apply();
        }
    }

    public static int getVoiceChangerMode() {
        SharedPreferences p = getPrefs();
        return p != null ? p.getInt(KEY_VOICE_CHANGER_MODE, SaragramVoiceChanger.MODE_NORMAL) : SaragramVoiceChanger.MODE_NORMAL;
    }

    public static void setVoiceChangerMode(int mode) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putInt(KEY_VOICE_CHANGER_MODE, mode).apply();
        }
    }

    public static boolean isShowVoiceChangerInMenu() {
        SharedPreferences p = getPrefs();
        return p == null || p.getBoolean(KEY_SHOW_VOICE_CHANGER_MENU, true);
    }

    public static void setShowVoiceChangerInMenu(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_SHOW_VOICE_CHANGER_MENU, value).apply();
        }
    }

    // --- Phase 6 Studio Voice Quality (Studio 96kbps + Clean Mic default ON; RNNoise default OFF) ---

    public static int getVoiceQualityMode() {
        SharedPreferences p = getPrefs();
        return p != null ? p.getInt(KEY_VOICE_QUALITY_MODE, SaragramVoiceQuality.QUALITY_STUDIO) : SaragramVoiceQuality.QUALITY_STUDIO;
    }

    public static void setVoiceQualityMode(int mode) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putInt(KEY_VOICE_QUALITY_MODE, mode).apply();
        }
        SaragramVoiceQuality.syncNative();
    }

    public static boolean isCleanMicSource() {
        SharedPreferences p = getPrefs();
        return p == null || p.getBoolean(KEY_CLEAN_MIC_SOURCE, true);
    }

    public static void setCleanMicSource(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_CLEAN_MIC_SOURCE, value).apply();
        }
    }

    public static boolean isVoiceNoiseSuppression() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_VOICE_NOISE_SUPPRESSION, false);
    }

    public static void setVoiceNoiseSuppression(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_VOICE_NOISE_SUPPRESSION, value).apply();
        }
    }

    public static boolean isUseLegacyVoiceRecorder() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_USE_LEGACY_VOICE_RECORDER, false);
    }

    public static void setUseLegacyVoiceRecorder(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_USE_LEGACY_VOICE_RECORDER, value).apply();
        }
    }

    // --- Phase 6 Power Features (all strictly default OFF / Normal) ---

    public static boolean isShowMentionAll() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_SHOW_MENTION_ALL, false);
    }

    public static void setShowMentionAll(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_SHOW_MENTION_ALL, value).apply();
        }
    }

    public static boolean isEnableProfileNotes() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_ENABLE_PROFILE_NOTES, false);
    }

    public static void setEnableProfileNotes(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_ENABLE_PROFILE_NOTES, value).apply();
        }
    }

    public static boolean isRememberVideoSpeed() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_REMEMBER_VIDEO_SPEED, false);
    }

    public static void setRememberVideoSpeed(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_REMEMBER_VIDEO_SPEED, value).apply();
        }
    }

    public static float getSavedVideoSpeed() {
        SharedPreferences p = getPrefs();
        float s = p != null ? p.getFloat(KEY_SAVED_VIDEO_SPEED, 1.0f) : 1.0f;
        return (s >= 0.25f && s <= 2.5f) ? s : 1.0f;
    }

    public static void setSavedVideoSpeed(float speed) {
        SharedPreferences p = getPrefs();
        if (p != null && speed >= 0.25f && speed <= 2.5f) {
            p.edit().putFloat(KEY_SAVED_VIDEO_SPEED, speed).apply();
        }
    }

    public static boolean isVideoSwipeGestures() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_VIDEO_SWIPE_GESTURES, false);
    }

    public static void setVideoSwipeGestures(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_VIDEO_SWIPE_GESTURES, value).apply();
        }
    }

    public static boolean isDisableSwipeToReply() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_DISABLE_SWIPE_REPLY, false);
    }

    public static void setDisableSwipeToReply(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_DISABLE_SWIPE_REPLY, value).apply();
        }
    }

    public static boolean isDisableHapticFeedback() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_DISABLE_HAPTIC, false);
    }

    public static void setDisableHapticFeedback(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_DISABLE_HAPTIC, value).apply();
        }
    }

    public static boolean isShowJumpToMessageId() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_SHOW_JUMP_MSG_ID, false);
    }

    public static void setShowJumpToMessageId(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_SHOW_JUMP_MSG_ID, value).apply();
        }
    }

    public static boolean isHideJoinLeaveMessages() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_HIDE_JOIN_LEAVE_MSGS, false);
    }

    public static void setHideJoinLeaveMessages(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_HIDE_JOIN_LEAVE_MSGS, value).apply();
        }
    }

    public static boolean isShowSaveVoiceDownloads() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_SHOW_SAVE_VOICE_DOWNLOADS, false);
    }

    public static void setShowSaveVoiceDownloads(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_SHOW_SAVE_VOICE_DOWNLOADS, value).apply();
        }
    }

    public static boolean isHideKeyboardOnScroll() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_HIDE_KEYBOARD_ON_SCROLL, false);
    }

    public static void setHideKeyboardOnScroll(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_HIDE_KEYBOARD_ON_SCROLL, value).apply();
        }
    }

    public static boolean isConfirmExternalLinks() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_CONFIRM_EXTERNAL_LINKS, false);
    }

    public static void setConfirmExternalLinks(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_CONFIRM_EXTERNAL_LINKS, value).apply();
        }
    }

    public static boolean isUnlimitedPhotoZoom() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_UNLIMITED_PHOTO_ZOOM, false);
    }

    public static void setUnlimitedPhotoZoom(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_UNLIMITED_PHOTO_ZOOM, value).apply();
        }
    }

    public static boolean isShowWeekdayInDates() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_SHOW_WEEKDAY_DATES, false);
    }

    public static void setShowWeekdayInDates(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_SHOW_WEEKDAY_DATES, value).apply();
        }
    }

    public static boolean isAlwaysShowProxyIcon() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_ALWAYS_SHOW_PROXY_ICON, false);
    }

    public static void setAlwaysShowProxyIcon(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_ALWAYS_SHOW_PROXY_ICON, value).apply();
        }
    }

    public static int getStickerSizeMode() {
        SharedPreferences p = getPrefs();
        return p != null ? p.getInt(KEY_STICKER_SIZE_MODE, 0) : 0;
    }

    public static void setStickerSizeMode(int mode) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putInt(KEY_STICKER_SIZE_MODE, mode).apply();
        }
    }

    public static float getStickerScaleFactor() {
        switch (getStickerSizeMode()) {
            case 1:
                return 0.78f;
            case 2:
                return 0.60f;
            default:
                return 1.0f;
        }
    }

    public static boolean isDisableBigEmojis() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_DISABLE_BIG_EMOJIS, false);
    }

    public static void setDisableBigEmojis(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_DISABLE_BIG_EMOJIS, value).apply();
        }
    }

    public static boolean isHideSimilarChannels() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_HIDE_SIMILAR_CHANNELS, false);
    }

    public static void setHideSimilarChannels(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_HIDE_SIMILAR_CHANNELS, value).apply();
        }
    }

    public static boolean isDisableVideoGifAutoplay() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_DISABLE_VIDEO_GIF_AUTOPLAY, false);
    }

    public static void setDisableVideoGifAutoplay(boolean value) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_DISABLE_VIDEO_GIF_AUTOPLAY, value).apply();
        }
    }
}

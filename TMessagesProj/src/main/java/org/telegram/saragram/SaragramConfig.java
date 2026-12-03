package org.telegram.saragram;

import android.content.Context;
import android.content.SharedPreferences;

import org.telegram.messenger.ApplicationLoader;

public final class SaragramConfig {

    private static final String PREFS_NAME = "saragram_config";

    public static final int JALALI_AUTO_PERSIAN = 0;
    public static final int JALALI_ALWAYS_ON = 1;
    public static final int JALALI_OFF = 2;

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
}

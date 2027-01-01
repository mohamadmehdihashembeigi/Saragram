package org.telegram.saragram;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import org.telegram.messenger.ApplicationLoader;

/**
 * Persistent preferences store for Saragram v3.0.0 (50 flagship features + custom upgrades).
 * Kept cleanly separate from SaragramConfig to keep configuration modular and fast.
 */
public final class SaragramV3Config {

    private static final String PREFS_NAME = "saragram_v3_config";
    private static volatile SharedPreferences prefs;

    private SaragramV3Config() {
    }

    private static SharedPreferences getPrefs() {
        if (prefs == null && ApplicationLoader.applicationContext != null) {
            synchronized (SaragramV3Config.class) {
                if (prefs == null) {
                    prefs = ApplicationLoader.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                }
            }
        }
        return prefs;
    }

    private static boolean getBool(String key, boolean def) {
        SharedPreferences p = getPrefs();
        return p != null ? p.getBoolean(key, def) : def;
    }

    private static void setBool(String key, boolean val) {
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putBoolean(key, val).apply();
    }

    private static int getInt(String key, int def) {
        SharedPreferences p = getPrefs();
        return p != null ? p.getInt(key, def) : def;
    }

    private static void setInt(String key, int val) {
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putInt(key, val).apply();
    }

    private static float getFloat(String key, float def) {
        SharedPreferences p = getPrefs();
        return p != null ? p.getFloat(key, def) : def;
    }

    private static void setFloat(String key, float val) {
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putFloat(key, val).apply();
    }

    private static String getStr(String key, String def) {
        SharedPreferences p = getPrefs();
        return p != null ? p.getString(key, def) : def;
    }

    private static void setStr(String key, String val) {
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putString(key, val == null ? "" : val).apply();
    }

    // --- User's Own AI API Key (NEVER uses developer server key) ---
    public static String getUserGeminiApiKey() { return getStr("user_gemini_key", "").trim(); }
    public static void setUserGeminiApiKey(String key) { setStr("user_gemini_key", key == null ? "" : key.trim()); }
    public static boolean hasUserGeminiApiKey() { return !TextUtils.isEmpty(getUserGeminiApiKey()); }

    // --- Custom Request: Free Channel & Chat Auto-Translate with Auto Language Detect ---
    public static boolean isFreeChannelAutoTranslateEnabled() { return getBool("free_channel_auto_translate", true); }
    public static void setFreeChannelAutoTranslateEnabled(boolean v) { setBool("free_channel_auto_translate", v); }
    public static String getAutoTranslateTargetLang() { return getStr("auto_translate_target", "fa"); }
    public static void setAutoTranslateTargetLang(String v) { setStr("auto_translate_target", TextUtils.isEmpty(v) ? "fa" : v); }

    // --- Custom Request: '/' Reaction Search in Groups ---
    public static boolean isSlashReactionSearchEnabled() { return getBool("slash_reaction_search", true); }
    public static void setSlashReactionSearchEnabled(boolean v) { setBool("slash_reaction_search", v); }

    // --- Category 1: Next-Gen Accessibility (#1 - #10) ---
    public static boolean isAiVisionEnabled() { return getBool("v3_ai_vision", true); }
    public static void setAiVisionEnabled(boolean v) { setBool("v3_ai_vision", v); }
    public static boolean isVoiceAiDigestEnabled() { return getBool("v3_voice_ai_digest", true); }
    public static void setVoiceAiDigestEnabled(boolean v) { setBool("v3_voice_ai_digest", v); }
    public static boolean isContinuousChannelReaderEnabled() { return getBool("v3_continuous_reader", true); }
    public static void setContinuousChannelReaderEnabled(boolean v) { setBool("v3_continuous_reader", v); }
    public static boolean isPerChatAudioProfileEnabled() { return getBool("v3_per_chat_audio", false); }
    public static void setPerChatAudioProfileEnabled(boolean v) { setBool("v3_per_chat_audio", v); }
    public static boolean isMarkdownCodeA11yEnabled() { return getBool("v3_md_code_a11y", true); }
    public static void setMarkdownCodeA11yEnabled(boolean v) { setBool("v3_md_code_a11y", v); }
    public static boolean isHardwareKeyboardShortcutsEnabled() { return getBool("v3_hw_kbd_shortcuts", true); }
    public static void setHardwareKeyboardShortcutsEnabled(boolean v) { setBool("v3_hw_kbd_shortcuts", v); }
    public static boolean isReceiptParserEnabled() { return getBool("v3_receipt_parser", true); }
    public static void setReceiptParserEnabled(boolean v) { setBool("v3_receipt_parser", v); }
    public static boolean isSpatialAudioCuesEnabled() { return getBool("v3_spatial_cues", false); }
    public static void setSpatialAudioCuesEnabled(boolean v) { setBool("v3_spatial_cues", v); }
    public static boolean isBotGridScannerEnabled() { return getBool("v3_bot_grid_scanner", true); }
    public static void setBotGridScannerEnabled(boolean v) { setBool("v3_bot_grid_scanner", v); }
    public static boolean isDailyAudioBriefingEnabled() { return getBool("v3_daily_briefing", true); }
    public static void setDailyAudioBriefingEnabled(boolean v) { setBool("v3_daily_briefing", v); }

    // --- Category 2: Studio Audio, StereoLab Mic & Media (#11 - #20) ---
    public static boolean isStereoLabEngineEnabled() { return getBool("v3_stereolab_mic", false); }
    public static void setStereoLabEngineEnabled(boolean v) { setBool("v3_stereolab_mic", v); }
    public static boolean isStudioVoiceMasteringEnabled() { return getBool("v3_studio_mastering", false); }
    public static void setStudioVoiceMasteringEnabled(boolean v) { setBool("v3_studio_mastering", v); }
    public static boolean isAudioToVoiceEnabled() { return getBool("v3_audio_to_voice", true); }
    public static void setAudioToVoiceEnabled(boolean v) { setBool("v3_audio_to_voice", v); }
    public static boolean isVideoToRoundNoteEnabled() { return getBool("v3_video_to_round", true); }
    public static void setVideoToRoundNoteEnabled(boolean v) { setBool("v3_video_to_round", v); }
    public static int getVideoNoteShapeMode() { return getInt("v3_videonote_shape", 0); } // 0=circle,1=roundedSquare,2=hexagon,3=heart
    public static void setVideoNoteShapeMode(int m) { setInt("v3_videonote_shape", m); }
    public static boolean isVoiceStitcherEnabled() { return getBool("v3_voice_stitcher", true); }
    public static void setVoiceStitcherEnabled(boolean v) { setBool("v3_voice_stitcher", v); }
    public static boolean isVideoSrtSubtitlesEnabled() { return getBool("v3_video_srt", true); }
    public static void setVideoSrtSubtitlesEnabled(boolean v) { setBool("v3_video_srt", v); }
    public static boolean isPhotoCensorEditorEnabled() { return getBool("v3_photo_censor", true); }
    public static void setPhotoCensorEditorEnabled(boolean v) { setBool("v3_photo_censor", v); }
    public static boolean isTargetSizeCompressorEnabled() { return getBool("v3_target_compressor", true); }
    public static void setTargetSizeCompressorEnabled(boolean v) { setBool("v3_target_compressor", v); }
    public static boolean isProDownloadManagerEnabled() { return getBool("v3_pro_dl_mgr", true); }
    public static void setProDownloadManagerEnabled(boolean v) { setBool("v3_pro_dl_mgr", v); }
    public static int getDownloadSpeedLimitKbps() { return getInt("v3_dl_speed_limit_kbps", 0); }
    public static void setDownloadSpeedLimitKbps(int kbps) { setInt("v3_dl_speed_limit_kbps", Math.max(0, kbps)); }
    public static boolean isRingtoneStudioEnabled() { return getBool("v3_ringtone_studio", true); }
    public static void setRingtoneStudioEnabled(boolean v) { setBool("v3_ringtone_studio", v); }

    // --- Category 3: AI, Chat & Productivity (#21 - #30) ---
    public static boolean isAiComposerEnabled() { return getBool("v3_ai_composer", true); }
    public static void setAiComposerEnabled(boolean v) { setBool("v3_ai_composer", v); }
    public static boolean isCatchMeUpEnabled() { return getBool("v3_catch_me_up", true); }
    public static void setCatchMeUpEnabled(boolean v) { setBool("v3_catch_me_up", v); }
    public static boolean isLiveBilingualEnabled() { return getBool("v3_live_bilingual", false); }
    public static void setLiveBilingualEnabled(boolean v) { setBool("v3_live_bilingual", v); }
    public static boolean isAutomationRulesEnabled() { return getBool("v3_automation_rules", false); }
    public static void setAutomationRulesEnabled(boolean v) { setBool("v3_automation_rules", v); }
    public static boolean isInChatTasksEnabled() { return getBool("v3_inchat_tasks", true); }
    public static void setInChatTasksEnabled(boolean v) { setBool("v3_inchat_tasks", v); }
    public static boolean isContactsAnalyzerEnabled() { return getBool("v3_contacts_analyzer", true); }
    public static void setContactsAnalyzerEnabled(boolean v) { setBool("v3_contacts_analyzer", v); }
    public static boolean isSmartDynamicFoldersEnabled() { return getBool("v3_smart_folders", true); }
    public static void setSmartDynamicFoldersEnabled(boolean v) { setBool("v3_smart_folders", v); }
    public static int getActiveWorkspaceMode() { return getInt("v3_workspace_mode", 0); } // 0=All,1=Work,2=Personal,3=Study
    public static void setActiveWorkspaceMode(int m) { setInt("v3_workspace_mode", m); }
    public static boolean isProChatSearchEnabled() { return getBool("v3_pro_search", true); }
    public static void setProChatSearchEnabled(boolean v) { setBool("v3_pro_search", v); }
    public static boolean isKeywordAutoResponderEnabled() { return getBool("v3_kw_autoresponder", false); }
    public static void setKeywordAutoResponderEnabled(boolean v) { setBool("v3_kw_autoresponder", v); }

    // --- Category 4: Channel, Group & Admin (#31 - #40) ---
    public static boolean isRichPostBuilderEnabled() { return getBool("v3_rich_post", true); }
    public static void setRichPostBuilderEnabled(boolean v) { setBool("v3_rich_post", v); }
    public static boolean isSmartAutoForwarderEnabled() { return getBool("v3_smart_fwd", true); }
    public static void setSmartAutoForwarderEnabled(boolean v) { setBool("v3_smart_fwd", v); }
    public static boolean isChannelInsightsEnabled() { return getBool("v3_ch_insights", true); }
    public static void setChannelInsightsEnabled(boolean v) { setBool("v3_ch_insights", v); }
    public static boolean isGroupModHelperEnabled() { return getBool("v3_group_mod", true); }
    public static void setGroupModHelperEnabled(boolean v) { setBool("v3_group_mod", v); }
    public static boolean isAccountColorTagsEnabled() { return getBool("v3_acc_color_tags", true); }
    public static void setAccountColorTagsEnabled(boolean v) { setBool("v3_acc_color_tags", v); }
    public static boolean isPollTemplatesEnabled() { return getBool("v3_poll_templates", true); }
    public static void setPollTemplatesEnabled(boolean v) { setBool("v3_poll_templates", v); }
    public static boolean isOfflineHtmlArchiveEnabled() { return getBool("v3_html_archive", true); }
    public static void setOfflineHtmlArchiveEnabled(boolean v) { setBool("v3_html_archive", v); }
    public static boolean isGiftWatchlistEnabled() { return getBool("v3_gift_watchlist", true); }
    public static void setGiftWatchlistEnabled(boolean v) { setBool("v3_gift_watchlist", v); }
    public static boolean isSafeBroadcastEnabled() { return getBool("v3_safe_broadcast", true); }
    public static void setSafeBroadcastEnabled(boolean v) { setBool("v3_safe_broadcast", v); }
    public static boolean isAuditTimelineEnabled() { return getBool("v3_audit_timeline", false); }
    public static void setAuditTimelineEnabled(boolean v) { setBool("v3_audit_timeline", v); }

    // --- Category 5: Privacy, Resilient Network & Customization (#41 - #50) ---
    public static boolean isDohResolverEnabled() { return getBool("v3_doh_enabled", true); }
    public static void setDohResolverEnabled(boolean v) { setBool("v3_doh_enabled", v); }
    public static String getPreferredCarrier() { return getStr("v3_carrier_filter", "all"); } // all, mci, irancell, tci
    public static void setPreferredCarrier(String c) { setStr("v3_carrier_filter", TextUtils.isEmpty(c) ? "all" : c); }
    public static boolean isPanicWipeTriggerEnabled() { return getBool("v3_panic_wipe", false); }
    public static void setPanicWipeTriggerEnabled(boolean v) { setBool("v3_panic_wipe", v); }
    public static boolean isLayer2AesChatEnabled() { return getBool("v3_layer2_aes", false); }
    public static void setLayer2AesChatEnabled(boolean v) { setBool("v3_layer2_aes", v); }
    public static boolean isPrivacySandboxBrowserEnabled() { return getBool("v3_sandbox_browser", false); }
    public static void setPrivacySandboxBrowserEnabled(boolean v) { setBool("v3_sandbox_browser", v); }
    public static boolean isMediaFirewallEnabled() { return getBool("v3_media_firewall", false); }
    public static void setMediaFirewallEnabled(boolean v) { setBool("v3_media_firewall", v); }
    public static int getNoBlocksStyleMode() { return getInt("v3_noblocks_style", 0); } // 0=default,1=divider,2=highContrast,3=compact
    public static void setNoBlocksStyleMode(int m) { setInt("v3_noblocks_style", m); }

    // --- Per-Chat Helper Getters / Setters ---
    public static float getPerChatSpeed(long dialogId) { return getFloat("chat_speed_" + dialogId, 0f); }
    public static void setPerChatSpeed(long dialogId, float speed) { setFloat("chat_speed_" + dialogId, speed); }
    public static int getPerChatEqPreset(long dialogId) { return getInt("chat_eq_" + dialogId, -1); }
    public static void setPerChatEqPreset(long dialogId, int preset) { setInt("chat_eq_" + dialogId, preset); }
    public static int getReaderLastMsgId(long dialogId) { return getInt("reader_last_" + dialogId, 0); }
    public static void setReaderLastMsgId(long dialogId, int msgId) { setInt("reader_last_" + dialogId, msgId); }
    public static String getAccountTagLabel(int account) { return getStr("acc_tag_lbl_" + account, ""); }
    public static void setAccountTagLabel(int account, String label) { setStr("acc_tag_lbl_" + account, label); }
    public static int getAccountTagColor(int account) { return getInt("acc_tag_col_" + account, 0); }
    public static void setAccountTagColor(int account, int color) { setInt("acc_tag_col_" + account, color); }

    public static String getRawJson(String key, String def) { return getStr("json_" + key, def); }
    public static void setRawJson(String key, String json) { setStr("json_" + key, json); }
}

package org.telegram.saragram;

import android.app.Activity;
import android.content.Context;
import android.view.View;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.SharedConfig;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;

public class SaragramChatSettingsActivity extends UniversalFragment {

    private static final int ID_DOWNLOAD_SPEED_BOOST = 1;
    private static final int ID_UPLOAD_SPEED_BOOST = 2;
    private static final int ID_SEND_HQ_PHOTOS = 3;
    private static final int ID_KEEP_ORIGINAL_FILENAME = 4;
    private static final int ID_SHOW_PROGRESS_PERCENT = 5;

    private static final int ID_DOUBLE_TAP_ACTION = 10;
    private static final int ID_SHOW_JUMP_FIRST_MSG = 11;
    private static final int ID_SHOW_JUMP_MSG_ID = 12;
    private static final int ID_SHOW_FWD_NO_QUOTE = 13;
    private static final int ID_MENU_SAVE_CLOUD = 14;
    private static final int ID_MENU_REPEAT_MSG = 15;
    private static final int ID_MENU_MSG_DETAILS = 16;
    private static final int ID_SHOW_GOOGLE_TRANSLATE = 17;
    private static final int ID_SHOW_SAVE_VOICE_DOWNLOADS = 18;
    private static final int ID_SHOW_USER_MSGS_FILTER = 19;
    private static final int ID_SHOW_MENTION_ALL = 20;
    private static final int ID_SHOW_DELETE_MY_MSGS = 21;
    private static final int ID_FWD_NO_QUOTE_DEFAULT = 22;
    private static final int ID_FWD_HIDE_CAPTION_DEFAULT = 23;
    private static final int ID_AUTO_SPLIT_LONG = 24;
    private static final int ID_SHOW_OUTGOING_TRANSLATE = 25;
    private static final int ID_OUTGOING_TRANSLATE_TARGET = 26;
    private static final int ID_ENABLE_INLINE_CALC = 27;
    private static final int ID_SHOW_TEXT_TOOLS = 28;
    private static final int ID_SHOW_BOOKMARKS = 29;
    private static final int ID_READING_POS_MEMORY = 291;

    private static final int ID_VOICE_QUALITY = 30;
    private static final int ID_VOICE_CHANNEL_MODE = 301;
    private static final int ID_VOICE_SAMPLE_RATE = 302;
    private static final int ID_CLEAN_MIC_SOURCE = 31;
    private static final int ID_VOICE_NOISE_SUPPRESSION = 32;
    private static final int ID_USE_LEGACY_VOICE_RECORDER = 33;
    private static final int ID_VOICE_CHANGER = 34;
    private static final int ID_SHOW_VOICE_CHANGER_MENU = 35;
    private static final int ID_VOICE_SKIP_STEP = 36;
    private static final int ID_EXTENDED_VOICE_SPEEDS = 37;
    private static final int ID_VOICE_VOLUME_BOOST = 371;
    private static final int ID_VOICE_OUTPUT_MODE = 372;
    private static final int ID_SLEEP_TIMER = 373;
    private static final int ID_DISABLE_PROXIMITY = 38;
    private static final int ID_DISABLE_NEXT_VOICE_AUTOPLAY = 39;
    private static final int ID_REAR_CAMERA_ROUND_VIDEO = 40;
    private static final int ID_DONT_PAUSE_MUSIC_VIDEO = 41;
    private static final int ID_REMEMBER_VIDEO_SPEED = 42;
    private static final int ID_VIDEO_SWIPE_GESTURES = 43;
    private static final int ID_DISABLE_VIDEO_GIF_AUTOPLAY = 44;

    private static final int ID_HIDE_CHANNEL_BOTTOM_BAR = 50;
    private static final int ID_HIDE_CHANNEL_SHARE_BTN = 51;
    private static final int ID_HIDE_SIMILAR_CHANNELS = 52;
    private static final int ID_HIDE_JOIN_LEAVE_MSGS = 53;
    private static final int ID_HIDE_CHAT_GIFT_BUTTON = 54;
    private static final int ID_HIDE_SEND_AS_BTN = 541;
    private static final int ID_HIDE_AI_EDITOR_BTN = 542;
    private static final int ID_HIDE_RICH_EDITOR_BTN = 543;
    private static final int ID_HIDE_PINNED_MSG = 544;
    private static final int ID_HIDE_VISUAL_REACTIONS = 545;
    private static final int ID_DISABLE_SWIPE_REPLY = 55;
    private static final int ID_HIDE_KEYBOARD_ON_SCROLL = 56;
    private static final int ID_CONFIRM_CALL = 57;
    private static final int ID_CONFIRM_STICKER_GIF = 58;
    private static final int ID_CONFIRM_VOICE_VIDEO_MSG = 59;
    private static final int ID_DISABLE_NEXT_CHANNEL = 60;

    @Override
    protected boolean useSimpleActionBar() {
        return true;
    }

    @Override
    public View createView(Context context) {
        setHasOwnBackground(true);
        fragmentView = super.createView(context);
        listView.setSections();
        listView.setSectionsDrawBackground(true);
        return fragmentView;
    }

    @Override
    protected RecyclerListView getListViewForSimpleGlass() {
        return listView;
    }

    @Override
    public boolean isSupportEdgeToEdge() {
        return true;
    }

    @Override
    protected CharSequence getTitle() {
        return SaragramStrings.get("cat_chat");
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asHeader(SaragramStrings.get("sec_speed_media")));
        items.add(UItem.asCheck(ID_DOWNLOAD_SPEED_BOOST, SaragramStrings.get("download_speed_boost"))
                .setChecked(SaragramConfig.isDownloadSpeedBoostEnabled()));
        items.add(UItem.asCheck(ID_UPLOAD_SPEED_BOOST, SaragramStrings.get("upload_speed_boost"))
                .setChecked(SaragramConfig.isUploadSpeedBoostEnabled()));
        items.add(UItem.asCheck(ID_SEND_HQ_PHOTOS, SaragramStrings.get("send_hq_photos"))
                .setChecked(SharedConfig.photoHighQualityDefault));
        items.add(UItem.asCheck(ID_KEEP_ORIGINAL_FILENAME, SaragramStrings.get("keep_original_filename"))
                .setChecked(SaragramConfig.isKeepOriginalFilename()));
        items.add(UItem.asCheck(ID_SHOW_PROGRESS_PERCENT, SaragramStrings.get("show_progress_percent"))
                .setChecked(SaragramConfig.isShowProgressPercent()));

        items.add(UItem.asHeader(SaragramStrings.get("sec_forward")));
        items.add(UItem.asButton(ID_DOUBLE_TAP_ACTION, SaragramStrings.get("double_tap_action"), getDoubleTapLabel()));
        items.add(UItem.asCheck(ID_SHOW_JUMP_FIRST_MSG, SaragramStrings.get("show_jump_first_msg"))
                .setChecked(SaragramConfig.isShowJumpToFirstMessage()));
        items.add(UItem.asCheck(ID_SHOW_JUMP_MSG_ID, SaragramStrings.get("show_jump_msg_id"))
                .setChecked(SaragramConfig.isShowJumpToMessageId()));
        items.add(UItem.asCheck(ID_SHOW_FWD_NO_QUOTE, SaragramStrings.get("show_fwd_no_quote"))
                .setChecked(SaragramConfig.showForwardNoQuoteInMenu()));
        items.add(UItem.asCheck(ID_MENU_SAVE_CLOUD, SaragramStrings.get("menu_save_cloud"))
                .setChecked(SaragramConfig.isShowMenuSaveCloud()));
        items.add(UItem.asCheck(ID_MENU_REPEAT_MSG, SaragramStrings.get("menu_repeat_msg"))
                .setChecked(SaragramConfig.isShowMenuRepeatMsg()));
        items.add(UItem.asCheck(ID_MENU_MSG_DETAILS, SaragramStrings.get("menu_msg_details"))
                .setChecked(SaragramConfig.isShowMenuMsgDetails()));
        items.add(UItem.asCheck(ID_SHOW_GOOGLE_TRANSLATE, SaragramStrings.get("show_google_translate"))
                .setChecked(SaragramConfig.isShowGoogleTranslate()));
        items.add(UItem.asCheck(ID_SHOW_SAVE_VOICE_DOWNLOADS, SaragramStrings.get("show_save_voice_downloads"))
                .setChecked(SaragramConfig.isShowSaveVoiceDownloads()));
        items.add(UItem.asCheck(ID_SHOW_USER_MSGS_FILTER, SaragramStrings.get("show_user_msgs_filter"))
                .setChecked(SaragramConfig.isShowUserMessagesFilter()));
        items.add(UItem.asCheck(ID_SHOW_MENTION_ALL, SaragramStrings.get("show_mention_all"))
                .setChecked(SaragramConfig.isShowMentionAll()));
        items.add(UItem.asCheck(ID_SHOW_DELETE_MY_MSGS, SaragramStrings.get("show_delete_my_msgs"))
                .setChecked(SaragramConfig.isShowDeleteMyMessages()));
        items.add(UItem.asCheck(ID_FWD_NO_QUOTE_DEFAULT, SaragramStrings.get("fwd_no_quote_default"))
                .setChecked(SaragramConfig.isForwardNoQuoteDefault()));
        items.add(UItem.asCheck(ID_FWD_HIDE_CAPTION_DEFAULT, SaragramStrings.get("fwd_hide_caption_default"))
                .setChecked(SaragramConfig.isForwardHideCaptionDefault()));
        items.add(UItem.asCheck(ID_AUTO_SPLIT_LONG, SaragramStrings.get("auto_split_long_msgs"))
                .setChecked(SaragramConfig.isAutoSplitLongMessages()));
        items.add(UItem.asCheck(ID_SHOW_OUTGOING_TRANSLATE, SaragramStrings.get("show_outgoing_translate"))
                .setChecked(SaragramConfig.isShowOutgoingTranslate()));
        items.add(UItem.asButton(ID_OUTGOING_TRANSLATE_TARGET, SaragramStrings.get("outgoing_translate_target"), SaragramConfig.getOutgoingTranslateTarget().toUpperCase()));
        items.add(UItem.asCheck(ID_ENABLE_INLINE_CALC, SaragramStrings.get("enable_inline_calc"))
                .setChecked(SaragramConfig.isEnableInlineCalculator()));
        items.add(UItem.asCheck(ID_SHOW_TEXT_TOOLS, SaragramStrings.get("show_text_tools"))
                .setChecked(SaragramConfig.isShowTextTools()));
        items.add(UItem.asCheck(ID_SHOW_BOOKMARKS, SaragramStrings.get("show_bookmarks_feature"))
                .setChecked(SaragramConfig.isShowBookmarksFeature()));
        items.add(UItem.asCheck(ID_READING_POS_MEMORY, SaragramStrings.get("enable_reading_pos_memory"))
                .setChecked(SaragramConfig.isEnableReadingPositionMemory()));

        items.add(UItem.asHeader(SaragramStrings.get("sec_voice_media")));
        items.add(UItem.asButton(ID_VOICE_QUALITY, SaragramStrings.get("voice_quality"), SaragramVoiceQuality.getCurrentLabel()));
        items.add(UItem.asButton(ID_VOICE_CHANNEL_MODE, SaragramStrings.get("voice_channel_mode"), SaragramVoiceQuality.getChannelModeLabel()));
        items.add(UItem.asButton(ID_VOICE_SAMPLE_RATE, SaragramStrings.get("voice_sample_rate"), SaragramVoiceQuality.getSampleRateLabel()));
        items.add(UItem.asCheck(ID_CLEAN_MIC_SOURCE, SaragramStrings.get("clean_mic_source"))
                .setChecked(SaragramConfig.isCleanMicSource()));
        items.add(UItem.asCheck(ID_VOICE_NOISE_SUPPRESSION, SaragramStrings.get("voice_noise_suppression"))
                .setChecked(SaragramConfig.isVoiceNoiseSuppression()));
        items.add(UItem.asCheck(ID_USE_LEGACY_VOICE_RECORDER, SaragramStrings.get("use_legacy_voice_recorder"))
                .setChecked(SaragramConfig.isUseLegacyVoiceRecorder()));
        items.add(UItem.asButton(
                ID_VOICE_CHANGER,
                SaragramStrings.get("voice_changer"),
                SaragramVoiceChanger.getModeLabel(SaragramConfig.getVoiceChangerMode())
        ));
        items.add(UItem.asCheck(ID_SHOW_VOICE_CHANGER_MENU, SaragramStrings.get("show_voice_changer_menu"))
                .setChecked(SaragramConfig.isShowVoiceChangerInMenu()));
        items.add(UItem.asButton(
                ID_VOICE_SKIP_STEP,
                SaragramStrings.get("voice_skip_step"),
                SaragramStrings.format("voice_skip_seconds_fmt", SaragramConfig.getVoiceSkipSeconds())
        ));
        items.add(UItem.asCheck(ID_EXTENDED_VOICE_SPEEDS, SaragramStrings.get("extended_voice_speeds"))
                .setChecked(SaragramConfig.isExtendedVoiceSpeedsEnabled()));
        items.add(UItem.asCheck(ID_VOICE_VOLUME_BOOST, SaragramStrings.get("voice_volume_boost"))
                .setChecked(SaragramConfig.isVoiceVolumeBoost()));
        items.add(UItem.asButton(ID_VOICE_OUTPUT_MODE, SaragramStrings.get("voice_output_mode"), getVoiceOutputLabel()));
        items.add(UItem.asButton(ID_SLEEP_TIMER, SaragramStrings.get("sleep_timer_title"), SaragramSleepTimer.getStatusLabel()));
        items.add(UItem.asCheck(ID_DISABLE_PROXIMITY, SaragramStrings.get("disable_proximity"))
                .setChecked(SaragramConfig.isDisableProximitySensor()));
        items.add(UItem.asCheck(ID_DISABLE_NEXT_VOICE_AUTOPLAY, SaragramStrings.get("disable_next_voice_autoplay"))
                .setChecked(SaragramConfig.isDisableNextVoiceAutoplay()));
        items.add(UItem.asCheck(ID_REAR_CAMERA_ROUND_VIDEO, SaragramStrings.get("rear_camera_round_video"))
                .setChecked(SaragramConfig.isRearCameraRoundVideo()));
        items.add(UItem.asCheck(ID_DONT_PAUSE_MUSIC_VIDEO, SaragramStrings.get("dont_pause_music_video"))
                .setChecked(SaragramConfig.isDontPauseMusicOnVideo()));
        items.add(UItem.asCheck(ID_REMEMBER_VIDEO_SPEED, SaragramStrings.get("remember_video_speed"))
                .setChecked(SaragramConfig.isRememberVideoSpeed()));
        items.add(UItem.asCheck(ID_VIDEO_SWIPE_GESTURES, SaragramStrings.get("video_swipe_gestures"))
                .setChecked(SaragramConfig.isVideoSwipeGestures()));
        items.add(UItem.asCheck(ID_DISABLE_VIDEO_GIF_AUTOPLAY, SaragramStrings.get("disable_video_gif_autoplay"))
                .setChecked(SaragramConfig.isDisableVideoGifAutoplay()));

        items.add(UItem.asHeader(SaragramStrings.get("sec_chat_safety")));
        items.add(UItem.asCheck(ID_HIDE_CHANNEL_BOTTOM_BAR, SaragramStrings.get("hide_channel_bottom_bar"))
                .setChecked(SaragramConfig.isHideChannelBottomBar()));
        items.add(UItem.asCheck(ID_HIDE_CHANNEL_SHARE_BTN, SaragramStrings.get("hide_channel_share_btn"))
                .setChecked(SaragramConfig.isHideChannelShareButton()));
        items.add(UItem.asCheck(ID_HIDE_SIMILAR_CHANNELS, SaragramStrings.get("hide_similar_channels"))
                .setChecked(SaragramConfig.isHideSimilarChannels()));
        items.add(UItem.asCheck(ID_HIDE_JOIN_LEAVE_MSGS, SaragramStrings.get("hide_join_leave_msgs"))
                .setChecked(SaragramConfig.isHideJoinLeaveMessages()));
        items.add(UItem.asCheck(ID_HIDE_CHAT_GIFT_BUTTON, SaragramStrings.get("hide_chat_gift_button"))
                .setChecked(SaragramConfig.isHideChatGiftButton()));
        items.add(UItem.asCheck(ID_HIDE_SEND_AS_BTN, SaragramStrings.get("hide_send_as_btn"))
                .setChecked(SaragramConfig.isHideSendAsButton()));
        items.add(UItem.asCheck(ID_HIDE_AI_EDITOR_BTN, SaragramStrings.get("hide_ai_editor_btn"))
                .setChecked(SaragramConfig.isHideAiEditorButton()));
        items.add(UItem.asCheck(ID_HIDE_RICH_EDITOR_BTN, SaragramStrings.get("hide_rich_editor_btn"))
                .setChecked(SaragramConfig.isHideRichEditorButton()));
        items.add(UItem.asCheck(ID_HIDE_PINNED_MSG, SaragramStrings.get("hide_pinned_msg"))
                .setChecked(SaragramConfig.isHidePinnedMessage()));
        items.add(UItem.asCheck(ID_HIDE_VISUAL_REACTIONS, SaragramStrings.get("hide_visual_reactions"))
                .setChecked(SaragramConfig.isHideVisualReactions()));
        items.add(UItem.asCheck(ID_DISABLE_SWIPE_REPLY, SaragramStrings.get("disable_swipe_reply"))
                .setChecked(SaragramConfig.isDisableSwipeToReply()));
        items.add(UItem.asCheck(ID_HIDE_KEYBOARD_ON_SCROLL, SaragramStrings.get("hide_keyboard_on_scroll"))
                .setChecked(SaragramConfig.isHideKeyboardOnScroll()));
        items.add(UItem.asCheck(ID_CONFIRM_CALL, SaragramStrings.get("confirm_call"))
                .setChecked(SaragramConfig.isConfirmBeforeCall()));
        items.add(UItem.asCheck(ID_CONFIRM_STICKER_GIF, SaragramStrings.get("confirm_sticker_gif"))
                .setChecked(SaragramConfig.isConfirmBeforeStickerGif()));
        items.add(UItem.asCheck(ID_CONFIRM_VOICE_VIDEO_MSG, SaragramStrings.get("confirm_voice_video_msg"))
                .setChecked(SaragramConfig.isConfirmBeforeVoiceVideoMsg()));
        items.add(UItem.asCheck(ID_DISABLE_NEXT_CHANNEL, SaragramStrings.get("disable_next_channel"))
                .setChecked(SaragramConfig.isDisableNextChannelSwipe()));
        items.add(UItem.asShadow(SaragramStrings.get("sec_forward_voice_info")));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        switch (item.id) {
            case ID_DOWNLOAD_SPEED_BOOST:
                SaragramConfig.setDownloadSpeedBoostEnabled(!SaragramConfig.isDownloadSpeedBoostEnabled());
                break;
            case ID_UPLOAD_SPEED_BOOST:
                SaragramConfig.setUploadSpeedBoostEnabled(!SaragramConfig.isUploadSpeedBoostEnabled());
                break;
            case ID_SEND_HQ_PHOTOS:
                SharedConfig.photoHighQualityDefault = !SharedConfig.photoHighQualityDefault;
                ApplicationLoader.applicationContext
                        .getSharedPreferences("mainconfig", Activity.MODE_PRIVATE)
                        .edit()
                        .putBoolean("photoHighQualityDefault", SharedConfig.photoHighQualityDefault)
                        .apply();
                break;
            case ID_KEEP_ORIGINAL_FILENAME:
                SaragramConfig.setKeepOriginalFilename(!SaragramConfig.isKeepOriginalFilename());
                break;
            case ID_SHOW_PROGRESS_PERCENT:
                SaragramConfig.setShowProgressPercent(!SaragramConfig.isShowProgressPercent());
                break;
            case ID_DOUBLE_TAP_ACTION:
                showDoubleTapDialog();
                return;
            case ID_SHOW_JUMP_FIRST_MSG:
                SaragramConfig.setShowJumpToFirstMessage(!SaragramConfig.isShowJumpToFirstMessage());
                break;
            case ID_SHOW_JUMP_MSG_ID:
                SaragramConfig.setShowJumpToMessageId(!SaragramConfig.isShowJumpToMessageId());
                break;
            case ID_SHOW_FWD_NO_QUOTE:
                SaragramConfig.setShowForwardNoQuoteInMenu(!SaragramConfig.showForwardNoQuoteInMenu());
                break;
            case ID_MENU_SAVE_CLOUD:
                SaragramConfig.setShowMenuSaveCloud(!SaragramConfig.isShowMenuSaveCloud());
                break;
            case ID_MENU_REPEAT_MSG:
                SaragramConfig.setShowMenuRepeatMsg(!SaragramConfig.isShowMenuRepeatMsg());
                break;
            case ID_MENU_MSG_DETAILS:
                SaragramConfig.setShowMenuMsgDetails(!SaragramConfig.isShowMenuMsgDetails());
                break;
            case ID_SHOW_GOOGLE_TRANSLATE:
                SaragramConfig.setShowGoogleTranslate(!SaragramConfig.isShowGoogleTranslate());
                break;
            case ID_SHOW_SAVE_VOICE_DOWNLOADS:
                SaragramConfig.setShowSaveVoiceDownloads(!SaragramConfig.isShowSaveVoiceDownloads());
                break;
            case ID_SHOW_USER_MSGS_FILTER:
                SaragramConfig.setShowUserMessagesFilter(!SaragramConfig.isShowUserMessagesFilter());
                break;
            case ID_SHOW_MENTION_ALL:
                SaragramConfig.setShowMentionAll(!SaragramConfig.isShowMentionAll());
                break;
            case ID_SHOW_DELETE_MY_MSGS:
                SaragramConfig.setShowDeleteMyMessages(!SaragramConfig.isShowDeleteMyMessages());
                break;
            case ID_FWD_NO_QUOTE_DEFAULT:
                SaragramConfig.setForwardNoQuoteDefault(!SaragramConfig.isForwardNoQuoteDefault());
                break;
            case ID_FWD_HIDE_CAPTION_DEFAULT:
                SaragramConfig.setForwardHideCaptionDefault(!SaragramConfig.isForwardHideCaptionDefault());
                break;
            case ID_AUTO_SPLIT_LONG:
                SaragramConfig.setAutoSplitLongMessages(!SaragramConfig.isAutoSplitLongMessages());
                break;
            case ID_SHOW_OUTGOING_TRANSLATE:
                SaragramConfig.setShowOutgoingTranslate(!SaragramConfig.isShowOutgoingTranslate());
                break;
            case ID_OUTGOING_TRANSLATE_TARGET:
                showOutgoingTranslateTargetDialog();
                return;
            case ID_ENABLE_INLINE_CALC:
                SaragramConfig.setEnableInlineCalculator(!SaragramConfig.isEnableInlineCalculator());
                break;
            case ID_SHOW_TEXT_TOOLS:
                SaragramConfig.setShowTextTools(!SaragramConfig.isShowTextTools());
                break;
            case ID_SHOW_BOOKMARKS:
                SaragramConfig.setShowBookmarksFeature(!SaragramConfig.isShowBookmarksFeature());
                break;
            case ID_READING_POS_MEMORY:
                SaragramConfig.setEnableReadingPositionMemory(!SaragramConfig.isEnableReadingPositionMemory());
                break;
            case ID_VOICE_QUALITY:
                showVoiceQualityDialog();
                return;
            case ID_VOICE_CHANNEL_MODE:
                showVoiceChannelDialog();
                return;
            case ID_VOICE_SAMPLE_RATE:
                showVoiceSampleRateDialog();
                return;
            case ID_CLEAN_MIC_SOURCE:
                SaragramConfig.setCleanMicSource(!SaragramConfig.isCleanMicSource());
                break;
            case ID_VOICE_NOISE_SUPPRESSION:
                SaragramConfig.setVoiceNoiseSuppression(!SaragramConfig.isVoiceNoiseSuppression());
                break;
            case ID_USE_LEGACY_VOICE_RECORDER:
                SaragramConfig.setUseLegacyVoiceRecorder(!SaragramConfig.isUseLegacyVoiceRecorder());
                break;
            case ID_VOICE_CHANGER:
                SaragramVoiceChanger.showPickerDialog(getParentActivity(), this, () -> {
                    if (listView != null && listView.adapter != null) {
                        listView.adapter.update(true);
                    }
                });
                return;
            case ID_SHOW_VOICE_CHANGER_MENU:
                SaragramConfig.setShowVoiceChangerInMenu(!SaragramConfig.isShowVoiceChangerInMenu());
                break;
            case ID_VOICE_SKIP_STEP:
                showVoiceSkipDialog();
                return;
            case ID_EXTENDED_VOICE_SPEEDS:
                SaragramConfig.setExtendedVoiceSpeedsEnabled(!SaragramConfig.isExtendedVoiceSpeedsEnabled());
                break;
            case ID_VOICE_VOLUME_BOOST:
                SaragramConfig.setVoiceVolumeBoost(!SaragramConfig.isVoiceVolumeBoost());
                break;
            case ID_VOICE_OUTPUT_MODE:
                showVoiceOutputDialog();
                return;
            case ID_SLEEP_TIMER:
                SaragramSleepTimer.showPickerDialog(getParentActivity(), this, () -> {
                    if (listView != null && listView.adapter != null) {
                        listView.adapter.update(true);
                    }
                });
                return;
            case ID_DISABLE_PROXIMITY:
                SaragramConfig.setDisableProximitySensor(!SaragramConfig.isDisableProximitySensor());
                break;
            case ID_DISABLE_NEXT_VOICE_AUTOPLAY:
                SaragramConfig.setDisableNextVoiceAutoplay(!SaragramConfig.isDisableNextVoiceAutoplay());
                break;
            case ID_REAR_CAMERA_ROUND_VIDEO:
                SaragramConfig.setRearCameraRoundVideo(!SaragramConfig.isRearCameraRoundVideo());
                break;
            case ID_DONT_PAUSE_MUSIC_VIDEO:
                SaragramConfig.setDontPauseMusicOnVideo(!SaragramConfig.isDontPauseMusicOnVideo());
                break;
            case ID_REMEMBER_VIDEO_SPEED:
                SaragramConfig.setRememberVideoSpeed(!SaragramConfig.isRememberVideoSpeed());
                break;
            case ID_VIDEO_SWIPE_GESTURES:
                SaragramConfig.setVideoSwipeGestures(!SaragramConfig.isVideoSwipeGestures());
                break;
            case ID_DISABLE_VIDEO_GIF_AUTOPLAY:
                SaragramConfig.setDisableVideoGifAutoplay(!SaragramConfig.isDisableVideoGifAutoplay());
                break;
            case ID_HIDE_CHANNEL_BOTTOM_BAR:
                SaragramConfig.setHideChannelBottomBar(!SaragramConfig.isHideChannelBottomBar());
                break;
            case ID_HIDE_CHANNEL_SHARE_BTN:
                SaragramConfig.setHideChannelShareButton(!SaragramConfig.isHideChannelShareButton());
                break;
            case ID_HIDE_SIMILAR_CHANNELS:
                SaragramConfig.setHideSimilarChannels(!SaragramConfig.isHideSimilarChannels());
                break;
            case ID_HIDE_JOIN_LEAVE_MSGS:
                SaragramConfig.setHideJoinLeaveMessages(!SaragramConfig.isHideJoinLeaveMessages());
                break;
            case ID_HIDE_CHAT_GIFT_BUTTON:
                SaragramConfig.setHideChatGiftButton(!SaragramConfig.isHideChatGiftButton());
                break;
            case ID_HIDE_SEND_AS_BTN:
                SaragramConfig.setHideSendAsButton(!SaragramConfig.isHideSendAsButton());
                break;
            case ID_HIDE_AI_EDITOR_BTN:
                SaragramConfig.setHideAiEditorButton(!SaragramConfig.isHideAiEditorButton());
                break;
            case ID_HIDE_RICH_EDITOR_BTN:
                SaragramConfig.setHideRichEditorButton(!SaragramConfig.isHideRichEditorButton());
                break;
            case ID_HIDE_PINNED_MSG:
                SaragramConfig.setHidePinnedMessage(!SaragramConfig.isHidePinnedMessage());
                break;
            case ID_HIDE_VISUAL_REACTIONS:
                SaragramConfig.setHideVisualReactions(!SaragramConfig.isHideVisualReactions());
                getNotificationCenter().postNotificationName(org.telegram.messenger.NotificationCenter.updateInterfaces, 0);
                break;
            case ID_DISABLE_SWIPE_REPLY:
                SaragramConfig.setDisableSwipeToReply(!SaragramConfig.isDisableSwipeToReply());
                break;
            case ID_HIDE_KEYBOARD_ON_SCROLL:
                SaragramConfig.setHideKeyboardOnScroll(!SaragramConfig.isHideKeyboardOnScroll());
                break;
            case ID_CONFIRM_CALL:
                SaragramConfig.setConfirmBeforeCall(!SaragramConfig.isConfirmBeforeCall());
                break;
            case ID_CONFIRM_STICKER_GIF:
                SaragramConfig.setConfirmBeforeStickerGif(!SaragramConfig.isConfirmBeforeStickerGif());
                break;
            case ID_CONFIRM_VOICE_VIDEO_MSG:
                SaragramConfig.setConfirmBeforeVoiceVideoMsg(!SaragramConfig.isConfirmBeforeVoiceVideoMsg());
                break;
            case ID_DISABLE_NEXT_CHANNEL:
                SaragramConfig.setDisableNextChannelSwipe(!SaragramConfig.isDisableNextChannelSwipe());
                break;
            default:
                return;
        }
        listView.adapter.update(true);
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }

    private String getDoubleTapLabel() {
        switch (SaragramConfig.getDoubleTapAction()) {
            case SaragramConfig.DOUBLE_TAP_REPLY:
                return SaragramStrings.get("dt_reply");
            case SaragramConfig.DOUBLE_TAP_COPY:
                return SaragramStrings.get("dt_copy");
            case SaragramConfig.DOUBLE_TAP_FORWARD:
                return SaragramStrings.get("dt_forward");
            case SaragramConfig.DOUBLE_TAP_SAVE:
                return SaragramStrings.get("dt_save");
            case SaragramConfig.DOUBLE_TAP_NONE:
                return SaragramStrings.get("dt_none");
            default:
                return SaragramStrings.get("dt_reaction");
        }
    }

    private void showDoubleTapDialog() {
        if (getParentActivity() == null) {
            return;
        }
        CharSequence[] choices = new CharSequence[]{
                SaragramStrings.get("dt_reaction"),
                SaragramStrings.get("dt_reply"),
                SaragramStrings.get("dt_copy"),
                SaragramStrings.get("dt_forward"),
                SaragramStrings.get("dt_save"),
                SaragramStrings.get("dt_none")
        };
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(SaragramStrings.get("double_tap_action"));
        builder.setItems(choices, (dialog, which) -> {
            SaragramConfig.setDoubleTapAction(which);
            listView.adapter.update(true);
        });
        showDialog(builder.create());
    }

    private void showVoiceQualityDialog() {
        if (getParentActivity() == null) {
            return;
        }
        CharSequence[] choices = new CharSequence[]{
                SaragramStrings.get("vq_standard"),
                SaragramStrings.get("vq_hd"),
                SaragramStrings.get("vq_studio"),
                SaragramStrings.get("vq_ultra"),
                SaragramStrings.get("vq_master"),
                SaragramStrings.get("vq_max")
        };
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(SaragramStrings.get("voice_quality"));
        builder.setItems(choices, (dialog, which) -> {
            SaragramConfig.setVoiceQualityMode(which);
            listView.adapter.update(true);
        });
        showDialog(builder.create());
    }

    private void showVoiceChannelDialog() {
        if (getParentActivity() == null) {
            return;
        }
        CharSequence[] choices = new CharSequence[]{
                SaragramStrings.get("vch_auto"),
                SaragramStrings.get("vch_stereo"),
                SaragramStrings.get("vch_mono")
        };
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(SaragramStrings.get("voice_channel_mode"));
        builder.setItems(choices, (dialog, which) -> {
            SaragramConfig.setVoiceChannelMode(which);
            listView.adapter.update(true);
        });
        showDialog(builder.create());
    }

    private void showVoiceSampleRateDialog() {
        if (getParentActivity() == null) {
            return;
        }
        final int[] rates = new int[]{48000, 24000, 16000};
        CharSequence[] choices = new CharSequence[]{"48000 Hz (48 kHz)", "24000 Hz (24 kHz)", "16000 Hz (16 kHz)"};
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(SaragramStrings.get("voice_sample_rate"));
        builder.setItems(choices, (dialog, which) -> {
            if (which >= 0 && which < rates.length) {
                SaragramConfig.setVoiceSampleRate(rates[which]);
                listView.adapter.update(true);
            }
        });
        showDialog(builder.create());
    }

    private String getVoiceOutputLabel() {
        switch (SaragramConfig.getVoiceOutputMode()) {
            case SaragramConfig.VOICE_OUT_SPEAKER:
                return SaragramStrings.get("vout_speaker");
            case SaragramConfig.VOICE_OUT_EARPIECE:
                return SaragramStrings.get("vout_earpiece");
            default:
                return SaragramStrings.get("vout_auto");
        }
    }

    private void showVoiceOutputDialog() {
        if (getParentActivity() == null) {
            return;
        }
        CharSequence[] choices = new CharSequence[]{
                SaragramStrings.get("vout_auto"),
                SaragramStrings.get("vout_speaker"),
                SaragramStrings.get("vout_earpiece")
        };
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(SaragramStrings.get("voice_output_mode"));
        builder.setItems(choices, (dialog, which) -> {
            SaragramConfig.setVoiceOutputMode(which);
            listView.adapter.update(true);
        });
        showDialog(builder.create());
    }

    private void showOutgoingTranslateTargetDialog() {
        if (getParentActivity() == null) {
            return;
        }
        final String[] codes = new String[]{"en", "fa", "ar", "tr", "de", "fr", "ru"};
        CharSequence[] choices = new CharSequence[]{
                "English (EN)", "فارسی (FA)", "العربية (AR)", "Türkçe (TR)", "Deutsch (DE)", "Français (FR)", "Русский (RU)"
        };
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(SaragramStrings.get("outgoing_translate_target"));
        builder.setItems(choices, (dialog, which) -> {
            if (which >= 0 && which < codes.length) {
                SaragramConfig.setOutgoingTranslateTarget(codes[which]);
                listView.adapter.update(true);
            }
        });
        showDialog(builder.create());
    }

    private void showVoiceSkipDialog() {
        if (getParentActivity() == null) {
            return;
        }
        final int[] steps = new int[]{5, 10, 15};
        CharSequence[] choices = new CharSequence[]{
                SaragramStrings.format("voice_skip_seconds_fmt", 5),
                SaragramStrings.format("voice_skip_seconds_fmt", 10),
                SaragramStrings.format("voice_skip_seconds_fmt", 15)
        };
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(SaragramStrings.get("voice_skip_step"));
        builder.setItems(choices, (dialog, which) -> {
            if (which >= 0 && which < steps.length) {
                SaragramConfig.setVoiceSkipSeconds(steps[which]);
                listView.adapter.update(true);
            }
        });
        showDialog(builder.create());
    }
}

package org.telegram.saragram;

import android.text.TextUtils;
import android.view.accessibility.AccessibilityNodeInfo;

import androidx.media3.common.C;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;

import java.util.Calendar;

public final class SaragramAccessibility {

    private SaragramAccessibility() {
    }

    /**
     * Fixes official Telegram's accessibility bug that unconditionally prefixes every message
     * timestamp with "TodayAt", even for messages from previous days or months.
     */
    public static String formatMessageTimestamp(MessageObject msg, CharSequence currentTimeString, boolean isOut) {
        int resId = isOut ? R.string.AccDescrSentDate : R.string.AccDescrReceivedDate;
        String key = isOut ? "AccDescrSentDate" : "AccDescrReceivedDate";

        if (!SaragramConfig.isFixWrongTodayEnabled() || msg == null || msg.messageOwner == null || msg.messageOwner.date <= 0) {
            String fallback = LocaleController.getString("TodayAt", R.string.TodayAt) + " " + currentTimeString;
            return LocaleController.formatString(key, resId, fallback);
        }

        long msgMillis = msg.messageOwner.date * 1000L;
        Calendar now = Calendar.getInstance();
        int nowDay = now.get(Calendar.DAY_OF_YEAR);
        int nowYear = now.get(Calendar.YEAR);
        Calendar msgCal = Calendar.getInstance();
        msgCal.setTimeInMillis(msgMillis);
        int msgDay = msgCal.get(Calendar.DAY_OF_YEAR);
        int msgYear = msgCal.get(Calendar.YEAR);

        String formattedTime;
        if (msgDay == nowDay && msgYear == nowYear) {
            formattedTime = currentTimeString != null ? currentTimeString.toString() : LocaleController.formatDateAudio(msg.messageOwner.date, true);
        } else {
            formattedTime = LocaleController.formatDateAudio(msg.messageOwner.date, false);
        }
        return LocaleController.formatString(key, resId, formattedTime);
    }

    public static String formatActiveVoiceStatus(MessageObject msg) {
        if (msg == null || !(msg.isVoice() || msg.isRoundVideo() || msg.isMusic())) {
            return null;
        }
        MediaController mc = MediaController.getInstance();
        if (!mc.isPlayingMessage(msg)) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        sb.append(mc.isMessagePaused() ? SaragramStrings.get("acc_paused_now") : SaragramStrings.get("acc_playing_now"));

        long durationMs = mc.getDuration();
        if (durationMs <= 0 || durationMs == C.TIME_UNSET) {
            double sec = msg.getDuration();
            if (sec > 0) {
                durationMs = (long) (sec * 1000.0);
            }
        }
        long posMs = mc.getProgressMs(msg);
        if (posMs < 0 && durationMs > 0) {
            posMs = (long) (msg.audioProgress * durationMs);
        }
        if (durationMs > 0 && posMs >= 0) {
            sb.append(", ");
            sb.append(SaragramStrings.format(
                    "acc_position_fmt",
                    SaragramVoiceControls.formatTimeSec((int) (posMs / 1000L)),
                    SaragramVoiceControls.formatTimeSec((int) (durationMs / 1000L))
            ));
        }
        float speed = mc.getPlaybackSpeed(msg.isMusic());
        if (Math.abs(speed - 1.0f) >= 0.05f) {
            sb.append(", ");
            sb.append(SaragramStrings.format("acc_speed_fmt", SaragramVoiceControls.formatSpeedLabel(speed)));
        }
        return sb.toString();
    }

    public static CharSequence extractCopyableText(MessageObject msg) {
        if (msg == null) {
            return null;
        }
        if (msg.richLayout != null && !TextUtils.isEmpty(msg.richLayout.joinedText)) {
            return msg.richLayout.joinedText;
        }
        if (!TextUtils.isEmpty(msg.caption)) {
            return msg.caption;
        }
        if (!TextUtils.isEmpty(msg.messageText) && (msg.type == MessageObject.TYPE_TEXT || msg.type == MessageObject.TYPE_ARTICLE || msg.isAnimatedEmoji())) {
            return msg.messageText;
        }
        if (msg.messageOwner != null && !TextUtils.isEmpty(msg.messageOwner.message)) {
            return msg.messageOwner.message;
        }
        return null;
    }

    public static void addMessageQuickActions(AccessibilityNodeInfo info, MessageObject msg, boolean canReply, boolean canForward) {
        if (info == null || msg == null || !SaragramConfig.isQuickMessageActionsEnabled()) {
            return;
        }
        if (!TextUtils.isEmpty(extractCopyableText(msg))) {
            info.addAction(new AccessibilityNodeInfo.AccessibilityAction(
                    R.id.acc_action_saragram_copy,
                    SaragramStrings.get("acc_copy_text")
            ));
        }
        if (canReply && msg.getId() > 0 && !msg.isSponsored()) {
            info.addAction(new AccessibilityNodeInfo.AccessibilityAction(
                    R.id.acc_action_saragram_reply,
                    SaragramStrings.get("acc_reply_msg")
            ));
        }
        if (canForward && msg.getId() > 0 && !msg.isSponsored() && (msg.messageOwner == null || !msg.messageOwner.noforwards)) {
            info.addAction(new AccessibilityNodeInfo.AccessibilityAction(
                    R.id.acc_action_saragram_forward_no_quote,
                    SaragramStrings.get("acc_fwd_no_quote")
            ));
        }
        if (msg.isVoice() || msg.isRoundVideo() || msg.isMusic()) {
            int step = SaragramConfig.getVoiceSkipSeconds();
            if (MediaController.getInstance().isPlayingMessage(msg)) {
                info.addAction(new AccessibilityNodeInfo.AccessibilityAction(
                        R.id.acc_action_saragram_voice_back,
                        SaragramStrings.format("acc_voice_back_fmt", step)
                ));
                info.addAction(new AccessibilityNodeInfo.AccessibilityAction(
                        R.id.acc_action_saragram_voice_forward,
                        SaragramStrings.format("acc_voice_forward_fmt", step)
                ));
            }
            float speed = MediaController.getInstance().getPlaybackSpeed(msg.isMusic());
            info.addAction(new AccessibilityNodeInfo.AccessibilityAction(
                    R.id.acc_action_saragram_voice_speed,
                    SaragramStrings.format("acc_voice_speed_fmt", SaragramVoiceControls.formatSpeedLabel(speed))
            ));
            if (SaragramConfig.isA11yVoiceQuickMenu()) {
                info.addAction(new AccessibilityNodeInfo.AccessibilityAction(
                        R.id.acc_action_saragram_voice_menu,
                        SaragramStrings.get("a11y_voice_quick_menu")
                ));
            }
        }
        if (!TextUtils.isEmpty(extractCopyableText(msg))) {
            info.addAction(new AccessibilityNodeInfo.AccessibilityAction(
                    R.id.acc_action_saragram_codec,
                    SaragramStrings.get("codec_menu_action")
            ));
        }
        if (SaragramConfig.isA11yImageOcrEnabled() && (msg.isPhoto() || msg.isSticker() || msg.isAnimatedSticker())) {
            info.addAction(new AccessibilityNodeInfo.AccessibilityAction(
                    R.id.acc_action_saragram_ocr,
                    SaragramStrings.get("a11y_image_ocr")
            ));
        }
    }

    public static void addDialogQuickActions(AccessibilityNodeInfo info, boolean hasUnread, boolean isMuted, boolean isLocalPinned) {
        if (info == null || !SaragramConfig.isQuickMessageActionsEnabled()) {
            return;
        }
        boolean fa = SaragramStrings.isPersian();
        if (hasUnread) {
            info.addAction(new AccessibilityNodeInfo.AccessibilityAction(
                    R.id.acc_action_saragram_dialog_mark_read,
                    fa ? "علامت‌گذاری به عنوان خوانده‌شده" : "Mark as read"
            ));
        }
        info.addAction(new AccessibilityNodeInfo.AccessibilityAction(
                R.id.acc_action_saragram_dialog_mute,
                isMuted ? (fa ? "باصدا کردن اعلان چت" : "Unmute notifications")
                        : (fa ? "بی‌صدا کردن اعلان چت" : "Mute notifications")
        ));
        if (SaragramConfig.isLocalPinEnabled()) {
            info.addAction(new AccessibilityNodeInfo.AccessibilityAction(
                    R.id.acc_action_saragram_dialog_local_pin,
                    isLocalPinned ? SaragramStrings.get("v2_local_unpin_action")
                            : SaragramStrings.get("v2_local_pin_action")
            ));
        }
        info.addAction(new AccessibilityNodeInfo.AccessibilityAction(
                R.id.acc_action_saragram_dialog_summary,
                fa ? "گزارش سریع وضعیت این چت" : "Announce chat status"
        ));
    }

    public static void announce(CharSequence text) {
        if (!TextUtils.isEmpty(text)) {
            AndroidUtilities.makeAccessibilityAnnouncement(text);
        }
    }
}

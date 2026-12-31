package org.telegram.saragram;

import org.telegram.tlgen.*;

import android.content.Context;
import android.os.SystemClock;
import android.speech.tts.TextToSpeech;
import android.text.TextUtils;
import android.view.accessibility.AccessibilityManager;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;

import java.util.Locale;

/**
 * Automatically speaks incoming messages in the active open chat when enabled.
 */
public final class SaragramAutoReader {

    private static volatile long lastSpeakMs = 0L;
    private static volatile TextToSpeech fallbackTts;
    private static volatile boolean ttsReady = false;

    private SaragramAutoReader() {
    }

    public static void onIncomingMessage(int account, MessageObject msg) {
        if (!SaragramConfig.isAutoReadIncoming() || msg == null || msg.isOutOwner() || msg.messageOwner == null) {
            return;
        }
        long now = SystemClock.elapsedRealtime();
        if (now - lastSpeakMs < 1400) {
            return;
        }
        CharSequence body = !TextUtils.isEmpty(msg.messageText) ? msg.messageText : msg.caption;
        if (TextUtils.isEmpty(body)) {
            return;
        }
        CharSequence cleaned = SaragramTalkBackCleaner.cleanForSpeech(body);
        String text = cleaned == null ? "" : cleaned.toString().trim();
        if (text.isEmpty()) {
            return;
        }
        if (text.length() > 320) {
            text = text.substring(0, 320);
        }

        String sender = "";
        long fromId = msg.getFromChatId();
        if (fromId > 0) {
            TLGen_User u = MessagesController.getInstance(account).getUser(fromId);
            if (u != null) {
                sender = UserObject.getFirstName(u);
            }
        }
        final String utterance = TextUtils.isEmpty(sender) ? text : (sender + ": " + text);
        lastSpeakMs = now;

        AndroidUtilities.runOnUIThread(() -> speak(utterance));
    }

    private static void speak(String text) {
        Context ctx = ApplicationLoader.applicationContext;
        if (ctx == null || TextUtils.isEmpty(text)) {
            return;
        }
        try {
            AccessibilityManager am = (AccessibilityManager) ctx.getSystemService(Context.ACCESSIBILITY_SERVICE);
            if (am != null && am.isEnabled()) {
                AndroidUtilities.makeAccessibilityAnnouncement(text);
                return;
            }
        } catch (Throwable ignore) {
        }
        speakWithTts(ctx, text);
    }

    private static synchronized void speakWithTts(Context ctx, String text) {
        if (fallbackTts == null) {
            fallbackTts = new TextToSpeech(ctx.getApplicationContext(), status -> {
                ttsReady = (status == TextToSpeech.SUCCESS);
                if (ttsReady && fallbackTts != null) {
                    try {
                        fallbackTts.setLanguage(SaragramStrings.isPersian() ? new Locale("fa") : Locale.US);
                        fallbackTts.speak(text, TextToSpeech.QUEUE_ADD, null, "sg_auto_" + System.currentTimeMillis());
                    } catch (Throwable ignore) {
                    }
                }
            });
        } else if (ttsReady) {
            try {
                fallbackTts.speak(text, TextToSpeech.QUEUE_ADD, null, "sg_auto_" + System.currentTimeMillis());
            } catch (Throwable ignore) {
            }
        }
    }
}

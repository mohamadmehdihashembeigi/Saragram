package org.telegram.saragram;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.speech.RecognizerIntent;
import android.text.SpannableStringBuilder;
import android.text.TextUtils;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.Result;
import com.google.zxing.common.HybridBinarizer;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Comprehensive Blind & Screen-Reader Accessibility toolkit for Saragram 2.0.0:
 * - Exact Poll vote count, percentage, total voters, and user-choice reader
 * - Rich sticker & media metadata describer + On-demand Image OCR & QR reader
 * - Full Accessible Quick Voice Control Menu
 * - First-send chat-name confirmation guard
 * - Quiet rate-limited live typing/recording announcer
 * - Global Saragram status announcer (proxy, ping, unread, ghost, DND)
 * - Direct Voice Search shortcut
 */
public final class SaragramA11yHelper {

    public static final int REQ_VOICE_SEARCH = 7681;

    private static final Set<Long> confirmedSendDialogs = new HashSet<>();
    private static long lastLiveStatusTime = 0L;
    private static String lastLiveStatusText = "";

    private SaragramA11yHelper() {
    }

    /**
     * Appends exact Poll total voters and per-option vote count + percentage + user choice
     * onto the host message node so screen readers read full poll stats in one clean pass.
     */
    public static void appendPollSummary(SpannableStringBuilder sb, MessageObject msg) {
        if (sb == null || msg == null || !SaragramConfig.isPollVoteReaderEnabled()) {
            return;
        }
        TLRPC.MessageMedia media = MessageObject.getMedia(msg.messageOwner);
        if (!(media instanceof TLRPC.TL_messageMediaPoll)) {
            return;
        }
        TLRPC.TL_messageMediaPoll pollMedia = (TLRPC.TL_messageMediaPoll) media;
        TLRPC.Poll poll = pollMedia.poll;
        TLRPC.PollResults results = pollMedia.results;
        if (poll == null) {
            return;
        }
        boolean fa = SaragramStrings.isPersian();
        int totalVoters = results != null ? results.total_voters : 0;
        sb.append(fa ? "، کل آرا: " : ", total votes: ").append(String.valueOf(totalVoters)).append(fa ? " رأی" : "");

        if (poll.answers != null && !poll.answers.isEmpty()) {
            for (int i = 0; i < poll.answers.size(); i++) {
                TLRPC.PollAnswer ans = poll.answers.get(i);
                if (ans == null) continue;
                String optText = ans.text != null && ans.text.text != null ? ans.text.text : "";
                TLRPC.PollAnswerVoters voterInfo = findAnswerVoters(results, ans.option);
                sb.append(fa ? "؛ گزینه " : "; option ").append(String.valueOf(i + 1)).append(": ").append(optText);
                if (voterInfo != null) {
                    int pct = totalVoters > 0 ? Math.round((voterInfo.voters * 100f) / totalVoters) : 0;
                    sb.append(fa ? "، " : ", ").append(String.valueOf(voterInfo.voters)).append(fa ? " رأی، " : " votes, ").append(String.valueOf(pct)).append("%");
                    if (voterInfo.chosen) {
                        sb.append(fa ? " (انتخاب شما)" : " (your vote)");
                    }
                    if (poll.quiz && (voterInfo.chosen || voterInfo.correct)) {
                        sb.append(voterInfo.correct
                                ? (fa ? " (پاسخ صحیح)" : " (correct)")
                                : (fa ? " (پاسخ نادرست)" : " (incorrect)"));
                    }
                }
            }
        }
    }

    /**
     * Formats an individual poll option virtual node with exact vote count + percentage + chosen status.
     */
    public static String formatPollOptionAccessibility(MessageObject msg, TLRPC.PollAnswer answer,
                                                       CharSequence title, int percent,
                                                       boolean chosen, boolean correct, boolean voted) {
        boolean fa = SaragramStrings.isPersian();
        StringBuilder sb = new StringBuilder();
        if (title != null) {
            sb.append(title);
        }
        if (!SaragramConfig.isPollVoteReaderEnabled()) {
            if (voted) {
                sb.append(", ").append(percent).append("%");
            }
            return sb.toString();
        }
        TLRPC.MessageMedia media = msg != null ? MessageObject.getMedia(msg.messageOwner) : null;
        TLRPC.TL_messageMediaPoll pollMedia = media instanceof TLRPC.TL_messageMediaPoll ? (TLRPC.TL_messageMediaPoll) media : null;
        TLRPC.PollAnswerVoters voterInfo = (pollMedia != null && answer != null)
                ? findAnswerVoters(pollMedia.results, answer.option) : null;
        if (voted || voterInfo != null) {
            int votes = voterInfo != null ? voterInfo.voters : -1;
            int total = pollMedia != null && pollMedia.results != null ? pollMedia.results.total_voters : 0;
            int pct = percent;
            if (pct == 0 && votes > 0 && total > 0) {
                pct = Math.round((votes * 100f) / total);
            }
            if (votes >= 0) {
                sb.append(fa ? "، " : ", ").append(votes).append(fa ? " رأی" : " votes");
            }
            sb.append(fa ? "، " : ", ").append(pct).append(fa ? " درصد" : "%");
            if (chosen || (voterInfo != null && voterInfo.chosen)) {
                sb.append(fa ? "، انتخاب شما" : ", your choice");
            }
            if (pollMedia != null && pollMedia.poll != null && pollMedia.poll.quiz && (chosen || correct)) {
                sb.append(correct
                        ? (fa ? "، پاسخ صحیح" : ", correct answer")
                        : (fa ? "، پاسخ نادرست" : ", incorrect answer"));
            }
        } else {
            sb.append(fa ? "، برای رأی دادن دو بار ضربه بزنید" : ", double tap to vote");
        }
        return sb.toString();
    }

    private static TLRPC.PollAnswerVoters findAnswerVoters(TLRPC.PollResults results, byte[] option) {
        if (results == null || results.results == null || option == null) {
            return null;
        }
        for (int i = 0; i < results.results.size(); i++) {
            TLRPC.PollAnswerVoters v = results.results.get(i);
            if (v != null && v.option != null && Arrays.equals(v.option, option)) {
                return v;
            }
        }
        return null;
    }

    /**
     * Rich offline media & sticker description appended when Image OCR / Sticker Description is enabled.
     */
    public static String describeMediaExtra(MessageObject msg) {
        if (msg == null || !SaragramConfig.isA11yImageOcrEnabled()) {
            return null;
        }
        boolean fa = SaragramStrings.isPersian();
        if (msg.isSticker() || msg.isAnimatedSticker()) {
            String emoji = msg.getStickerEmoji();
            if (!TextUtils.isEmpty(emoji)) {
                return (fa ? "استیکر با ایموجی " : "Sticker with emoji ") + emoji;
            }
            return fa ? "استیکر" : "Sticker";
        }
        if (msg.isPhoto() && msg.photoThumbs != null && !msg.photoThumbs.isEmpty()) {
            TLRPC.PhotoSize best = FileLoader.getClosestPhotoSizeWithSize(msg.photoThumbs, 1280);
            if (best != null && best.w > 0 && best.h > 0) {
                String orient = best.w > best.h ? (fa ? "افقی" : "landscape")
                        : best.h > best.w ? (fa ? "عمودی" : "portrait") : (fa ? "مربعی" : "square");
                return fa ? ("تصویر " + orient + " " + best.w + " در " + best.h)
                        : ("Photo " + orient + " " + best.w + "x" + best.h);
            }
        }
        if (msg.isGif()) {
            return fa ? "تصویر متحرک گیف" : "Animated GIF";
        }
        return null;
    }

    /**
     * Reads text from a photo message (local QR/metadata first + optional online Persian/English OCR)
     * or describes sticker/media details clearly for screen-reader users.
     */
    public static void readImageTextOrDescribe(Activity activity, BaseFragment fragment, MessageObject msg, int account) {
        if (activity == null || msg == null) return;
        boolean fa = SaragramStrings.isPersian();
        if (msg.isSticker() || msg.isAnimatedSticker()) {
            String desc = describeMediaExtra(msg);
            if (TextUtils.isEmpty(desc)) desc = fa ? "استیکر" : "Sticker";
            SaragramAccessibility.announce(desc);
            if (fragment != null) {
                BulletinFactory.of(fragment).createSimpleBulletin(R.raw.info, desc).show();
            }
            return;
        }
        File file = FileLoader.getInstance(account).getPathToMessage(msg.messageOwner);
        if (file == null || !file.exists()) {
            String notReady = fa ? "ابتدا عکس را دانلود کنید تا متن آن خوانده شود." : "Download the photo first to read its text.";
            SaragramAccessibility.announce(notReady);
            if (fragment != null) {
                BulletinFactory.of(fragment).createErrorBulletin(notReady).show();
            }
            return;
        }

        if (fragment != null) {
            BulletinFactory.of(fragment).createSimpleBulletin(R.raw.info,
                    fa ? "در حال بررسی و استخراج متن از تصویر..." : "Analyzing image text...").show();
        }
        SaragramAccessibility.announce(fa ? "در حال خواندن متن تصویر" : "Reading image text");

        new Thread(() -> {
            String qrText = tryDecodeQrFromFile(file);
            String ocrText = tryOnlineOcr(file);
            StringBuilder out = new StringBuilder();
            if (!TextUtils.isEmpty(qrText)) {
                out.append(fa ? "کد QR شناسایی‌شده:\n" : "Detected QR code:\n").append(qrText).append("\n\n");
            }
            if (!TextUtils.isEmpty(ocrText)) {
                out.append(fa ? "متن داخل تصویر:\n" : "Image text:\n").append(ocrText);
            }
            if (out.length() == 0) {
                String extra = describeMediaExtra(msg);
                out.append(!TextUtils.isEmpty(extra) ? extra : (fa ? "متن خوانایی در تصویر تشخیص داده نشد." : "No readable text found in image."));
            }
            final String finalResult = out.toString().trim();
            AndroidUtilities.runOnUIThread(() -> {
                SaragramAccessibility.announce(finalResult);
                if (activity.isFinishing()) return;
                AlertDialog.Builder b = new AlertDialog.Builder(activity);
                b.setTitle(SaragramStrings.get("a11y_image_ocr"));
                b.setMessage(finalResult);
                b.setPositiveButton(SaragramStrings.get("copy_action"), (d, w) -> {
                    AndroidUtilities.addToClipboard(finalResult);
                    SaragramAccessibility.announce(SaragramStrings.get("acc_copied_announcement"));
                });
                b.setNegativeButton(SaragramStrings.get("ok"), null);
                if (fragment != null) {
                    fragment.showDialog(b.create());
                } else {
                    b.show();
                }
            });
        }, "SaragramOcr").start();
    }

    public static String tryDecodeQrFromFile(File file) {
        if (file == null || !file.exists()) return null;
        try {
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = 1;
            Bitmap bmp = BitmapFactory.decodeFile(file.getAbsolutePath(), opts);
            if (bmp == null) return null;
            int maxDim = 1024;
            if (bmp.getWidth() > maxDim || bmp.getHeight() > maxDim) {
                float sc = Math.min((float) maxDim / bmp.getWidth(), (float) maxDim / bmp.getHeight());
                Bitmap scaled = Bitmap.createScaledBitmap(bmp, Math.max(1, (int) (bmp.getWidth() * sc)), Math.max(1, (int) (bmp.getHeight() * sc)), true);
                bmp.recycle();
                bmp = scaled;
            }
            int w = bmp.getWidth();
            int h = bmp.getHeight();
            int[] pixels = new int[w * h];
            bmp.getPixels(pixels, 0, w, 0, 0, w, h);
            bmp.recycle();
            RGBLuminanceSource source = new RGBLuminanceSource(w, h, pixels);
            BinaryBitmap binaryBitmap = new BinaryBitmap(new HybridBinarizer(source));
            Result res = new MultiFormatReader().decode(binaryBitmap);
            return res != null ? res.getText() : null;
        } catch (Throwable ignore) {
            return null;
        }
    }

    private static String tryOnlineOcr(File file) {
        HttpURLConnection conn = null;
        try {
            Bitmap bmp = BitmapFactory.decodeFile(file.getAbsolutePath());
            if (bmp == null) return null;
            int maxDim = 1024;
            if (bmp.getWidth() > maxDim || bmp.getHeight() > maxDim) {
                float sc = Math.min((float) maxDim / bmp.getWidth(), (float) maxDim / bmp.getHeight());
                Bitmap scaled = Bitmap.createScaledBitmap(bmp, Math.max(1, (int) (bmp.getWidth() * sc)), Math.max(1, (int) (bmp.getHeight() * sc)), true);
                bmp.recycle();
                bmp = scaled;
            }
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            bmp.compress(Bitmap.CompressFormat.JPEG, 78, baos);
            bmp.recycle();
            String b64 = "data:image/jpeg;base64," + android.util.Base64.encodeToString(baos.toByteArray(), android.util.Base64.NO_WRAP);

            String body = "apikey=helloworld&language=" + (SaragramStrings.isPersian() ? "ara" : "eng")
                    + "&isOverlayRequired=false&OCREngine=2&base64Image=" + URLEncoder.encode(b64, "UTF-8");

            conn = (HttpURLConnection) new URL("https://api.ocr.space/parse/image").openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(12000);
            conn.setReadTimeout(18000);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
            try (OutputStream os = conn.getOutputStream()) {
                os.write(body.getBytes(StandardCharsets.UTF_8));
            }
            if (conn.getResponseCode() != 200) return null;
            StringBuilder resp = new StringBuilder();
            try (InputStream is = conn.getInputStream();
                 BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) resp.append(line);
            }
            JSONObject obj = new JSONObject(resp.toString());
            JSONArray parsed = obj.optJSONArray("ParsedResults");
            if (parsed != null && parsed.length() > 0) {
                String text = parsed.getJSONObject(0).optString("ParsedText", "").trim();
                return text.isEmpty() ? null : text;
            }
        } catch (Throwable ignore) {
        } finally {
            if (conn != null) conn.disconnect();
        }
        return null;
    }

    /**
     * Full accessible Voice Control menu invoked from TalkBack/Jieshuo custom actions.
     */
    public static void showAccessibleVoiceMenu(Activity activity, BaseFragment fragment, MessageObject msg, int account) {
        if (activity == null || msg == null) return;
        boolean fa = SaragramStrings.isPersian();
        MediaController mc = MediaController.getInstance();
        boolean playing = mc.isPlayingMessage(msg) && !mc.isMessagePaused();
        int step = SaragramConfig.getVoiceSkipSeconds();
        float curSpeed = mc.getPlaybackSpeed(msg.isMusic());

        ArrayList<CharSequence> labels = new ArrayList<>();
        labels.add(playing ? (fa ? "مکث پخش" : "Pause") : (fa ? "پخش / ادامه" : "Play / Resume"));
        labels.add(SaragramStrings.format("acc_voice_back_fmt", step));
        labels.add(SaragramStrings.format("acc_voice_forward_fmt", step));
        labels.add(SaragramStrings.format("acc_voice_speed_fmt", SaragramVoiceControls.formatSpeedLabel(curSpeed))
                + (fa ? " (انتخاب سرعت)" : " (Pick speed)"));
        labels.add(fa ? "پخش از ابتدا" : "Restart from beginning");
        labels.add(SaragramStrings.get("save_voice_action"));
        labels.add(SaragramStrings.get("export_voice_action"));

        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle(SaragramStrings.get("a11y_voice_quick_menu"));
        b.setItems(labels.toArray(new CharSequence[0]), (d, which) -> {
            switch (which) {
                case 0:
                    if (playing) {
                        mc.pauseMessage(msg);
                    } else {
                        SaragramVoiceCueHelper.silenceScreenReaderIfEnabled(activity);
                        mc.playMessage(msg);
                    }
                    break;
                case 1:
                    SaragramVoiceControls.seekRelative(msg, -step);
                    break;
                case 2:
                    SaragramVoiceControls.seekRelative(msg, step);
                    break;
                case 3:
                    SaragramVoiceControls.showSpeedPickerDialog(activity, fragment, msg.isMusic());
                    break;
                case 4:
                    if (!mc.isPlayingMessage(msg)) mc.playMessage(msg);
                    mc.seekToProgress(msg, 0f);
                    SaragramAccessibility.announce(SaragramStrings.get("acc_seek_start"));
                    break;
                case 5:
                    SaragramMediaSaver.saveVoiceOrRoundVideo(activity, fragment, account, msg);
                    break;
                case 6:
                    SaragramMediaSaver.promptExportVoiceWithCustomName(activity, fragment, account, msg);
                    break;
            }
        });
        b.setNegativeButton(SaragramStrings.get("cancel"), null);
        if (fragment != null) {
            fragment.showDialog(b.create());
        } else {
            b.show();
        }
    }

    /**
     * Asks for chat name confirmation before the first message sent in a chat during this session.
     */
    public static boolean needsFirstSendConfirmation(long dialogId) {
        return SaragramConfig.isA11yConfirmChatBeforeSend() && dialogId != 0 && !confirmedSendDialogs.contains(dialogId);
    }

    public static void confirmFirstSend(Activity activity, BaseFragment fragment, long dialogId, String chatTitle, Runnable onConfirmed) {
        if (!needsFirstSendConfirmation(dialogId) || activity == null) {
            if (onConfirmed != null) onConfirmed.run();
            return;
        }
        boolean fa = SaragramStrings.isPersian();
        String title = TextUtils.isEmpty(chatTitle) ? (fa ? "این گفتگو" : "this chat") : chatTitle;
        String msg = fa
                ? ("آیا مطمئنید می‌خواهید پیام خود را در گفتگوی «" + title + "» ارسال کنید؟")
                : ("Send your message to \"" + title + "\"?");
        SaragramAccessibility.announce(msg);
        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle(SaragramStrings.get("a11y_confirm_chat_send"));
        b.setMessage(msg);
        b.setPositiveButton(fa ? "بله، ارسال شود" : "Yes, Send", (d, w) -> {
            confirmedSendDialogs.add(dialogId);
            if (onConfirmed != null) onConfirmed.run();
        });
        b.setNegativeButton(SaragramStrings.get("cancel"), null);
        if (fragment != null) {
            fragment.showDialog(b.create());
        } else {
            b.show();
        }
    }

    public static void clearConfirmedDialog(long dialogId) {
        confirmedSendDialogs.remove(dialogId);
    }

    /**
     * Quietly announces live typing/recording activity in the currently open chat,
     * rate-limited and suppressed while audio/voice is actively playing.
     */
    public static void announceLiveActivityQuietly(CharSequence printingStatus) {
        if (!SaragramConfig.isA11yLiveActivityAnnounce() || TextUtils.isEmpty(printingStatus)) {
            return;
        }
        MediaController mc = MediaController.getInstance();
        if (mc != null && mc.getPlayingMessageObject() != null && !mc.isMessagePaused()) {
            return;
        }
        String text = printingStatus.toString().trim();
        if (text.isEmpty()) return;
        long now = System.currentTimeMillis();
        if (text.equals(lastLiveStatusText) && (now - lastLiveStatusTime) < 8000L) {
            return;
        }
        if ((now - lastLiveStatusTime) < 4000L) {
            return;
        }
        lastLiveStatusText = text;
        lastLiveStatusTime = now;
        SaragramAccessibility.announce(text);
    }

    /**
     * Announces full global Saragram status (Proxy, Ping, Connection, Unread count, Ghost, DND).
     */
    public static void announceGlobalStatus(BaseFragment fragment, int account) {
        boolean fa = SaragramStrings.isPersian();
        StringBuilder sb = new StringBuilder();
        int connState = ConnectionsManager.getInstance(account).getConnectionState();
        if (connState == ConnectionsManager.ConnectionStateConnected) {
            sb.append(fa ? "متصل به سرور" : "Connected");
        } else if (connState == ConnectionsManager.ConnectionStateUpdating) {
            sb.append(fa ? "در حال بروزرسانی" : "Updating");
        } else {
            sb.append(fa ? "در حال اتصال" : "Connecting");
        }

        if (SharedConfig.isProxyEnabled() && SharedConfig.currentProxy != null) {
            long ping = SharedConfig.currentProxy.ping;
            if (ping > 0 && ping < 10000) {
                sb.append(fa ? ("، پروکسی فعال با پینگ " + ping + " میلی‌ثانیه") : (", proxy active, ping " + ping + " ms"));
            } else {
                sb.append(fa ? "، پروکسی فعال" : ", proxy active");
            }
        } else {
            sb.append(fa ? "، بدون پروکسی" : ", direct connection");
        }

        MessagesController mc = MessagesController.getInstance(account);
        int unreadChats = 0;
        int unreadMsgs = 0;
        java.util.ArrayList<TLRPC.Dialog> dialogsList = mc != null ? mc.getAllDialogs() : null;
        if (dialogsList != null) {
            for (int i = 0; i < dialogsList.size(); i++) {
                TLRPC.Dialog d = dialogsList.get(i);
                if (d != null && d.unread_count > 0 && d.folder_id == 0) {
                    unreadChats++;
                    unreadMsgs += d.unread_count;
                }
            }
        }
        sb.append(fa
                ? ("، " + unreadChats + " گفتگوی خوانده‌نشده و مجموعاً " + unreadMsgs + " پیام")
                : (", " + unreadChats + " unread chats, " + unreadMsgs + " messages"));

        if (SaragramConfig.isAnyGhostActive()) {
            sb.append(fa ? "، حالت روح روشن" : ", ghost mode on");
        }
        if (SaragramConfig.isScheduledDndEnabled()) {
            sb.append(fa ? "، مزاحم نشوید زمان‌بندی‌شده فعال" : ", scheduled DND active");
        }
        String text = fa ? SaragramStrings.toPersianDigits(sb.toString()) : sb.toString();
        SaragramAccessibility.announce(text);
        if (fragment != null) {
            BulletinFactory.of(fragment).createSimpleBulletin(R.raw.info, text).show();
        }
    }

    /**
     * Launches Android Speech-to-Text recognizer for direct voice search.
     */
    public static void launchVoiceSearch(BaseFragment fragment) {
        if (fragment == null || fragment.getParentActivity() == null) return;
        try {
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, SaragramStrings.isPersian() ? "fa-IR" : Locale.getDefault().toLanguageTag());
            intent.putExtra(RecognizerIntent.EXTRA_PROMPT, SaragramStrings.get("a11y_voice_search"));
            fragment.startActivityForResult(intent, REQ_VOICE_SEARCH);
        } catch (Throwable e) {
            BulletinFactory.of(fragment).createErrorBulletin(
                    SaragramStrings.isPersian() ? "جستجوی صوتی روی این دستگاه نصب نیست." : "Voice search service not available."
            ).show();
        }
    }

    public static String extractVoiceSearchQuery(Intent data) {
        if (data == null) return null;
        ArrayList<String> results = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
        if (results != null && !results.isEmpty() && !TextUtils.isEmpty(results.get(0))) {
            return results.get(0).trim();
        }
        return null;
    }
}

package org.telegram.saragram;

import org.telegram.tlgen.*;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.media.MediaMetadataRetriever;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.text.InputType;
import android.text.TextUtils;
import android.util.Base64;
import android.view.KeyEvent;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ChatActivity;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Saragram v3.0.0 Next-Gen Accessibility Suite (Features #1 - #10):
 *  #1  AI Image & Video Frame Captioning (User's own Gemini API key + OCR fallback)
 *  #2  Voice AI Digest (3-line summary + key points, user's Gemini key + offline fallback)
 *  #3  Continuous Channel Reader with TTS & per-channel bookmarking
 *  #4  Per-Chat Playback Speed & Equalizer Profile
 *  #5  Structural Code, Table & Markdown (.md) Screen-Reader Formatter
 *  #6  Hardware & Bluetooth Keyboard Shortcuts (Alt+1/2/R/P/7/8/9, Ctrl+F)
 *  #7  Smart Persian Bank Receipt & Shaparak Invoice Parser (spoken Persian amounts, no commas)
 *  #8  Spatial Stereo Audio Cues (Left=Incoming, Right=Outgoing, Center=Mention/Proxy)
 *  #9  Inline Bot Multi-Column Grid Scanner (Row/Column readout + quick pagination)
 *  #10 Daily Audio Briefing of unread messages
 */
public final class SaragramA11yV3Engine {

    public static final int CUE_INCOMING_LEFT = 1;
    public static final int CUE_OUTGOING_RIGHT = 2;
    public static final int CUE_MENTION_CENTER = 3;
    public static final int CUE_PROXY_OK = 4;
    public static final int CUE_PROXY_DROP = 5;

    private static volatile TextToSpeech readerTts;
    private static volatile boolean readerActive = false;
    private static volatile int readerIndex = 0;
    private static final ArrayList<String> readerQueue = new ArrayList<>();
    private static final ArrayList<Integer> readerMsgIds = new ArrayList<>();
    private static volatile long readerDialogId = 0L;

    private SaragramA11yV3Engine() {
    }

    // -------------------------------------------------------------------------
    // User Gemini API Key Dialog (Strictly user-provided key, stored locally)
    // -------------------------------------------------------------------------

    public static void showUserGeminiKeyDialog(Activity activity, BaseFragment fragment) {
        if (!SaragramUi.isActivityUsable(activity)) return;
        boolean fa = SaragramStrings.isPersian();
        LinearLayout box = SaragramUi.createDialogContainer(activity);
        EditText keyInput = SaragramUi.addLabeledInput(
                box,
                activity,
                fa ? "کلید شخصی Gemini API (فقط روی گوشی شما ذخیره می‌شود):" : "Personal Gemini API Key (stored locally on your device):",
                "AIza...",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
                false
        );
        String cur = SaragramV3Config.getUserGeminiApiKey();
        if (!TextUtils.isEmpty(cur)) {
            keyInput.setText(cur);
            keyInput.setSelection(cur.length());
        }
        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle(fa ? "تنظیم کلید هوش مصنوعی شخصی (Gemini)" : "Personal Gemini AI Key");
        b.setMessage(fa
                ? "قابلیت‌های توصیف هوشمند عکس، خلاصه‌ساز ویس، دستیار نگارش و خلاصه گروه با کلید رایگان شخصی شما از Google AI Studio کار می‌کنند. بدون کلید نیز حالت آفلاین و OCR رایگان فعال است."
                : "AI Vision, Voice Digest, AI Composer, and Group Summary use your personal free Google AI Studio key. Offline/OCR fallbacks work without a key.");
        b.setView(box);
        b.setPositiveButton(SaragramStrings.get("ok"), (d, w) -> {
            String v = keyInput.getText() != null ? keyInput.getText().toString().trim() : "";
            SaragramV3Config.setUserGeminiApiKey(v);
            String msg = TextUtils.isEmpty(v)
                    ? (fa ? "کلید شخصی پاک شد (حالت آفلاین فعال)." : "Personal key cleared (offline fallback active).")
                    : (fa ? "کلید شخصی Gemini ذخیره شد." : "Personal Gemini API key saved.");
            SaragramUi.showBulletinSafe(fragment, R.raw.contact_check, msg);
            SaragramAccessibility.announce(msg);
        });
        b.setNegativeButton(SaragramStrings.get("cancel"), null);
        SaragramUi.showDialogSafe(activity, fragment, b);
    }

    public static String callUserGeminiText(String prompt) {
        String apiKey = SaragramV3Config.getUserGeminiApiKey();
        if (TextUtils.isEmpty(apiKey) || TextUtils.isEmpty(prompt)) {
            return null;
        }
        HttpURLConnection conn = null;
        try {
            URL url = new URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key="
                    + android.net.Uri.encode(apiKey));
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(12000);
            conn.setReadTimeout(25000);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");

            JSONObject part = new JSONObject().put("text", prompt);
            JSONObject content = new JSONObject().put("parts", new JSONArray().put(part));
            JSONObject root = new JSONObject().put("contents", new JSONArray().put(content));

            try (OutputStream os = conn.getOutputStream()) {
                os.write(root.toString().getBytes(StandardCharsets.UTF_8));
            }
            if (conn.getResponseCode() < 200 || conn.getResponseCode() >= 300) {
                return null;
            }
            String body = readStream(conn.getInputStream());
            return extractGeminiText(body);
        } catch (Throwable ignore) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    public static String callUserGeminiVision(byte[] jpegBytes, String prompt) {
        String apiKey = SaragramV3Config.getUserGeminiApiKey();
        if (TextUtils.isEmpty(apiKey) || jpegBytes == null || jpegBytes.length == 0) {
            return null;
        }
        HttpURLConnection conn = null;
        try {
            URL url = new URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key="
                    + android.net.Uri.encode(apiKey));
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(30000);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");

            JSONObject inlineData = new JSONObject()
                    .put("mime_type", "image/jpeg")
                    .put("data", Base64.encodeToString(jpegBytes, Base64.NO_WRAP));
            JSONArray parts = new JSONArray()
                    .put(new JSONObject().put("text", prompt))
                    .put(new JSONObject().put("inline_data", inlineData));
            JSONObject root = new JSONObject().put("contents", new JSONArray().put(new JSONObject().put("parts", parts)));

            try (OutputStream os = conn.getOutputStream()) {
                os.write(root.toString().getBytes(StandardCharsets.UTF_8));
            }
            if (conn.getResponseCode() < 200 || conn.getResponseCode() >= 300) {
                return null;
            }
            String body = readStream(conn.getInputStream());
            return extractGeminiText(body);
        } catch (Throwable ignore) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static String extractGeminiText(String jsonBody) {
        try {
            JSONObject obj = new JSONObject(jsonBody);
            JSONArray cands = obj.optJSONArray("candidates");
            if (cands == null || cands.length() == 0) return null;
            JSONObject content = cands.getJSONObject(0).optJSONObject("content");
            if (content == null) return null;
            JSONArray parts = content.optJSONArray("parts");
            if (parts == null || parts.length() == 0) return null;
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < parts.length(); i++) {
                String t = parts.getJSONObject(i).optString("text", "");
                if (!TextUtils.isEmpty(t)) sb.append(t);
            }
            return sb.toString().trim();
        } catch (Throwable ignore) {
            return null;
        }
    }

    private static String readStream(InputStream in) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
        return out.toString("UTF-8");
    }

    private static byte[] extractCompactJpeg(File file, boolean isVideo) {
        if (file == null || !file.exists()) return null;
        Bitmap bmp = null;
        try {
            if (isVideo) {
                MediaMetadataRetriever mmr = new MediaMetadataRetriever();
                try {
                    mmr.setDataSource(file.getAbsolutePath());
                    bmp = mmr.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
                    if (bmp == null) bmp = mmr.getFrameAtTime(0);
                } finally {
                    try { mmr.release(); } catch (Throwable ignore) {}
                }
            } else {
                BitmapFactory.Options opts = new BitmapFactory.Options();
                opts.inJustDecodeBounds = true;
                BitmapFactory.decodeFile(file.getAbsolutePath(), opts);
                int maxSide = Math.max(opts.outWidth, opts.outHeight);
                int sample = 1;
                while (maxSide / sample > 1024) sample *= 2;
                BitmapFactory.Options dec = new BitmapFactory.Options();
                dec.inSampleSize = sample;
                bmp = BitmapFactory.decodeFile(file.getAbsolutePath(), dec);
            }
            if (bmp == null) return null;
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            bmp.compress(Bitmap.CompressFormat.JPEG, 78, baos);
            return baos.toByteArray();
        } catch (Throwable ignore) {
            return null;
        } finally {
            if (bmp != null) {
                try { bmp.recycle(); } catch (Throwable ignore) {}
            }
        }
    }

    // -------------------------------------------------------------------------
    // #1 AI Image & Video Captioning (User Gemini Key + OCR Fallback)
    // -------------------------------------------------------------------------

    public static void describeMediaWithAi(Activity activity, BaseFragment fragment, int account, MessageObject msg) {
        if (!SaragramUi.isActivityUsable(activity) || msg == null || msg.messageOwner == null) return;
        boolean fa = SaragramStrings.isPersian();
        File file = FileLoader.getInstance(account).getPathToMessage(msg.messageOwner);
        if (file == null || !file.exists()) {
            SaragramUi.showErrorBulletinSafe(fragment, fa ? "ابتدا عکس یا ویدیو را دانلود کنید." : "Please download the media first.");
            return;
        }
        if (!SaragramV3Config.hasUserGeminiApiKey()) {
            AlertDialog.Builder b = new AlertDialog.Builder(activity);
            b.setTitle(fa ? "توصیف هوشمند عکس و ویدیو" : "AI Media Description");
            b.setMessage(fa
                    ? "برای توصیف کامل محتوای تصویر، کلید شخصی Gemini خود را در تنظیمات وارد کنید. آیا الان کلید را وارد می‌کنید یا فقط متن داخل عکس (OCR رایگان) خوانده شود؟"
                    : "Enter your personal Gemini API key for full visual description, or run free text OCR instead.");
            b.setPositiveButton(fa ? "ثبت کلید Gemini" : "Set Gemini Key", (d, w) -> showUserGeminiKeyDialog(activity, fragment));
            b.setNeutralButton(fa ? "خوانش متن (OCR رایگان)" : "Free Text OCR", (d, w) -> SaragramA11yHelper.readImageTextOrDescribe(activity, fragment, msg, account));
            b.setNegativeButton(SaragramStrings.get("cancel"), null);
            SaragramUi.showDialogSafe(activity, fragment, b);
            return;
        }

        boolean isVideo = msg.isVideo() || msg.isRoundVideo() || msg.isGif();
        AlertDialog spin = new AlertDialog(activity, AlertDialog.ALERT_TYPE_SPINNER);
        spin.setMessage(fa ? "در حال تحلیل هوشمند تصویر..." : "Analyzing media...");
        try { spin.show(); } catch (Throwable ignore) {}

        Utilities.globalQueue.postRunnable(() -> {
            byte[] jpeg = extractCompactJpeg(file, isVideo);
            String prompt = fa
                    ? "این تصویر را برای یک کاربر نابینا به فارسی روان، دقیق و ساختاریافته توصیف کن. افراد، اشیا، فضا، رنگ‌های کلیدی و تمام متن‌های داخل تصویر را بگو."
                    : "Describe this image clearly and concisely for a blind screen-reader user, including scene, people, key visual details, and any visible text.";
            String answer = jpeg != null ? callUserGeminiVision(jpeg, prompt) : null;
            AndroidUtilities.runOnUIThread(() -> {
                try { spin.dismiss(); } catch (Throwable ignore) {}
                if (TextUtils.isEmpty(answer)) {
                    SaragramUi.showErrorBulletinSafe(fragment, fa ? "تحلیل تصویر ناموفق بود. کلید Gemini یا اینترنت را بررسی کنید." : "AI description failed. Check your Gemini key or network.");
                    return;
                }
                SaragramAccessibility.announce(answer);
                showReadableResultDialog(activity, fragment, fa ? "توصیف هوشمند تصویر" : "AI Image Description", answer);
            });
        });
    }

    // -------------------------------------------------------------------------
    // #2 Voice AI Digest (3-line Summary + Key Bullets)
    // -------------------------------------------------------------------------

    public static void summarizeVoiceWithAi(Activity activity, BaseFragment fragment, int account, MessageObject msg) {
        if (!SaragramUi.isActivityUsable(activity) || msg == null || msg.messageOwner == null) return;
        boolean fa = SaragramStrings.isPersian();
        String transcript = !TextUtils.isEmpty(msg.messageOwner.voiceTranscription)
                ? msg.messageOwner.voiceTranscription
                : (msg.caption != null ? msg.caption.toString() : "");
        if (TextUtils.isEmpty(transcript)) {
            SaragramUi.showBulletinSafe(fragment, R.raw.info, fa
                    ? "ابتدا تبدیل ویس به متن (تایپ صوتی/ترنسکرایب) را روی این ویس بزنید تا خلاصه‌سازی انجام شود."
                    : "Transcribe this voice note first to generate an AI digest.");
            return;
        }
        AlertDialog spin = new AlertDialog(activity, AlertDialog.ALERT_TYPE_SPINNER);
        spin.setMessage(fa ? "در حال خلاصه‌سازی ویس..." : "Summarizing voice note...");
        try { spin.show(); } catch (Throwable ignore) {}

        Utilities.globalQueue.postRunnable(() -> {
            String res = null;
            if (SaragramV3Config.hasUserGeminiApiKey()) {
                String prompt = fa
                        ? "متن این پیام صوتی را در ۳ نکته کوتاه، شفاف و کاربردی به فارسی خلاصه کن:\n\n" + transcript
                        : "Summarize this voice transcript into 3 concise bullet points:\n\n" + transcript;
                res = callUserGeminiText(prompt);
            }
            if (TextUtils.isEmpty(res)) {
                res = buildOfflineExtractiveSummary(transcript, 3);
            }
            final String out = res;
            AndroidUtilities.runOnUIThread(() -> {
                try { spin.dismiss(); } catch (Throwable ignore) {}
                SaragramAccessibility.announce(out);
                showReadableResultDialog(activity, fragment, fa ? "خلاصه هوشمند ویس" : "Voice AI Digest", out);
            });
        });
    }

    public static String buildOfflineExtractiveSummary(String text, int maxSentences) {
        if (TextUtils.isEmpty(text)) return "";
        String[] parts = text.replace("\r", "").split("(?<=[.!?؟\\n])\\s+");
        StringBuilder sb = new StringBuilder();
        int count = 0;
        for (String p : parts) {
            String s = p.trim();
            if (s.length() < 12) continue;
            if (sb.length() > 0) sb.append("\n");
            sb.append("- ").append(s);
            count++;
            if (count >= maxSentences) break;
        }
        return sb.length() > 0 ? sb.toString() : text.substring(0, Math.min(text.length(), 240));
    }

    // -------------------------------------------------------------------------
    // #3 Continuous Channel Reader with TTS & Per-Channel Last Position
    // -------------------------------------------------------------------------

    public static void startContinuousChannelReader(Activity activity, BaseFragment fragment, long dialogId, List<MessageObject> messages, int startMsgId) {
        if (!SaragramUi.isActivityUsable(activity) || messages == null || messages.isEmpty()) return;
        boolean fa = SaragramStrings.isPersian();
        stopContinuousReader();

        ArrayList<MessageObject> chronological = new ArrayList<>();
        for (int i = messages.size() - 1; i >= 0; i--) {
            MessageObject m = messages.get(i);
            if (m == null || m.messageOwner == null) continue;
            String body = extractReadableMessageBody(m);
            if (!TextUtils.isEmpty(body)) {
                chronological.add(m);
            }
        }
        if (chronological.isEmpty()) {
            SaragramUi.showBulletinSafe(fragment, R.raw.info, fa ? "پست متنی برای خواندن پیوسته پیدا نشد." : "No readable text posts found.");
            return;
        }
        int savedStart = startMsgId > 0 ? startMsgId : SaragramV3Config.getReaderLastMsgId(dialogId);
        int startIdx = 0;
        if (savedStart > 0) {
            for (int i = 0; i < chronological.size(); i++) {
                if (chronological.get(i).getId() >= savedStart) {
                    startIdx = i;
                    break;
                }
            }
        }
        readerQueue.clear();
        readerMsgIds.clear();
        for (MessageObject m : chronological) {
            readerQueue.add(extractReadableMessageBody(m));
            readerMsgIds.add(m.getId());
        }
        readerDialogId = dialogId;
        readerIndex = startIdx;
        readerActive = true;

        Context appCtx = activity.getApplicationContext();
        readerTts = new TextToSpeech(appCtx, status -> {
            if (status == TextToSpeech.SUCCESS && readerTts != null) {
                Locale loc = fa ? new Locale("fa", "IR") : Locale.US;
                int res = readerTts.setLanguage(loc);
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    readerTts.setLanguage(Locale.getDefault());
                }
                float sp = SaragramV3Config.getPerChatSpeed(dialogId);
                if (sp >= 0.5f && sp <= 3.0f) {
                    readerTts.setSpeechRate(sp);
                }
                readerTts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                    @Override public void onStart(String utteranceId) {}
                    @Override public void onError(String utteranceId) {}
                    @Override
                    public void onDone(String utteranceId) {
                        if (!readerActive) return;
                        readerIndex++;
                        if (readerIndex < readerQueue.size()) {
                            speakCurrentReaderItem();
                        } else {
                            stopContinuousReader();
                        }
                    }
                });
                speakCurrentReaderItem();
            }
        });

        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle(fa ? "حالت مطالعه پیوسته کانال" : "Continuous Channel Reader");
        b.setMessage(fa
                ? ("تعداد پست‌های صف خوانش: " + readerQueue.size() + " پست.\nآخرین پست خوانده‌شده خودکار ذخیره می‌شود.")
                : ("Reading " + readerQueue.size() + " posts continuously. Position is saved automatically."));
        b.setPositiveButton(fa ? "پست بعدی" : "Next Post", (d, w) -> {
            if (readerIndex + 1 < readerQueue.size()) {
                readerIndex++;
                speakCurrentReaderItem();
            }
        });
        b.setNeutralButton(fa ? "پست قبلی" : "Previous Post", (d, w) -> {
            if (readerIndex > 0) {
                readerIndex--;
                speakCurrentReaderItem();
            }
        });
        b.setNegativeButton(fa ? "توقف خوانش" : "Stop", (d, w) -> stopContinuousReader());
        SaragramUi.showDialogSafe(activity, fragment, b);
    }

    private static void speakCurrentReaderItem() {
        if (!readerActive || readerTts == null || readerIndex < 0 || readerIndex >= readerQueue.size()) return;
        if (readerDialogId != 0L && readerIndex < readerMsgIds.size()) {
            SaragramV3Config.setReaderLastMsgId(readerDialogId, readerMsgIds.get(readerIndex));
        }
        String chunk = readerQueue.get(readerIndex);
        if (chunk.length() > 3500) chunk = chunk.substring(0, 3500);
        readerTts.speak(chunk, TextToSpeech.QUEUE_FLUSH, null, "sg_read_" + readerIndex);
    }

    public static void stopContinuousReader() {
        readerActive = false;
        if (readerTts != null) {
            try {
                readerTts.stop();
                readerTts.shutdown();
            } catch (Throwable ignore) {
            }
            readerTts = null;
        }
    }

    private static String extractReadableMessageBody(MessageObject m) {
        if (m == null || m.messageOwner == null) return "";
        String raw = !TextUtils.isEmpty(m.messageOwner.message)
                ? m.messageOwner.message
                : (m.caption != null ? m.caption.toString() : "");
        if (TextUtils.isEmpty(raw)) return "";
        return SaragramV3Config.isMarkdownCodeA11yEnabled() ? formatAccessibleMarkdownAndCode(raw) : raw;
    }

    // -------------------------------------------------------------------------
    // #4 Per-Chat Playback Speed & Equalizer Profile
    // -------------------------------------------------------------------------

    public static void showPerChatAudioProfileDialog(Activity activity, BaseFragment fragment, long dialogId) {
        if (!SaragramUi.isActivityUsable(activity) || dialogId == 0L) return;
        boolean fa = SaragramStrings.isPersian();
        final float[] speeds = {0f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f, 2.5f};
        final CharSequence[] labels = new CharSequence[speeds.length];
        float cur = SaragramV3Config.getPerChatSpeed(dialogId);
        for (int i = 0; i < speeds.length; i++) {
            String base = speeds[i] == 0f
                    ? (fa ? "پیش‌فرض برنامه" : "App Default")
                    : String.format(Locale.US, "%.2fx", speeds[i]);
            labels[i] = (Math.abs(cur - speeds[i]) < 0.05f ? "* " : "") + base;
        }
        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle(fa ? "پروفایل سرعت و اکولایزر این گفتگو" : "Per-Chat Speed & EQ Profile");
        b.setItems(labels, (d, which) -> {
            if (which >= 0 && which < speeds.length) {
                SaragramV3Config.setPerChatSpeed(dialogId, speeds[which]);
                SaragramV3Config.setPerChatAudioProfileEnabled(true);
                applyPerChatAudioProfile(dialogId);
                String msg = fa ? ("سرعت اختصاصی این گفتگو تنظیم شد: " + labels[which]) : ("Chat speed saved: " + labels[which]);
                SaragramUi.showBulletinSafe(fragment, R.raw.contact_check, msg);
                SaragramAccessibility.announce(msg);
            }
        });
        b.setNegativeButton(SaragramStrings.get("cancel"), null);
        SaragramUi.showDialogSafe(activity, fragment, b);
    }

    public static void applyPerChatAudioProfile(long dialogId) {
        if (!SaragramV3Config.isPerChatAudioProfileEnabled() || dialogId == 0L) return;
        float speed = SaragramV3Config.getPerChatSpeed(dialogId);
        if (speed >= 0.5f && speed <= 3.0f) {
            try {
                MediaController.getInstance().setPlaybackSpeed(false, speed);
            } catch (Throwable ignore) {
            }
        }
        int eq = SaragramV3Config.getPerChatEqPreset(dialogId);
        if (eq >= 0) {
            SaragramConfig.setEqualizerPreset(eq);
        }
    }

    // -------------------------------------------------------------------------
    // #5 Structural Code, Table & Markdown Reader
    // -------------------------------------------------------------------------

    private static final Pattern CODE_FENCE_RE = Pattern.compile("```([a-zA-Z0-9_+#.-]*)\\s*\\n([\\s\\S]*?)```");

    public static String formatAccessibleMarkdownAndCode(String raw) {
        if (TextUtils.isEmpty(raw)) return "";
        boolean fa = SaragramStrings.isPersian();
        Matcher m = CODE_FENCE_RE.matcher(raw);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            String lang = m.group(1) != null ? m.group(1).trim() : "";
            String code = m.group(2) != null ? m.group(2).trim() : "";
            int lineCount = code.isEmpty() ? 0 : code.split("\\n").length;
            String header = fa
                    ? ("\nبلوک کد" + (lang.isEmpty() ? "" : " به زبان " + lang) + "، " + lineCount + " خط:\n")
                    : ("\nCode block" + (lang.isEmpty() ? "" : " in " + lang) + ", " + lineCount + " lines:\n");
            String footer = fa ? "\nپایان بلوک کد.\n" : "\nEnd of code block.\n";
            m.appendReplacement(sb, Matcher.quoteReplacement(header + code + footer));
        }
        m.appendTail(sb);

        String[] lines = sb.toString().split("\\n");
        StringBuilder out = new StringBuilder();
        int tableRow = 0;
        for (String ln : lines) {
            String tr = ln.trim();
            if (tr.matches("^\\|[-:\\s|]+\\|$")) {
                continue;
            }
            if (tr.startsWith("|") && tr.endsWith("|") && tr.length() > 2) {
                tableRow++;
                String[] cells = tr.substring(1, tr.length() - 1).split("\\|");
                out.append(fa ? "ردیف " + tableRow + " جدول: " : "Table row " + tableRow + ": ");
                for (int c = 0; c < cells.length; c++) {
                    if (c > 0) out.append(fa ? "، " : ", ");
                    out.append(cells[c].trim());
                }
                out.append("\n");
            } else {
                tableRow = 0;
                if (tr.startsWith("### ")) out.append(fa ? "زیرتیتر: " : "Subheading: ").append(tr.substring(4)).append("\n");
                else if (tr.startsWith("## ")) out.append(fa ? "تیتر: " : "Heading: ").append(tr.substring(3)).append("\n");
                else if (tr.startsWith("# ")) out.append(fa ? "سرتیتر اصلی: " : "Main heading: ").append(tr.substring(2)).append("\n");
                else out.append(ln).append("\n");
            }
        }
        return out.toString().trim();
    }

    // -------------------------------------------------------------------------
    // #6 Hardware & Bluetooth Keyboard Shortcuts
    // -------------------------------------------------------------------------

    public interface HardwareShortcutCallbacks {
        void onFocusChatsList();
        void onFocusMessages();
        void onToggleVoiceRecord();
        void onToggleAudioPlayback();
        void onOpenSearch();
        void onOpenReactionSearch();
        void onJumpNextUnread();
    }

    public static boolean handleHardwareKeyEvent(KeyEvent event, HardwareShortcutCallbacks cb) {
        if (!SaragramV3Config.isHardwareKeyboardShortcutsEnabled() || event == null || cb == null) {
            return false;
        }
        if (event.getAction() != KeyEvent.ACTION_DOWN) {
            return false;
        }
        int code = event.getKeyCode();
        if (event.isCtrlPressed() && code == KeyEvent.KEYCODE_F) {
            cb.onOpenSearch();
            return true;
        }
        if (event.isAltPressed()) {
            switch (code) {
                case KeyEvent.KEYCODE_1:
                    cb.onFocusChatsList();
                    return true;
                case KeyEvent.KEYCODE_2:
                    cb.onFocusMessages();
                    return true;
                case KeyEvent.KEYCODE_R:
                    cb.onToggleVoiceRecord();
                    return true;
                case KeyEvent.KEYCODE_P:
                    cb.onToggleAudioPlayback();
                    return true;
                case KeyEvent.KEYCODE_7:
                    cb.onJumpNextUnread();
                    return true;
                case KeyEvent.KEYCODE_9:
                    cb.onOpenReactionSearch();
                    return true;
            }
        }
        return false;
    }

    // -------------------------------------------------------------------------
    // #7 Smart Persian Bank Receipt & Shaparak Invoice Parser
    // -------------------------------------------------------------------------

    public static void parseAndAnnounceReceipt(Activity activity, BaseFragment fragment, int account, MessageObject msg) {
        if (!SaragramUi.isActivityUsable(activity) || msg == null || msg.messageOwner == null) return;
        boolean fa = SaragramStrings.isPersian();
        String existingText = !TextUtils.isEmpty(msg.messageOwner.message)
                ? msg.messageOwner.message
                : (msg.caption != null ? msg.caption.toString() : "");

        File file = FileLoader.getInstance(account).getPathToMessage(msg.messageOwner);
        if (file == null || !file.exists()) {
            if (!TextUtils.isEmpty(existingText)) {
                String parsed = formatReceiptTextForSpeech(existingText);
                SaragramAccessibility.announce(parsed);
                showReadableResultDialog(activity, fragment, fa ? "تحلیل رسید بانکی" : "Bank Receipt Summary", parsed);
            } else {
                SaragramUi.showErrorBulletinSafe(fragment, fa ? "ابتدا عکس رسید را دانلود کنید." : "Download the receipt photo first.");
            }
            return;
        }

        AlertDialog spin = new AlertDialog(activity, AlertDialog.ALERT_TYPE_SPINNER);
        spin.setMessage(fa ? "در حال خوانش و تحلیل رسید بانکی..." : "Parsing bank receipt...");
        try { spin.show(); } catch (Throwable ignore) {}

        Utilities.globalQueue.postRunnable(() -> {
            String result = null;
            byte[] jpeg = extractCompactJpeg(file, false);
            if (jpeg != null && SaragramV3Config.hasUserGeminiApiKey()) {
                String prompt = "اطلاعات این رسید بانکی ایرانی را دقیق استخراج کن: وضعیت تراکنش، مبلغ به حروف فارسی (تومان و ریال)، نام بانک، شماره پیگیری، مبدا، مقصد و تاریخ/ساعت. مختصر و مناسب صفحه‌خوان بنویس.";
                result = callUserGeminiVision(jpeg, prompt);
            }
            if (TextUtils.isEmpty(result) && jpeg != null) {
                // Free fallback via Cloudflare OCR endpoint + local Persian Shaparak parser
                String ocrText = fetchCloudOcr(jpeg);
                if (!TextUtils.isEmpty(ocrText)) {
                    result = formatReceiptTextForSpeech(ocrText);
                }
            }
            final String finalText = result;
            AndroidUtilities.runOnUIThread(() -> {
                try { spin.dismiss(); } catch (Throwable ignore) {}
                if (TextUtils.isEmpty(finalText)) {
                    SaragramUi.showErrorBulletinSafe(fragment, fa ? "خواندن رسید ممکن نشد." : "Could not parse receipt.");
                    return;
                }
                SaragramAccessibility.announce(finalText);
                showReadableResultDialog(activity, fragment, fa ? "خلاصه صوتی رسید بانکی" : "Bank Receipt Summary", finalText);
            });
        });
    }

    private static String fetchCloudOcr(byte[] jpeg) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(SaragramPanelClient.getActiveBaseUrl() + "/api/v1/ocr");
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(20000);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            JSONObject body = new JSONObject()
                    .put("lang", "fa")
                    .put("image_b64", Base64.encodeToString(jpeg, Base64.NO_WRAP));
            try (OutputStream os = conn.getOutputStream()) {
                os.write(body.toString().getBytes(StandardCharsets.UTF_8));
            }
            if (conn.getResponseCode() != 200) return null;
            JSONObject resp = new JSONObject(readStream(conn.getInputStream()));
            return resp.optBoolean("ok") ? resp.optString("text", "") : null;
        } catch (Throwable ignore) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    public static String formatReceiptTextForSpeech(String raw) {
        String ascii = toAsciiDigits(raw == null ? "" : raw);
        StringBuilder sb = new StringBuilder();
        sb.append("خلاصه رسید بانکی:\n");

        Matcher mAmt = Pattern.compile("(\\d{1,3}(?:[,٬،]\\d{3})+|\\d{4,11})\\s*(ریال|تومان|ريال)").matcher(ascii);
        if (mAmt.find()) {
            String digits = mAmt.group(1).replaceAll("[^0-9]", "");
            String unit = mAmt.group(2);
            try {
                long val = Long.parseLong(digits);
                boolean isRial = unit.contains("ریال") || unit.contains("ريال");
                long toman = isRial && val >= 10 ? val / 10 : val;
                sb.append("مبلغ: ").append(numberToPersianWords(toman)).append(" تومان");
                if (isRial) sb.append(" (معادل ").append(numberToPersianWords(val)).append(" ریال)");
                sb.append("\n");
            } catch (Throwable ignore) {
            }
        }
        Matcher mTrack = Pattern.compile("(?:پیگیری|ارجاع|مرجع)[^0-9]{0,12}(\\d{5,16})").matcher(ascii);
        if (mTrack.find()) {
            sb.append("شماره پیگیری: ").append(mTrack.group(1)).append("\n");
        }
        Matcher mDate = Pattern.compile("(14\\d{2}/\\d{1,2}/\\d{1,2})").matcher(ascii);
        if (mDate.find()) {
            sb.append("تاریخ: ").append(mDate.group(1)).append("\n");
        }
        Matcher mTime = Pattern.compile("(\\d{1,2}:\\d{2}(?::\\d{2})?)").matcher(ascii);
        if (mTime.find()) {
            sb.append("ساعت: ").append(mTime.group(1)).append("\n");
        }
        sb.append("\nمتن کامل:\n").append(raw == null ? "" : raw.trim());
        return sb.toString();
    }

    public static String toAsciiDigits(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '۰' && c <= '۹') sb.append((char) ('0' + (c - '۰')));
            else if (c >= '٠' && c <= '٩') sb.append((char) ('0' + (c - '٠')));
            else sb.append(c);
        }
        return sb.toString();
    }

    public static String numberToPersianWords(long n) {
        if (n == 0) return "صفر";
        if (n < 0) return "منفی " + numberToPersianWords(-n);
        String[] units = {"", "یک", "دو", "سه", "چهار", "پنج", "شش", "هفت", "هشت", "نه",
                "ده", "یازده", "دوازده", "سیزده", "چهارده", "پانزده", "شانزده", "هفده", "هجده", "نوزده"};
        String[] tens = {"", "", "بیست", "سی", "چهل", "پنجاه", "شصت", "هفتاد", "هشتاد", "نود"};
        String[] hundreds = {"", "صد", "دویست", "سیصد", "چهارصد", "پانصد", "ششصد", "هفتصد", "هشتصد", "نهصد"};
        String[] scales = {"", "هزار", "میلیون", "میلیارد", "تریلیون"};

        ArrayList<String> parts = new ArrayList<>();
        int scaleIdx = 0;
        while (n > 0 && scaleIdx < scales.length) {
            int grp = (int) (n % 1000);
            if (grp > 0) {
                ArrayList<String> g = new ArrayList<>();
                int h = grp / 100;
                int rem = grp % 100;
                if (h > 0) g.add(hundreds[h]);
                if (rem >= 20) {
                    g.add(tens[rem / 10]);
                    if (rem % 10 > 0) g.add(units[rem % 10]);
                } else if (rem > 0) {
                    g.add(units[rem]);
                }
                String joined = TextUtils.join(" و ", g);
                if (scaleIdx > 0) {
                    joined = (grp == 1 && scaleIdx == 1) ? scales[scaleIdx] : (joined + " " + scales[scaleIdx]);
                }
                parts.add(0, joined);
            }
            n /= 1000;
            scaleIdx++;
        }
        return TextUtils.join(" و ", parts);
    }

    // -------------------------------------------------------------------------
    // #8 Spatial Stereo Audio Cues (Left / Right / Center Panning)
    // -------------------------------------------------------------------------

    public static void playSpatialCue(int cueType) {
        if (!SaragramV3Config.isSpatialAudioCuesEnabled()) return;
        Utilities.globalQueue.postRunnable(() -> {
            AudioTrack track = null;
            try {
                final int sr = 24000;
                final int durMs = cueType == CUE_MENTION_CENTER ? 140 : 95;
                final int samples = sr * durMs / 1000;
                short[] pcm = new short[samples * 2];
                double freq;
                float panL;
                float panR;
                switch (cueType) {
                    case CUE_INCOMING_LEFT:
                        freq = 660.0; panL = 0.92f; panR = 0.12f; break;
                    case CUE_OUTGOING_RIGHT:
                        freq = 820.0; panL = 0.12f; panR = 0.92f; break;
                    case CUE_MENTION_CENTER:
                        freq = 980.0; panL = 0.78f; panR = 0.78f; break;
                    case CUE_PROXY_OK:
                        freq = 880.0; panL = 0.65f; panR = 0.65f; break;
                    default:
                        freq = 340.0; panL = 0.65f; panR = 0.65f; break;
                }
                for (int i = 0; i < samples; i++) {
                    double env = Math.sin(Math.PI * i / samples);
                    double s = Math.sin(2.0 * Math.PI * freq * i / sr) * env * 12000.0;
                    pcm[i * 2] = (short) (s * panL);
                    pcm[i * 2 + 1] = (short) (s * panR);
                }
                track = new AudioTrack.Builder()
                        .setAudioAttributes(new AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build())
                        .setAudioFormat(new AudioFormat.Builder()
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setSampleRate(sr)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                                .build())
                        .setBufferSizeInBytes(pcm.length * 2)
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .build();
                track.write(pcm, 0, pcm.length);
                track.play();
                Thread.sleep(durMs + 40);
            } catch (Throwable ignore) {
            } finally {
                if (track != null) {
                    try { track.release(); } catch (Throwable ignore) {}
                }
            }
        });
    }

    // -------------------------------------------------------------------------
    // #9 Inline Bot Multi-Column Grid Scanner
    // -------------------------------------------------------------------------

    public interface InlineButtonTrigger {
        void onPressButton(org.telegram.tgnet.tl.TL_keyboard.KeyboardInlineButton button);
    }

    public static void showAccessibleBotGridDialog(Activity activity, BaseFragment fragment, MessageObject msg, InlineButtonTrigger trigger) {
        if (!SaragramUi.isActivityUsable(activity) || msg == null || msg.messageOwner == null) return;
        boolean fa = SaragramStrings.isPersian();
        if (!(msg.messageOwner.reply_markup instanceof TLRPC.TL_replyInlineMarkup)) {
            SaragramUi.showBulletinSafe(fragment, R.raw.info, fa ? "این پیام دکمه شیشه‌ای ندارد." : "This message has no inline buttons.");
            return;
        }
        TLRPC.TL_replyInlineMarkup markup = (TLRPC.TL_replyInlineMarkup) msg.messageOwner.reply_markup;
        final ArrayList<org.telegram.tgnet.tl.TL_keyboard.KeyboardInlineButton> flatBtns = new ArrayList<>();
        final ArrayList<CharSequence> labels = new ArrayList<>();
        for (int r = 0; r < markup.rows.size(); r++) {
            org.telegram.tgnet.tl.TL_keyboard.KeyboardInlineButtonRow row = markup.rows.get(r);
            if (row == null || row.buttons == null) continue;
            int cols = row.buttons.size();
            for (int c = 0; c < cols; c++) {
                org.telegram.tgnet.tl.TL_keyboard.KeyboardInlineButton btn = row.buttons.get(c);
                if (btn == null) continue;
                flatBtns.add(btn);
                String loc = fa
                        ? ("ردیف " + (r + 1) + "، ستون " + (c + 1) + " از " + cols + ": ")
                        : ("Row " + (r + 1) + ", Col " + (c + 1) + "/" + cols + ": ");
                labels.add(loc + (btn.text != null ? btn.text : ""));
            }
        }
        if (flatBtns.isEmpty()) return;
        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle(fa ? ("اسکنر دکمه‌های شیشه‌ای (" + flatBtns.size() + " دکمه)") : ("Inline Bot Grid (" + flatBtns.size() + ")"));
        b.setItems(labels.toArray(new CharSequence[0]), (d, which) -> {
            if (which >= 0 && which < flatBtns.size() && trigger != null) {
                trigger.onPressButton(flatBtns.get(which));
            }
        });
        b.setNegativeButton(SaragramStrings.get("cancel"), null);
        SaragramUi.showDialogSafe(activity, fragment, b);
    }

    // -------------------------------------------------------------------------
    // #10 Daily Audio Briefing of Unread Messages
    // -------------------------------------------------------------------------

    public static void playDailyAudioBriefing(Activity activity, BaseFragment fragment, int account) {
        if (!SaragramUi.isActivityUsable(activity)) return;
        boolean fa = SaragramStrings.isPersian();
        MessagesController mc = MessagesController.getInstance(account);
        if (mc == null) return;
        ArrayList<TLGen_Dialog> all = mc.getAllDialogs();
        StringBuilder script = new StringBuilder();
        int unreadChats = 0;
        int totalUnread = 0;
        if (all != null) {
            for (int i = 0; i < all.size() && unreadChats < 15; i++) {
                TLGen_Dialog d = all.get(i);
                if (d == null) continue;
                int cnt = SaragramGhostManager.getEffectiveUnreadCount(account, d);
                if (cnt <= 0) continue;
                unreadChats++;
                totalUnread += cnt;
                String name = resolveDialogTitle(mc, d.id);
                ArrayList<MessageObject> msgs = mc.dialogMessage.get(d.id);
                String preview = "";
                if (msgs != null && !msgs.isEmpty() && msgs.get(0) != null) {
                    MessageObject top = msgs.get(0);
                    preview = !TextUtils.isEmpty(top.messageOwner.message) ? top.messageOwner.message : (top.caption != null ? top.caption.toString() : "");
                    if (preview.length() > 140) preview = preview.substring(0, 140);
                }
                script.append(fa
                        ? (unreadChats + ". " + name + "، " + cnt + " پیام نخوانده. " + (preview.isEmpty() ? "" : "آخرین پیام: " + preview) + "\n")
                        : (unreadChats + ". " + name + ", " + cnt + " unread. " + preview + "\n"));
            }
        }
        if (unreadChats == 0) {
            String empty = fa ? "هیچ پیام نخوانده‌ای ندارید؛ همه چت‌ها خوانده شده‌اند." : "You have zero unread messages.";
            SaragramAccessibility.announce(empty);
            SaragramUi.showBulletinSafe(fragment, R.raw.contact_check, empty);
            return;
        }
        String header = fa
                ? ("خلاصه صوتی امروز ساراگرام: شما " + totalUnread + " پیام نخوانده در " + unreadChats + " گفتگو دارید.\n")
                : ("Daily Audio Briefing: " + totalUnread + " unread messages in " + unreadChats + " chats.\n");
        final String fullBrief = header + script;
        stopContinuousReader();
        readerQueue.clear();
        readerMsgIds.clear();
        readerQueue.add(fullBrief);
        readerIndex = 0;
        readerDialogId = 0L;
        readerActive = true;
        readerTts = new TextToSpeech(activity.getApplicationContext(), status -> {
            if (status == TextToSpeech.SUCCESS && readerTts != null) {
                readerTts.setLanguage(fa ? new Locale("fa", "IR") : Locale.US);
                speakCurrentReaderItem();
            }
        });
        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle(fa ? "پادکست خلاصه پیام‌های نخوانده" : "Daily Audio Briefing");
        b.setMessage(fullBrief);
        b.setPositiveButton(fa ? "توقف پخش صوتی" : "Stop Audio", (d, w) -> stopContinuousReader());
        b.setNegativeButton(SaragramStrings.get("ok"), (d, w) -> stopContinuousReader());
        SaragramUi.showDialogSafe(activity, fragment, b);
    }

    private static String resolveDialogTitle(MessagesController mc, long dialogId) {
        if (dialogId > 0) {
            TLGen_User u = mc.getUser(dialogId);
            if (u != null) {
                String n = ((u.first_name != null ? u.first_name : "") + " " + (u.last_name != null ? u.last_name : "")).trim();
                if (!n.isEmpty()) return n;
            }
        } else {
            TLGen_Chat c = mc.getChat(-dialogId);
            if (c != null && !TextUtils.isEmpty(c.title)) return c.title;
        }
        return String.valueOf(dialogId);
    }

    private static void showReadableResultDialog(Activity activity, BaseFragment fragment, String title, String body) {
        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle(title);
        b.setMessage(body);
        b.setPositiveButton(SaragramStrings.get("copy_action"), (d, w) -> {
            AndroidUtilities.addToClipboard(body);
            SaragramUi.showCopyBulletinSafe(fragment, SaragramStrings.get("profile_id_copied"));
        });
        b.setNegativeButton(SaragramStrings.get("ok"), null);
        SaragramUi.showDialogSafe(activity, fragment, b);
    }
}

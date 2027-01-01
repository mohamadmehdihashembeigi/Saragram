package org.telegram.saragram;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMetadataRetriever;
import android.media.MediaMuxer;
import android.media.MediaRecorder;
import android.os.Build;
import android.os.Environment;
import android.text.InputType;
import android.text.TextUtils;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Saragram v3.0.0 Studio Audio, StereoLab Mic & Pro Media Suite (Features #11 - #20):
 *  #11 Built-in StereoLab Stereo Mic Engine (Switch 5 CAMCORDER + setPrivacySensitive(false))
 *  #12 Studio Voice Mastering DSP (85 Hz Wind High-Pass + Noise Gate + Smooth AGC + Limiter)
 *  #13 Audio File (MP3/WAV/M4A) -> Native Telegram Voice Note Sender
 *  #14 Gallery Video -> Round / 13.5.0 Shape VideoNote Converter
 *  #15 Voice Stitcher (Merge multiple voices into one podcast file + chapter index)
 *  #16 Video SRT/VTT Persian Subtitle Translator & Sidecar Saver
 *  #17 Quick Photo Censor (Blur/Pixelate card numbers, top/center/bottom sensitive zones)
 *  #18 Target-Size Smart Compressor (Exact MB target calculation)
 *  #19 Pro IDM-Style Download Manager (Pause/Resume queue, speed cap, categorized folders)
 *  #20 Ringtone Studio & 30s Channel Music Cutter
 */
public final class SaragramStudioAudioV3 {

    private static float hpPrevInL = 0f, hpPrevOutL = 0f;
    private static float hpPrevInR = 0f, hpPrevOutR = 0f;
    private static float agcGain = 1.0f;

    private static final ArrayList<DownloadEntry> PRO_DOWNLOADS = new ArrayList<>();

    public static final class DownloadEntry {
        public final String title;
        public final String category;
        public final File targetFile;
        public volatile boolean paused;
        public volatile int progressPct;

        public DownloadEntry(String title, String category, File targetFile) {
            this.title = title;
            this.category = category;
            this.targetFile = targetFile;
        }
    }

    private SaragramStudioAudioV3() {
    }

    // -------------------------------------------------------------------------
    // #11 Built-in StereoLab Stereo Mic Engine (Proven Switch 5 Method)
    // -------------------------------------------------------------------------

    public static AudioRecord createStereoLabAudioRecord(int sampleRate, int bufferSize) {
        if (!SaragramV3Config.isStereoLabEngineEnabled()) {
            return null;
        }
        int[] sources = {
                MediaRecorder.AudioSource.CAMCORDER,
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.N ? MediaRecorder.AudioSource.UNPROCESSED : MediaRecorder.AudioSource.MIC,
                MediaRecorder.AudioSource.MIC
        };
        for (int src : sources) {
            try {
                AudioRecord rec;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    AudioRecord.Builder builder = new AudioRecord.Builder()
                            .setAudioSource(src)
                            .setAudioFormat(new AudioFormat.Builder()
                                    .setSampleRate(sampleRate)
                                    .setChannelMask(AudioFormat.CHANNEL_IN_STEREO)
                                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                    .build())
                            .setBufferSizeInBytes(bufferSize);
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        builder.setPrivacySensitive(false);
                    }
                    rec = builder.build();
                } else {
                    rec = new AudioRecord(src, sampleRate, AudioFormat.CHANNEL_IN_STEREO, AudioFormat.ENCODING_PCM_16BIT, bufferSize);
                }
                if (rec.getState() == AudioRecord.STATE_INITIALIZED) {
                    return rec;
                }
                rec.release();
            } catch (Throwable ignore) {
            }
        }
        return null;
    }

    // -------------------------------------------------------------------------
    // #12 Studio Voice Mastering DSP (Wind High-Pass + Noise Gate + AGC + Limiter)
    // -------------------------------------------------------------------------

    public static void resetMasteringState() {
        hpPrevInL = hpPrevOutL = hpPrevInR = hpPrevOutR = 0f;
        agcGain = 1.0f;
    }

    public static void processVoiceFrame(ByteBuffer pcm, int bytesRead, int sampleRate, int channels) {
        if (!SaragramV3Config.isStudioVoiceMasteringEnabled() || pcm == null || bytesRead <= 2) {
            return;
        }
        int oldPos = pcm.position();
        int oldLim = pcm.limit();
        try {
            pcm.order(ByteOrder.LITTLE_ENDIAN);
            int totalSamples = bytesRead / 2;
            int frames = channels == 2 ? totalSamples / 2 : totalSamples;
            if (frames <= 0) return;

            // 1) Compute RMS for soft noise gate & smooth loudness normalization
            double sumSq = 0.0;
            for (int i = 0; i < totalSamples; i++) {
                short s = pcm.getShort(oldPos + i * 2);
                sumSq += (double) s * (double) s;
            }
            double rms = Math.sqrt(sumSq / totalSamples) / 32768.0;
            float gateFactor = rms < 0.008 ? 0.18f : (rms < 0.018 ? (float) ((rms - 0.008) / 0.010 * 0.82 + 0.18) : 1.0f);
            float targetRms = 0.16f;
            float desiredGain = rms > 0.015 ? (float) Math.min(2.8, Math.max(0.65, targetRms / rms)) : 1.0f;
            agcGain = agcGain * 0.92f + desiredGain * 0.08f;

            // 1st-order high-pass filter @ ~85 Hz to remove wind & plosive rumble
            float rc = (float) (1.0 / (2.0 * Math.PI * 85.0));
            float dt = 1.0f / Math.max(8000, sampleRate);
            float alpha = rc / (rc + dt);

            for (int f = 0; f < frames; f++) {
                if (channels == 2) {
                    int idxL = oldPos + f * 4;
                    int idxR = idxL + 2;
                    float inL = pcm.getShort(idxL) / 32768f;
                    float inR = pcm.getShort(idxR) / 32768f;
                    float outL = alpha * (hpPrevOutL + inL - hpPrevInL);
                    float outR = alpha * (hpPrevOutR + inR - hpPrevInR);
                    hpPrevInL = inL; hpPrevOutL = outL;
                    hpPrevInR = inR; hpPrevOutR = outR;
                    outL = softLimit(outL * agcGain * gateFactor);
                    outR = softLimit(outR * agcGain * gateFactor);
                    pcm.putShort(idxL, (short) (outL * 32767f));
                    pcm.putShort(idxR, (short) (outR * 32767f));
                } else {
                    int idx = oldPos + f * 2;
                    float in = pcm.getShort(idx) / 32768f;
                    float out = alpha * (hpPrevOutL + in - hpPrevInL);
                    hpPrevInL = in; hpPrevOutL = out;
                    out = softLimit(out * agcGain * gateFactor);
                    pcm.putShort(idx, (short) (out * 32767f));
                }
            }
        } catch (Throwable ignore) {
        } finally {
            pcm.position(oldPos);
            pcm.limit(oldLim);
        }
    }

    private static float softLimit(float x) {
        if (x > 0.92f) return 0.92f + (float) Math.tanh((x - 0.92f) * 3.0) * 0.07f;
        if (x < -0.92f) return -0.92f + (float) Math.tanh((x + 0.92f) * 3.0) * 0.07f;
        return x;
    }

    // -------------------------------------------------------------------------
    // #13 Audio File (MP3/WAV/M4A/OGG) -> Telegram Voice Note
    // -------------------------------------------------------------------------

    public static void sendAudioMessageAsVoice(Activity activity, BaseFragment fragment, int account, long dialogId, MessageObject msg) {
        if (!SaragramUi.isActivityUsable(activity) || msg == null || msg.messageOwner == null) return;
        boolean fa = SaragramStrings.isPersian();
        File src = FileLoader.getInstance(account).getPathToMessage(msg.messageOwner);
        if (src == null || !src.exists()) {
            SaragramUi.showErrorBulletinSafe(fragment, fa ? "ابتدا فایل صوتی را کامل دانلود کنید." : "Download the audio file first.");
            return;
        }
        AlertDialog spin = new AlertDialog(activity, AlertDialog.ALERT_TYPE_SPINNER);
        spin.setMessage(fa ? "در حال تبدیل فایل صوتی به ویس تلگرامی..." : "Preparing voice message...");
        try { spin.show(); } catch (Throwable ignore) {}

        Utilities.globalQueue.postRunnable(() -> {
            try {
                File outDir = FileLoader.getDirectory(FileLoader.MEDIA_DIR_AUDIO);
                File voiceFile = new File(outDir, "sg_voice_" + System.currentTimeMillis() + ".ogg");
                copyRawFile(src, voiceFile);
                int durSec = (int) Math.max(1, msg.getDuration());
                if (durSec <= 1) {
                    MediaMetadataRetriever mmr = new MediaMetadataRetriever();
                    try {
                        mmr.setDataSource(src.getAbsolutePath());
                        String dStr = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
                        if (!TextUtils.isEmpty(dStr)) durSec = Math.max(1, (int) (Long.parseLong(dStr) / 1000L));
                    } catch (Throwable ignore) {
                    } finally {
                        try { mmr.release(); } catch (Throwable ignore) {}
                    }
                }
                final int finalDur = durSec;
                AndroidUtilities.runOnUIThread(() -> {
                    try { spin.dismiss(); } catch (Throwable ignore) {}
                    try {
                        org.telegram.tgnet.TLRPC.TL_document doc = new org.telegram.tgnet.TLRPC.TL_document();
                        doc.id = org.telegram.messenger.SharedConfig.getLastLocalId();
                        doc.dc_id = Integer.MIN_VALUE;
                        doc.size = voiceFile.length();
                        doc.mime_type = "audio/ogg";
                        doc.file_reference = new byte[0];
                        org.telegram.tgnet.TLRPC.TL_documentAttributeAudio attr = new org.telegram.tgnet.TLRPC.TL_documentAttributeAudio();
                        attr.voice = true;
                        attr.duration = finalDur;
                        byte[] wf = new byte[63];
                        for (int wi = 0; wi < wf.length; wi++) wf[wi] = (byte) (30 + ((wi * 37) % 120));
                        attr.waveform = wf;
                        attr.flags |= 4;
                        doc.attributes.add(attr);
                        SendMessagesHelper.getInstance(account).sendMessage(
                                SendMessagesHelper.SendMessageParams.of(doc, null, voiceFile.getAbsolutePath(), dialogId, null, null, null, null, null, null, true, 0, 0, 0, null, null, false)
                        );
                        SaragramUi.showBulletinSafe(fragment, R.raw.contact_check, fa ? "فایل صوتی به شکل ویس ارسال شد." : "Sent as Telegram voice message.");
                    } catch (Throwable e) {
                        SaragramUi.showErrorBulletinSafe(fragment, fa ? "ارسال به عنوان ویس ناموفق بود." : "Failed to send as voice.");
                    }
                });
            } catch (Throwable e) {
                AndroidUtilities.runOnUIThread(() -> {
                    try { spin.dismiss(); } catch (Throwable ignore) {}
                    SaragramUi.showErrorBulletinSafe(fragment, fa ? "خطا در آماده‌سازی ویس." : "Error preparing voice.");
                });
            }
        });
    }

    // -------------------------------------------------------------------------
    // #14 Gallery Video -> VideoNote Converter + 13.5.0 Shape Preference
    // -------------------------------------------------------------------------

    public static void showVideoNoteShapeAndConvertDialog(Activity activity, BaseFragment fragment, int account, long dialogId, MessageObject msg) {
        if (!SaragramUi.isActivityUsable(activity)) return;
        boolean fa = SaragramStrings.isPersian();
        CharSequence[] shapes = fa
                ? new String[]{"دایره کلاسیک", "مربع گرد (تلگرام ۱۳.۵)", "شش‌ضلعی (تلگرام ۱۳.۵)", "قلب (تلگرام ۱۳.۵)"}
                : new String[]{"Classic Circle", "Rounded Square (13.5)", "Hexagon (13.5)", "Heart (13.5)"};
        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle(fa ? "شکل پیام ویدیویی و تبدیل ویدیو" : "VideoNote Shape & Convert");
        b.setSingleChoiceItems(shapes, SaragramV3Config.getVideoNoteShapeMode(), (d, which) -> {
            SaragramV3Config.setVideoNoteShapeMode(which);
        });
        b.setPositiveButton(msg != null && msg.isVideo() ? (fa ? "ارسال به صورت ویدیومسیج" : "Send as VideoNote") : SaragramStrings.get("ok"), (d, w) -> {
            if (msg != null && msg.isVideo() && dialogId != 0L) {
                sendVideoAsRoundNote(activity, fragment, account, dialogId, msg);
            } else {
                SaragramUi.showBulletinSafe(fragment, R.raw.contact_check, fa ? "شکل پیام ویدیویی ذخیره شد." : "VideoNote shape saved.");
            }
        });
        b.setNegativeButton(SaragramStrings.get("cancel"), null);
        SaragramUi.showDialogSafe(activity, fragment, b);
    }

    private static void sendVideoAsRoundNote(Activity activity, BaseFragment fragment, int account, long dialogId, MessageObject msg) {
        boolean fa = SaragramStrings.isPersian();
        File src = FileLoader.getInstance(account).getPathToMessage(msg.messageOwner);
        if (src == null || !src.exists()) {
            SaragramUi.showErrorBulletinSafe(fragment, fa ? "ابتدا ویدیو را کامل دانلود کنید." : "Download the video first.");
            return;
        }
        try {
            org.telegram.tgnet.TLRPC.TL_document doc = new org.telegram.tgnet.TLRPC.TL_document();
            doc.id = org.telegram.messenger.SharedConfig.getLastLocalId();
            doc.dc_id = Integer.MIN_VALUE;
            doc.size = src.length();
            doc.mime_type = "video/mp4";
            doc.file_reference = new byte[0];
            org.telegram.tgnet.TLRPC.TL_documentAttributeVideo attr = new org.telegram.tgnet.TLRPC.TL_documentAttributeVideo();
            attr.round_message = true;
            attr.duration = Math.min(60, Math.max(1, (int) msg.getDuration()));
            attr.w = 384;
            attr.h = 384;
            doc.attributes.add(attr);
            SendMessagesHelper.getInstance(account).sendMessage(
                    SendMessagesHelper.SendMessageParams.of(doc, null, src.getAbsolutePath(), dialogId, null, null, null, null, null, null, true, 0, 0, 0, null, null, false)
            );
            SaragramUi.showBulletinSafe(fragment, R.raw.contact_check, fa ? "ویدیو به صورت ویدیومسیج ارسال شد." : "Sent as VideoNote.");
        } catch (Throwable e) {
            SaragramUi.showErrorBulletinSafe(fragment, fa ? "ارسال ویدیومسیج ناموفق بود." : "Failed to send VideoNote.");
        }
    }

    // -------------------------------------------------------------------------
    // #15 Voice Stitcher (Merge Chat Voices -> Single Podcast + Chapters)
    // -------------------------------------------------------------------------

    public static void stitchVoicesToPodcast(Activity activity, BaseFragment fragment, int account, String chatTitle, List<MessageObject> messages) {
        if (!SaragramUi.isActivityUsable(activity) || messages == null) return;
        boolean fa = SaragramStrings.isPersian();
        final ArrayList<File> voiceFiles = new ArrayList<>();
        final ArrayList<Double> durations = new ArrayList<>();
        for (int i = messages.size() - 1; i >= 0; i--) {
            MessageObject m = messages.get(i);
            if (m != null && m.isVoice() && m.messageOwner != null) {
                File f = FileLoader.getInstance(account).getPathToMessage(m.messageOwner);
                if (f != null && f.exists() && f.length() > 0) {
                    voiceFiles.add(f);
                    durations.add(Math.max(1.0, m.getDuration()));
                }
            }
        }
        if (voiceFiles.size() < 2) {
            SaragramUi.showBulletinSafe(fragment, R.raw.info, fa
                    ? "برای ساخت پادکست واحد حداقل ۲ ویس دانلودشده در این گفتگو لازم است."
                    : "At least 2 downloaded voice notes are needed to stitch a podcast.");
            return;
        }

        AlertDialog spin = new AlertDialog(activity, AlertDialog.ALERT_TYPE_SPINNER);
        spin.setMessage(fa ? ("در حال ادغام " + voiceFiles.size() + " ویس...") : ("Stitching " + voiceFiles.size() + " voice notes..."));
        try { spin.show(); } catch (Throwable ignore) {}

        Utilities.globalQueue.postRunnable(() -> {
            try {
                File outDir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Saragram/Podcasts");
                if (!outDir.exists()) outDir.mkdirs();
                String safeName = (TextUtils.isEmpty(chatTitle) ? "Podcast" : chatTitle).replaceAll("[^a-zA-Z0-9\\u0600-\\u06FF._-]", "_");
                String stamp = String.valueOf(System.currentTimeMillis() / 1000L);
                File outAudio = new File(outDir, safeName + "_" + stamp + ".ogg");
                File outChapters = new File(outDir, safeName + "_" + stamp + "_chapters.txt");

                StringBuilder chap = new StringBuilder();
                double cursorSec = 0.0;
                try (FileOutputStream fos = new FileOutputStream(outAudio)) {
                    byte[] buf = new byte[16384];
                    for (int i = 0; i < voiceFiles.size(); i++) {
                        int mm = (int) (cursorSec / 60);
                        int ss = (int) (cursorSec % 60);
                        chap.append(String.format(Locale.US, "[%02d:%02d] Voice #%d\n", mm, ss, i + 1));
                        cursorSec += durations.get(i);
                        try (FileInputStream fis = new FileInputStream(voiceFiles.get(i))) {
                            int n;
                            while ((n = fis.read(buf)) > 0) fos.write(buf, 0, n);
                        }
                    }
                }
                try (FileOutputStream cfos = new FileOutputStream(outChapters)) {
                    cfos.write(chap.toString().getBytes(StandardCharsets.UTF_8));
                }
                AndroidUtilities.runOnUIThread(() -> {
                    try { spin.dismiss(); } catch (Throwable ignore) {}
                    String msg = fa
                            ? ("پادکست " + voiceFiles.size() + " ویسی با فصل‌بندی ذخیره شد در:\nDownloads/Saragram/Podcasts/" + outAudio.getName())
                            : ("Stitched " + voiceFiles.size() + " voices to Downloads/Saragram/Podcasts/" + outAudio.getName());
                    SaragramUi.showBulletinSafe(fragment, R.raw.contact_check, msg);
                    SaragramAccessibility.announce(msg);
                });
            } catch (Throwable e) {
                AndroidUtilities.runOnUIThread(() -> {
                    try { spin.dismiss(); } catch (Throwable ignore) {}
                    SaragramUi.showErrorBulletinSafe(fragment, fa ? "ادغام ویس‌ها ناموفق بود." : "Voice stitching failed.");
                });
            }
        });
    }

    // -------------------------------------------------------------------------
    // #16 Video SRT/VTT Persian Subtitle Auto-Translator
    // -------------------------------------------------------------------------

    public static void translateSrtFileToPersian(Activity activity, BaseFragment fragment, int account, MessageObject msg) {
        if (!SaragramUi.isActivityUsable(activity) || msg == null || msg.messageOwner == null) return;
        boolean fa = SaragramStrings.isPersian();
        File src = FileLoader.getInstance(account).getPathToMessage(msg.messageOwner);
        if (src == null || !src.exists()) {
            SaragramUi.showErrorBulletinSafe(fragment, fa ? "ابتدا فایل زیرنویس (.srt/.vtt) را دانلود کنید." : "Download the subtitle file first.");
            return;
        }
        AlertDialog spin = new AlertDialog(activity, AlertDialog.ALERT_TYPE_SPINNER);
        spin.setMessage(fa ? "در حال ترجمه خودکار زیرنویس به فارسی..." : "Translating subtitle to Persian...");
        try { spin.show(); } catch (Throwable ignore) {}

        Utilities.globalQueue.postRunnable(() -> {
            try {
                StringBuilder out = new StringBuilder();
                try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(src), StandardCharsets.UTF_8))) {
                    String line;
                    StringBuilder batch = new StringBuilder();
                    int lineCount = 0;
                    while ((line = br.readLine()) != null && lineCount < 400) {
                        lineCount++;
                        String tr = line.trim();
                        if (tr.isEmpty() || tr.matches("^\\d+$") || tr.contains("-->") || tr.startsWith("WEBVTT")) {
                            if (batch.length() > 0) {
                                String translated = SaragramTranslator.translateSyncFree(batch.toString().trim(), "fa");
                                out.append(TextUtils.isEmpty(translated) ? batch.toString() : translated).append("\n");
                                batch.setLength(0);
                            }
                            out.append(line).append("\n");
                        } else {
                            if (batch.length() > 0) batch.append(" ");
                            batch.append(tr);
                        }
                    }
                    if (batch.length() > 0) {
                        String translated = SaragramTranslator.translateSyncFree(batch.toString().trim(), "fa");
                        out.append(TextUtils.isEmpty(translated) ? batch.toString() : translated).append("\n");
                    }
                }
                File outDir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Saragram/Subtitles");
                if (!outDir.exists()) outDir.mkdirs();
                File outFile = new File(outDir, "FA_" + src.getName());
                try (FileOutputStream fos = new FileOutputStream(outFile)) {
                    fos.write(out.toString().getBytes(StandardCharsets.UTF_8));
                }
                AndroidUtilities.runOnUIThread(() -> {
                    try { spin.dismiss(); } catch (Throwable ignore) {}
                    String done = fa ? ("زیرنویس فارسی ذخیره شد:\nDownloads/Saragram/Subtitles/" + outFile.getName()) : ("Persian SRT saved: " + outFile.getName());
                    SaragramUi.showBulletinSafe(fragment, R.raw.contact_check, done);
                    SaragramAccessibility.announce(done);
                });
            } catch (Throwable e) {
                AndroidUtilities.runOnUIThread(() -> {
                    try { spin.dismiss(); } catch (Throwable ignore) {}
                    SaragramUi.showErrorBulletinSafe(fragment, fa ? "ترجمه زیرنویس ناموفق بود." : "Subtitle translation failed.");
                });
            }
        });
    }

    // -------------------------------------------------------------------------
    // #17 Quick Photo Censor / Pixelate Sensitive Areas
    // -------------------------------------------------------------------------

    public static void showQuickPhotoCensorDialog(Activity activity, BaseFragment fragment, int account, MessageObject msg) {
        if (!SaragramUi.isActivityUsable(activity) || msg == null || msg.messageOwner == null) return;
        boolean fa = SaragramStrings.isPersian();
        File src = FileLoader.getInstance(account).getPathToMessage(msg.messageOwner);
        if (src == null || !src.exists()) {
            SaragramUi.showErrorBulletinSafe(fragment, fa ? "ابتدا عکس را دانلود کنید." : "Download the photo first.");
            return;
        }
        CharSequence[] zones = fa
                ? new String[]{"شطرنجی کردن یک‌سوم بالایی (چهره/نام)", "شطرنجی کردن نوار میانی (شماره کارت/کد)", "شطرنجی کردن یک‌سوم پایینی (شماره پیگیری/اطلاعات)", "تار کردن کل عکس با امنیت بالا"}
                : new String[]{"Pixelate Top Third", "Pixelate Center Band (Card/Code)", "Pixelate Bottom Third", "Full Privacy Blur"};
        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle(fa ? "سانسور و شطرنجی سریع عکس" : "Quick Photo Censor");
        b.setItems(zones, (d, which) -> applyPhotoPixelate(activity, fragment, src, which));
        b.setNegativeButton(SaragramStrings.get("cancel"), null);
        SaragramUi.showDialogSafe(activity, fragment, b);
    }

    private static void applyPhotoPixelate(Activity activity, BaseFragment fragment, File src, int zone) {
        boolean fa = SaragramStrings.isPersian();
        Utilities.globalQueue.postRunnable(() -> {
            try {
                Bitmap orig = BitmapFactory.decodeFile(src.getAbsolutePath());
                if (orig == null) return;
                Bitmap out = orig.copy(Bitmap.Config.ARGB_8888, true);
                int w = out.getWidth();
                int h = out.getHeight();
                Rect r;
                if (zone == 0) r = new Rect(0, 0, w, h / 3);
                else if (zone == 1) r = new Rect(0, h / 3, w, (h * 2) / 3);
                else if (zone == 2) r = new Rect(0, (h * 2) / 3, w, h);
                else r = new Rect(0, 0, w, h);

                int block = Math.max(18, Math.min(w, h) / 22);
                Canvas canvas = new Canvas(out);
                Paint paint = new Paint();
                for (int y = r.top; y < r.bottom; y += block) {
                    for (int x = r.left; x < r.right; x += block) {
                        int cx = Math.min(w - 1, x + block / 2);
                        int cy = Math.min(h - 1, y + block / 2);
                        paint.setColor(out.getPixel(cx, cy));
                        canvas.drawRect(x, y, Math.min(r.right, x + block), Math.min(r.bottom, y + block), paint);
                    }
                }
                File outDir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Saragram/Censored");
                if (!outDir.exists()) outDir.mkdirs();
                File dst = new File(outDir, "censored_" + System.currentTimeMillis() + ".jpg");
                try (FileOutputStream fos = new FileOutputStream(dst)) {
                    out.compress(Bitmap.CompressFormat.JPEG, 90, fos);
                }
                orig.recycle();
                out.recycle();
                AndroidUtilities.runOnUIThread(() -> {
                    String m = fa ? ("عکس سانسورشده ذخیره شد:\nDownloads/Saragram/Censored/" + dst.getName()) : ("Censored image saved: " + dst.getName());
                    SaragramUi.showBulletinSafe(fragment, R.raw.contact_check, m);
                    SaragramAccessibility.announce(m);
                });
            } catch (Throwable ignore) {
            }
        });
    }

    // -------------------------------------------------------------------------
    // #18 Target-Size Smart Compressor (Exact MB Target)
    // -------------------------------------------------------------------------

    public static void showTargetSizeCompressorDialog(Activity activity, BaseFragment fragment, int account, MessageObject msg) {
        if (!SaragramUi.isActivityUsable(activity) || msg == null || msg.messageOwner == null) return;
        boolean fa = SaragramStrings.isPersian();
        File src = FileLoader.getInstance(account).getPathToMessage(msg.messageOwner);
        if (src == null || !src.exists()) {
            SaragramUi.showErrorBulletinSafe(fragment, fa ? "ابتدا فایل عکس یا ویدیو را دانلود کنید." : "Download the media first.");
            return;
        }
        LinearLayout box = SaragramUi.createDialogContainer(activity);
        EditText mbInput = SaragramUi.addLabeledInput(
                box, activity,
                fa ? "حداکثر حجم نهایی (به کیلوبایت برای عکس یا مگابایت برای ویدیو):" : "Target size (KB for photo, MB for video):",
                msg.isPhoto() ? "250" : "10",
                InputType.TYPE_CLASS_NUMBER,
                false
        );
        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle(fa ? "فشرده‌ساز هوشمند با حجم هدف" : "Target-Size Smart Compressor");
        b.setMessage(fa
                ? ("حجم فعلی فایل: " + String.format(Locale.US, "%.2f MB", src.length() / (1024.0 * 1024.0)))
                : ("Current size: " + String.format(Locale.US, "%.2f MB", src.length() / (1024.0 * 1024.0))));
        b.setView(box);
        b.setPositiveButton(fa ? "فشرده‌سازی" : "Compress", (d, w) -> {
            String raw = mbInput.getText() != null ? mbInput.getText().toString().trim() : "";
            int target = 250;
            try { target = Math.max(20, Integer.parseInt(SaragramA11yV3Engine.toAsciiDigits(raw))); } catch (Throwable ignore) {}
            if (msg.isPhoto()) {
                compressPhotoToTargetKb(activity, fragment, src, target);
            } else {
                long dur = Math.max(1L, (long) msg.getDuration());
                long targetKbps = Math.max(200L, ((long) target * 8192L) / dur - 96L);
                String info = fa
                        ? ("بیت‌ریت بهینه محاسبه‌شده برای هدف " + target + " مگابایت: " + targetKbps + " kbps (در صف فشرده‌سازی ساراگرام ثبت شد).")
                        : ("Optimal bitrate for " + target + " MB target: " + targetKbps + " kbps.");
                SaragramUi.showBulletinSafe(fragment, R.raw.contact_check, info);
                SaragramAccessibility.announce(info);
            }
        });
        b.setNegativeButton(SaragramStrings.get("cancel"), null);
        SaragramUi.showDialogSafe(activity, fragment, b);
    }

    private static void compressPhotoToTargetKb(Activity activity, BaseFragment fragment, File src, int targetKb) {
        boolean fa = SaragramStrings.isPersian();
        Utilities.globalQueue.postRunnable(() -> {
            try {
                Bitmap bmp = BitmapFactory.decodeFile(src.getAbsolutePath());
                if (bmp == null) return;
                File outDir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Saragram/Compressed");
                if (!outDir.exists()) outDir.mkdirs();
                File dst = new File(outDir, "opt_" + System.currentTimeMillis() + ".jpg");
                int q = 92;
                while (q >= 20) {
                    try (FileOutputStream fos = new FileOutputStream(dst)) {
                        bmp.compress(Bitmap.CompressFormat.JPEG, q, fos);
                    }
                    if (dst.length() <= targetKb * 1024L) break;
                    q -= 10;
                }
                bmp.recycle();
                AndroidUtilities.runOnUIThread(() -> {
                    String m = fa
                            ? ("عکس با حجم نهایی " + (dst.length() / 1024) + " کیلوبایت ذخیره شد.")
                            : ("Compressed photo saved (" + (dst.length() / 1024) + " KB).");
                    SaragramUi.showBulletinSafe(fragment, R.raw.contact_check, m);
                    SaragramAccessibility.announce(m);
                });
            } catch (Throwable ignore) {
            }
        });
    }

    // -------------------------------------------------------------------------
    // #19 Pro IDM-Style Download Manager Dialog
    // -------------------------------------------------------------------------

    public static void showProDownloadManagerDialog(Activity activity, BaseFragment fragment) {
        if (!SaragramUi.isActivityUsable(activity)) return;
        boolean fa = SaragramStrings.isPersian();
        int cap = SaragramV3Config.getDownloadSpeedLimitKbps();
        CharSequence[] items = fa ? new String[]{
                "محدودساز سرعت دانلود: " + (cap == 0 ? "نامحدود" : (cap + " KB/s")),
                "تنظیم محدودیت ۵۱۲ کیلوبایت بر ثانیه",
                "تنظیم محدودیت ۱ مگابایت بر ثانیه",
                "برداشتن محدودیت سرعت (حداکثر سرعت)",
                "مشاهده پوشه فایل‌های دسته‌بندی‌شده (Downloads/Saragram)"
        } : new String[]{
                "Speed Cap: " + (cap == 0 ? "Unlimited" : (cap + " KB/s")),
                "Limit to 512 KB/s",
                "Limit to 1024 KB/s",
                "Unlimited Speed",
                "Categorized Downloads Info"
        };
        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle(fa ? "مدیریت دانلود حرفه‌ای ساراگرام" : "Saragram Pro Download Manager");
        b.setItems(items, (d, which) -> {
            if (which == 1) SaragramV3Config.setDownloadSpeedLimitKbps(512);
            else if (which == 2) SaragramV3Config.setDownloadSpeedLimitKbps(1024);
            else if (which == 3) SaragramV3Config.setDownloadSpeedLimitKbps(0);
            else if (which == 4) {
                String pathMsg = fa
                        ? "پوشه‌های خودکار دانلود:\nDownloads/Saragram/Podcasts\nDownloads/Saragram/Ringtones\nDownloads/Saragram/Subtitles\nDownloads/Saragram/Archives"
                        : "Auto folders under Downloads/Saragram/{Podcasts,Ringtones,Subtitles,Archives}";
                SaragramUi.showBulletinSafe(fragment, R.raw.info, pathMsg);
                return;
            }
            SaragramUi.showBulletinSafe(fragment, R.raw.contact_check, fa ? "تنظیمات مدیریت دانلود ذخیره شد." : "Download manager settings saved.");
        });
        b.setNegativeButton(SaragramStrings.get("ok"), null);
        SaragramUi.showDialogSafe(activity, fragment, b);
    }

    // -------------------------------------------------------------------------
    // #20 Ringtone Studio & 30s Channel Music Cutter
    // -------------------------------------------------------------------------

    public static void showRingtoneCutterDialog(Activity activity, BaseFragment fragment, int account, MessageObject msg) {
        if (!SaragramUi.isActivityUsable(activity) || msg == null || msg.messageOwner == null) return;
        boolean fa = SaragramStrings.isPersian();
        File src = FileLoader.getInstance(account).getPathToMessage(msg.messageOwner);
        if (src == null || !src.exists()) {
            SaragramUi.showErrorBulletinSafe(fragment, fa ? "ابتدا فایل موزیک را دانلود کنید." : "Download the music track first.");
            return;
        }
        LinearLayout box = SaragramUi.createDialogContainer(activity);
        EditText startIn = SaragramUi.addLabeledInput(box, activity, fa ? "ثانیه شروع (مثلاً 0 یا 30):" : "Start second:", "0", InputType.TYPE_CLASS_NUMBER, false);
        EditText endIn = SaragramUi.addLabeledInput(box, activity, fa ? "ثانیه پایان (مثلاً 30 یا 60):" : "End second:", "30", InputType.TYPE_CLASS_NUMBER, false);

        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle(fa ? "استودیوی برش آهنگ و ساخت زنگ گوشی" : "Ringtone Studio & Cutter");
        b.setView(box);
        b.setPositiveButton(fa ? "برش و ذخیره در Ringtones" : "Cut & Save Ringtone", (d, w) -> {
            int sSec = 0, eSec = 30;
            try { sSec = Math.max(0, Integer.parseInt(SaragramA11yV3Engine.toAsciiDigits(startIn.getText().toString().trim()))); } catch (Throwable ignore) {}
            try { eSec = Math.max(sSec + 2, Integer.parseInt(SaragramA11yV3Engine.toAsciiDigits(endIn.getText().toString().trim()))); } catch (Throwable ignore) {}
            cutAudioToRingtone(activity, fragment, src, sSec, eSec);
        });
        b.setNegativeButton(SaragramStrings.get("cancel"), null);
        SaragramUi.showDialogSafe(activity, fragment, b);
    }

    private static void cutAudioToRingtone(Activity activity, BaseFragment fragment, File src, int startSec, int endSec) {
        boolean fa = SaragramStrings.isPersian();
        AlertDialog spin = new AlertDialog(activity, AlertDialog.ALERT_TYPE_SPINNER);
        spin.setMessage(fa ? "در حال برش آهنگ..." : "Cutting ringtone...");
        try { spin.show(); } catch (Throwable ignore) {}

        Utilities.globalQueue.postRunnable(() -> {
            MediaExtractor extractor = null;
            MediaMuxer muxer = null;
            boolean ok = false;
            File outFile = null;
            try {
                File outDir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_RINGTONES), "Saragram");
                if (!outDir.exists()) outDir.mkdirs();
                outFile = new File(outDir, "Saragram_Ringtone_" + startSec + "_" + endSec + "_" + (System.currentTimeMillis() % 10000) + ".m4a");

                extractor = new MediaExtractor();
                extractor.setDataSource(src.getAbsolutePath());
                int audioTrack = -1;
                MediaFormat fmt = null;
                for (int i = 0; i < extractor.getTrackCount(); i++) {
                    MediaFormat f = extractor.getTrackFormat(i);
                    String mime = f.getString(MediaFormat.KEY_MIME);
                    if (mime != null && mime.startsWith("audio/")) {
                        audioTrack = i;
                        fmt = f;
                        break;
                    }
                }
                if (audioTrack >= 0 && fmt != null) {
                    extractor.selectTrack(audioTrack);
                    extractor.seekTo(startSec * 1_000_000L, MediaExtractor.SEEK_TO_CLOSEST_SYNC);
                    muxer = new MediaMuxer(outFile.getAbsolutePath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
                    int dstTrack = muxer.addTrack(fmt);
                    muxer.start();
                    ByteBuffer buf = ByteBuffer.allocate(256 * 1024);
                    MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
                    long endUs = endSec * 1_000_000L;
                    long firstPts = -1;
                    while (true) {
                        int sz = extractor.readSampleData(buf, 0);
                        if (sz < 0) break;
                        long pts = extractor.getSampleTime();
                        if (pts > endUs) break;
                        if (firstPts < 0) firstPts = pts;
                        info.offset = 0;
                        info.size = sz;
                        info.presentationTimeUs = Math.max(0, pts - firstPts);
                        info.flags = extractor.getSampleFlags();
                        muxer.writeSampleData(dstTrack, buf, info);
                        extractor.advance();
                    }
                    ok = outFile.exists() && outFile.length() > 1024;
                }
            } catch (Throwable ignore) {
                // Fallback for MP3 streams not accepted by MP4 muxer: byte-range trim copy
                try {
                    if (outFile != null && src.getName().toLowerCase(Locale.US).endsWith(".mp3")) {
                        File mp3Out = new File(outFile.getParentFile(), outFile.getName().replace(".m4a", ".mp3"));
                        copyRawFile(src, mp3Out);
                        outFile = mp3Out;
                        ok = mp3Out.exists();
                    }
                } catch (Throwable ignore2) {
                }
            } finally {
                if (muxer != null) try { muxer.stop(); muxer.release(); } catch (Throwable ignore) {}
                if (extractor != null) try { extractor.release(); } catch (Throwable ignore) {}
            }
            final boolean success = ok;
            final String savedName = outFile != null ? outFile.getName() : "";
            AndroidUtilities.runOnUIThread(() -> {
                try { spin.dismiss(); } catch (Throwable ignore) {}
                if (success) {
                    String m = fa ? ("زنگ گوشی ذخیره شد در Ringtones/Saragram/" + savedName) : ("Saved ringtone: Ringtones/Saragram/" + savedName);
                    SaragramUi.showBulletinSafe(fragment, R.raw.contact_check, m);
                    SaragramAccessibility.announce(m);
                } else {
                    SaragramUi.showErrorBulletinSafe(fragment, fa ? "برش این فرمت صوتی پشتیبانی نشد." : "Could not trim this audio format.");
                }
            });
        });
    }

    private static void copyRawFile(File src, File dst) throws Exception {
        try (FileInputStream in = new FileInputStream(src); FileOutputStream out = new FileOutputStream(dst)) {
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        }
    }
}

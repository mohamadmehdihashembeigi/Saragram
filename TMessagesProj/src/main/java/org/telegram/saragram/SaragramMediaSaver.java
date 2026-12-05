package org.telegram.saragram;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import android.text.TextUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class SaragramMediaSaver {

    private SaragramMediaSaver() {
    }

    public static void saveVoiceOrRoundVideo(Context context, BaseFragment fragment, int account, MessageObject msg) {
        if (context == null || msg == null || msg.messageOwner == null) {
            return;
        }
        File source = FileLoader.getInstance(account).getPathToMessage(msg.messageOwner);
        if (source == null || !source.exists() || source.length() == 0) {
            if (fragment != null) {
                BulletinFactory.of(fragment).createErrorBulletin(SaragramStrings.get("save_voice_not_downloaded")).show();
            }
            return;
        }

        final boolean isRound = msg.isRoundVideo();
        final String ext = isRound ? "mp4" : "ogg";
        final String mime = isRound ? "video/mp4" : "audio/ogg";
        final String prefix = isRound ? "Saragram_VideoNote_" : "Saragram_Voice_";
        long ts = msg.messageOwner.date > 0 ? msg.messageOwner.date * 1000L : System.currentTimeMillis();
        String datePart;
        if (SaragramConfig.isJalaliEnabled()) {
            int[] j = JalaliCalendar.fromMillis(ts);
            String timePart = new SimpleDateFormat("HH-mm-ss", Locale.US).format(new Date(ts));
            datePart = String.format(Locale.US, "%04d-%02d-%02d_%s", j[0], j[1], j[2], timePart);
        } else {
            datePart = new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(new Date(ts));
        }
        final String fileName = prefix + datePart + "_" + msg.getId() + "." + ext;

        Utilities.globalQueue.postRunnable(() -> {
            boolean ok = copyToDownloads(context, source, fileName, mime);
            AndroidUtilities.runOnUIThread(() -> {
                if (fragment == null) {
                    return;
                }
                if (ok) {
                    String doneMsg = SaragramStrings.format("save_voice_done_fmt", fileName);
                    BulletinFactory.of(fragment).createSimpleBulletin(org.telegram.messenger.R.raw.contact_check, doneMsg).show();
                    SaragramAccessibility.announce(doneMsg);
                } else {
                    BulletinFactory.of(fragment).createErrorBulletin(SaragramStrings.get("save_voice_failed")).show();
                }
            });
        });
    }

    public static Uri copyToCustomDirectory(Context context, File source, String fileName, String mime) {
        if (context == null || source == null || !source.exists()) {
            return null;
        }
        String treeStr = SaragramConfig.getCustomDownloadDirUri();
        if (TextUtils.isEmpty(treeStr)) {
            return null;
        }
        try {
            Uri treeUri = Uri.parse(treeStr);
            String docId = DocumentsContract.getTreeDocumentId(treeUri);
            Uri parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId);
            ContentResolver resolver = context.getContentResolver();
            String safeName = TextUtils.isEmpty(fileName) ? source.getName() : fileName;
            String safeMime = TextUtils.isEmpty(mime) ? "application/octet-stream" : mime;
            Uri created = DocumentsContract.createDocument(resolver, parentDocUri, safeMime, safeName);
            if (created == null) {
                return null;
            }
            try (InputStream in = new FileInputStream(source);
                 OutputStream out = resolver.openOutputStream(created)) {
                if (out == null) {
                    return null;
                }
                copyStream(in, out);
            }
            return created;
        } catch (Throwable ignore) {
            return null;
        }
    }

    private static boolean copyToDownloads(Context context, File source, String fileName, String mime) {
        Uri customSaved = copyToCustomDirectory(context, source, fileName, mime);
        if (customSaved != null) {
            return true;
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentResolver resolver = context.getContentResolver();
                ContentValues values = new ContentValues();
                values.put(MediaStore.Downloads.DISPLAY_NAME, fileName);
                values.put(MediaStore.Downloads.MIME_TYPE, mime);
                values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Saragram");
                Uri uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                if (uri == null) {
                    return false;
                }
                try (InputStream in = new FileInputStream(source);
                     OutputStream out = resolver.openOutputStream(uri)) {
                    if (out == null) {
                        return false;
                    }
                    copyStream(in, out);
                }
                return true;
            } else {
                File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Saragram");
                if (!dir.exists()) {
                    dir.mkdirs();
                }
                File target = new File(dir, fileName);
                try (InputStream in = new FileInputStream(source);
                     OutputStream out = new FileOutputStream(target)) {
                    copyStream(in, out);
                }
                return true;
            }
        } catch (Exception e) {
            return false;
        }
    }

    private static void copyStream(InputStream in, OutputStream out) throws Exception {
        byte[] buf = new byte[16384];
        int n;
        while ((n = in.read(buf)) != -1) {
            out.write(buf, 0, n);
        }
        out.flush();
    }

    public static void promptExportVoiceWithCustomName(Context context, BaseFragment fragment, int account, MessageObject msg) {
        if (context == null || msg == null || msg.messageOwner == null) {
            return;
        }
        File source = FileLoader.getInstance(account).getPathToMessage(msg.messageOwner);
        if (source == null || !source.exists() || source.length() == 0) {
            if (fragment != null) {
                BulletinFactory.of(fragment).createErrorBulletin(SaragramStrings.get("save_voice_not_downloaded")).show();
            }
            return;
        }
        final boolean isRound = msg.isRoundVideo();
        final String ext = isRound ? "mp4" : "ogg";
        final String mime = isRound ? "video/mp4" : "audio/ogg";
        long ts = msg.messageOwner.date > 0 ? msg.messageOwner.date * 1000L : System.currentTimeMillis();
        int[] j = JalaliCalendar.fromMillis(ts);
        String defaultBase = (isRound ? "VideoNote_" : "Voice_") + String.format(Locale.US, "%04d-%02d-%02d_%d", j[0], j[1], j[2], msg.getId());

        android.widget.FrameLayout container = new android.widget.FrameLayout(context);
        android.widget.EditText input = new android.widget.EditText(context);
        input.setSingleLine(true);
        input.setText(defaultBase);
        input.setSelection(defaultBase.length());
        input.setHint(SaragramStrings.get("export_voice_name_hint"));
        input.setTextColor(org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_dialogTextBlack));
        input.setHintTextColor(org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_dialogTextHint));
        container.addView(input, org.telegram.ui.Components.LayoutHelper.createFrame(
                org.telegram.ui.Components.LayoutHelper.MATCH_PARENT,
                org.telegram.ui.Components.LayoutHelper.WRAP_CONTENT, 0, 24, 8, 24, 0));

        org.telegram.ui.ActionBar.AlertDialog.Builder builder = new org.telegram.ui.ActionBar.AlertDialog.Builder(context);
        builder.setTitle(SaragramStrings.get("export_voice_action"));
        builder.setView(container);
        builder.setPositiveButton(SaragramStrings.get("save"), (d, w) -> {
            String base = sanitizeFileName(input.getText() != null ? input.getText().toString().trim() : defaultBase);
            String fileName = base + "." + ext;
            runExportVoice(context, fragment, source, fileName, mime, false);
        });
        builder.setNeutralButton(SaragramStrings.get("export_and_share"), (d, w) -> {
            String base = sanitizeFileName(input.getText() != null ? input.getText().toString().trim() : defaultBase);
            String fileName = base + "." + ext;
            runExportVoice(context, fragment, source, fileName, mime, true);
        });
        builder.setNegativeButton(SaragramStrings.get("cancel"), null);
        if (fragment != null) {
            fragment.showDialog(builder.create());
        } else {
            builder.show();
        }
    }

    private static void runExportVoice(Context context, BaseFragment fragment, File source, String fileName, String mime, boolean shareAfter) {
        Utilities.globalQueue.postRunnable(() -> {
            boolean ok = copyToDownloads(context, source, fileName, mime);
            File shareCopy = null;
            if (ok && shareAfter) {
                try {
                    File cacheDir = new File(context.getFilesDir(), "cache/saragram_share");
                    if (!cacheDir.exists()) cacheDir.mkdirs();
                    shareCopy = new File(cacheDir, fileName);
                    try (InputStream in = new FileInputStream(source); OutputStream out = new FileOutputStream(shareCopy)) {
                        copyStream(in, out);
                    }
                } catch (Throwable ignore) {
                    shareCopy = null;
                }
            }
            final File finalShare = shareCopy;
            AndroidUtilities.runOnUIThread(() -> {
                if (ok) {
                    String doneMsg = SaragramStrings.format("save_voice_done_fmt", fileName);
                    if (fragment != null) {
                        BulletinFactory.of(fragment).createSimpleBulletin(org.telegram.messenger.R.raw.contact_check, doneMsg).show();
                    }
                    SaragramAccessibility.announce(doneMsg);
                    if (shareAfter && finalShare != null && finalShare.exists()) {
                        shareFile(context, finalShare, mime);
                    }
                } else if (fragment != null) {
                    BulletinFactory.of(fragment).createErrorBulletin(SaragramStrings.get("save_voice_failed")).show();
                }
            });
        });
    }

    public static boolean saveTextToDownloads(Context context, String fileName, String textContent) {
        if (context == null || TextUtils.isEmpty(fileName) || textContent == null) {
            return false;
        }
        try {
            File tmp = new File(context.getCacheDir(), "saragram_txt_" + System.currentTimeMillis() + ".txt");
            try (FileOutputStream fos = new FileOutputStream(tmp)) {
                fos.write(textContent.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                fos.flush();
            }
            boolean ok = copyToDownloads(context, tmp, fileName, "text/plain");
            tmp.delete();
            return ok;
        } catch (Throwable e) {
            return false;
        }
    }

    public static void shareFile(Context context, File file, String mime) {
        if (context == null || file == null || !file.exists()) {
            return;
        }
        try {
            Uri uri = androidx.core.content.FileProvider.getUriForFile(
                    context, org.telegram.messenger.ApplicationLoader.getApplicationId() + ".provider", file);
            android.content.Intent intent = new android.content.Intent(android.content.Intent.ACTION_SEND);
            intent.setType(mime);
            intent.putExtra(android.content.Intent.EXTRA_STREAM, uri);
            intent.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION | android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(android.content.Intent.createChooser(intent, file.getName()));
        } catch (Throwable ignore) {
        }
    }

    public static String sanitizeFileName(String raw) {
        if (TextUtils.isEmpty(raw)) {
            return "Saragram_File";
        }
        String cleaned = raw.replaceAll("[\\\\/:*?\"<>|\\r\\n]", "_").trim();
        return cleaned.isEmpty() ? "Saragram_File" : cleaned;
    }
}

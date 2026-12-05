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
}

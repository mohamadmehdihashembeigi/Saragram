package org.telegram.saragram;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.SQLite.SQLiteCursor;
import org.telegram.SQLite.SQLiteDatabase;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.ImageLocation;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.NativeByteBuffer;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Local Anti-Delete marker store, protected local media vault (so deleted voice notes and photos
 * stay playable and viewable locally), & Edit History archive. Strictly opt-in (default OFF).
 */
public final class SaragramAntiDeleteManager {

    private static final String PREFS_DELETED = "saragram_deleted_msgs";
    private static final String PREFS_EDITS = "saragram_edit_history";
    private static final String PREFS_MEDIA_VAULT = "saragram_antidelete_media_map";
    private static final int MAX_EDIT_VERSIONS = 12;
    private static final long MAX_PRECACHE_VOICE_BYTES = 5L * 1024L * 1024L;
    private static final long MAX_VAULT_FILE_BYTES = 25L * 1024L * 1024L;

    private static volatile SharedPreferences deletedPrefs;
    private static volatile SharedPreferences editPrefs;
    private static volatile SharedPreferences mediaPrefs;
    private static final Set<String> deletedCache = Collections.synchronizedSet(new HashSet<>());
    private static final ConcurrentHashMap<String, String> mediaPathCache = new ConcurrentHashMap<>();
    private static volatile boolean cacheLoaded = false;

    private SaragramAntiDeleteManager() {
    }

    private static SharedPreferences getDeletedPrefs() {
        if (deletedPrefs == null && ApplicationLoader.applicationContext != null) {
            synchronized (SaragramAntiDeleteManager.class) {
                if (deletedPrefs == null) {
                    deletedPrefs = ApplicationLoader.applicationContext.getSharedPreferences(PREFS_DELETED, Context.MODE_PRIVATE);
                }
            }
        }
        return deletedPrefs;
    }

    private static SharedPreferences getEditPrefs() {
        if (editPrefs == null && ApplicationLoader.applicationContext != null) {
            synchronized (SaragramAntiDeleteManager.class) {
                if (editPrefs == null) {
                    editPrefs = ApplicationLoader.applicationContext.getSharedPreferences(PREFS_EDITS, Context.MODE_PRIVATE);
                }
            }
        }
        return editPrefs;
    }

    private static SharedPreferences getMediaPrefs() {
        if (mediaPrefs == null && ApplicationLoader.applicationContext != null) {
            synchronized (SaragramAntiDeleteManager.class) {
                if (mediaPrefs == null) {
                    mediaPrefs = ApplicationLoader.applicationContext.getSharedPreferences(PREFS_MEDIA_VAULT, Context.MODE_PRIVATE);
                }
            }
        }
        return mediaPrefs;
    }

    private static File getVaultDir() {
        File base = ApplicationLoader.getFilesDirFixed();
        File dir = new File(base, "saragram_antidelete_media");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }

    private static void ensureCacheLoaded() {
        if (cacheLoaded) {
            return;
        }
        SharedPreferences p = getDeletedPrefs();
        if (p == null) {
            return;
        }
        synchronized (SaragramAntiDeleteManager.class) {
            if (!cacheLoaded) {
                deletedCache.addAll(p.getAll().keySet());
                SharedPreferences mp = getMediaPrefs();
                if (mp != null) {
                    for (java.util.Map.Entry<String, ?> e : mp.getAll().entrySet()) {
                        if (e.getValue() instanceof String) {
                            mediaPathCache.put(e.getKey(), (String) e.getValue());
                        }
                    }
                }
                cacheLoaded = true;
            }
        }
    }

    private static String makeKey(int account, long dialogId, int msgId) {
        return account + "_" + dialogId + "_" + msgId;
    }

    public static void markDeleted(int account, long dialogId, List<Integer> msgIds) {
        if (msgIds == null || msgIds.isEmpty()) {
            return;
        }
        ensureCacheLoaded();
        SharedPreferences p = getDeletedPrefs();
        SharedPreferences.Editor ed = p != null ? p.edit() : null;
        long now = System.currentTimeMillis();
        for (Integer id : msgIds) {
            if (id == null || id <= 0) {
                continue;
            }
            String key = makeKey(account, dialogId, id);
            deletedCache.add(key);
            if (ed != null) {
                ed.putLong(key, now);
            }
        }
        if (ed != null) {
            ed.apply();
        }
    }

    /**
     * Proactively caches small incoming voice notes, round videos, and photos while Anti-Delete is active
     * so if the sender deletes them shortly after sending, the media is already present on disk.
     */
    public static void preCacheIncomingMediaIfNeeded(int account, TLRPC.Message message) {
        if (!SaragramConfig.isAntiDeleteEnabled() || message == null || message.out || message.media == null) {
            return;
        }
        try {
            TLRPC.MessageMedia media = MessageObject.getMedia(message);
            FileLoader fl = FileLoader.getInstance(account);
            if (fl == null || media == null) {
                return;
            }
            if (media instanceof TLRPC.TL_messageMediaDocument && media.document != null) {
                TLRPC.Document doc = media.document;
                boolean isVoiceOrRound = false;
                if (doc.attributes != null) {
                    for (int i = 0; i < doc.attributes.size(); i++) {
                        TLRPC.DocumentAttribute a = doc.attributes.get(i);
                        if (a instanceof TLRPC.TL_documentAttributeAudio && a.voice) {
                            isVoiceOrRound = true;
                            break;
                        }
                        if (a instanceof TLRPC.TL_documentAttributeVideo && a.round_message) {
                            isVoiceOrRound = true;
                            break;
                        }
                    }
                }
                if (isVoiceOrRound && doc.size > 0 && doc.size <= MAX_PRECACHE_VOICE_BYTES) {
                    File f = fl.getPathToAttach(doc, false);
                    if (f == null || !f.exists()) {
                        fl.loadFile(doc, message, FileLoader.PRIORITY_LOW, 0);
                    }
                }
            } else if (media instanceof TLRPC.TL_messageMediaPhoto && media.photo != null && media.photo.sizes != null && !media.photo.sizes.isEmpty()) {
                TLRPC.PhotoSize size = FileLoader.getClosestPhotoSizeWithSize(media.photo.sizes, 1280);
                if (size != null && !(size instanceof TLRPC.TL_photoStrippedSize) && !(size instanceof TLRPC.TL_photoCachedSize)) {
                    File f = fl.getPathToAttach(size, true);
                    if (f == null || !f.exists()) {
                        fl.loadFile(ImageLocation.getForPhoto(size, media.photo), message, "jpg", FileLoader.PRIORITY_LOW, 1);
                    }
                }
            }
        } catch (Throwable ignore) {
        }
    }

    /**
     * Copies any locally cached voice note, photo, or document for deleted messages into a protected
     * internal vault immune to Telegram's cache eviction and server-side FILE_REFERENCE_EXPIRED errors.
     */
    public static void preserveDeletedMediaAsync(int account, long dialogId, List<Integer> msgIds) {
        if (!SaragramConfig.isAntiDeleteEnabled() || msgIds == null || msgIds.isEmpty()) {
            return;
        }
        final ArrayList<Integer> idsCopy = new ArrayList<>(msgIds);
        MessagesStorage storage = MessagesStorage.getInstance(account);
        if (storage == null) {
            return;
        }
        storage.getStorageQueue().postRunnable(() -> {
            try {
                SQLiteDatabase db = storage.getDatabase();
                if (db == null) {
                    return;
                }
                StringBuilder inList = new StringBuilder();
                for (int i = 0; i < idsCopy.size(); i++) {
                    Integer id = idsCopy.get(i);
                    if (id == null || id <= 0) continue;
                    if (inList.length() > 0) inList.append(',');
                    inList.append(id);
                }
                if (inList.length() == 0) {
                    return;
                }
                String sql = dialogId != 0L
                        ? "SELECT uid, mid, data FROM messages_v2 WHERE uid = " + dialogId + " AND mid IN (" + inList + ")"
                        : "SELECT uid, mid, data FROM messages_v2 WHERE mid IN (" + inList + ")";
                SQLiteCursor cursor = db.queryFinalized(sql);
                while (cursor.next()) {
                    long uid = cursor.longValue(0);
                    int mid = cursor.intValue(1);
                    NativeByteBuffer data = cursor.byteBufferValue(2);
                    if (data == null) continue;
                    try {
                        TLRPC.Message msg = TLRPC.Message.TLdeserialize(data, data.readInt32(false), false);
                        if (msg != null) {
                            msg.id = mid;
                            msg.dialog_id = uid;
                            preserveSingleMessageMedia(account, msg);
                        }
                    } catch (Throwable ignore) {
                    } finally {
                        data.reuse();
                    }
                }
                cursor.dispose();
            } catch (Throwable ignore) {
            }
        });
    }

    private static void preserveSingleMessageMedia(int account, TLRPC.Message msg) {
        if (msg == null || msg.media == null) {
            return;
        }
        FileLoader fl = FileLoader.getInstance(account);
        if (fl == null) {
            return;
        }
        TLRPC.MessageMedia media = MessageObject.getMedia(msg);
        File src = null;
        String ext = ".bin";
        String attachKey = null;

        if (!TextUtils.isEmpty(msg.attachPath)) {
            File ap = new File(msg.attachPath);
            if (ap.exists() && ap.length() > 0) {
                src = ap;
            }
        }
        if (src == null) {
            File normal = fl.getPathToMessage(msg, false, false);
            if (normal != null && normal.exists() && normal.length() > 0) {
                src = normal;
            } else {
                File cached = fl.getPathToMessage(msg, true, false);
                if (cached != null && cached.exists() && cached.length() > 0) {
                    src = cached;
                }
            }
        }

        if (media instanceof TLRPC.TL_messageMediaDocument && media.document != null) {
            attachKey = account + "_doc_" + media.document.id;
            if (src == null) {
                File d1 = fl.getPathToAttach(media.document, false);
                File d2 = fl.getPathToAttach(media.document, true);
                if (d1 != null && d1.exists() && d1.length() > 0) src = d1;
                else if (d2 != null && d2.exists() && d2.length() > 0) src = d2;
            }
            String mime = media.document.mime_type != null ? media.document.mime_type.toLowerCase(Locale.US) : "";
            if (mime.contains("ogg") || mime.contains("opus")) ext = ".ogg";
            else if (mime.contains("mp4")) ext = ".mp4";
            else if (mime.contains("mp3") || mime.contains("mpeg")) ext = ".mp3";
            else if (mime.contains("webp")) ext = ".webp";
            else if (mime.contains("png")) ext = ".png";
            else if (mime.contains("jpeg") || mime.contains("jpg")) ext = ".jpg";
        } else if (media instanceof TLRPC.TL_messageMediaPhoto && media.photo != null) {
            attachKey = account + "_photo_" + media.photo.id;
            ext = ".jpg";
            if (src == null && media.photo.sizes != null) {
                for (int i = media.photo.sizes.size() - 1; i >= 0; i--) {
                    TLRPC.PhotoSize ps = media.photo.sizes.get(i);
                    if (ps == null) continue;
                    File p1 = fl.getPathToAttach(ps, true);
                    File p2 = fl.getPathToAttach(ps, false);
                    if (p1 != null && p1.exists() && p1.length() > 0) {
                        src = p1;
                        break;
                    }
                    if (p2 != null && p2.exists() && p2.length() > 0) {
                        src = p2;
                        break;
                    }
                }
            }
        }

        if (src == null || !src.exists() || src.length() <= 0 || src.length() > MAX_VAULT_FILE_BYTES) {
            return;
        }
        String name = account + "_" + Math.abs(msg.dialog_id) + "_" + msg.id + ext;
        File dst = new File(getVaultDir(), name);
        if (!dst.exists() || dst.length() != src.length()) {
            if (!copyFile(src, dst)) {
                return;
            }
        }
        String savedPath = dst.getAbsolutePath();
        ensureCacheLoaded();
        SharedPreferences mp = getMediaPrefs();
        SharedPreferences.Editor ed = mp != null ? mp.edit() : null;
        String k1 = makeKey(account, msg.dialog_id, msg.id);
        String k2 = makeKey(account, 0L, msg.id);
        mediaPathCache.put(k1, savedPath);
        mediaPathCache.put(k2, savedPath);
        if (ed != null) {
            ed.putString(k1, savedPath);
            ed.putString(k2, savedPath);
            if (attachKey != null) {
                mediaPathCache.put(attachKey, savedPath);
                ed.putString(attachKey, savedPath);
            }
            ed.apply();
        }
    }

    private static boolean copyFile(File src, File dst) {
        try (FileInputStream in = new FileInputStream(src);
             FileOutputStream out = new FileOutputStream(dst)) {
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
            }
            out.flush();
            return true;
        } catch (Throwable ignore) {
            try {
                dst.delete();
            } catch (Throwable ignore2) {
            }
            return false;
        }
    }

    public static File getPreservedMediaFile(int account, TLRPC.Message message) {
        if (!SaragramConfig.isAntiDeleteEnabled() || message == null) {
            return null;
        }
        ensureCacheLoaded();
        String path = mediaPathCache.get(makeKey(account, message.dialog_id, message.id));
        if (TextUtils.isEmpty(path)) {
            path = mediaPathCache.get(makeKey(account, 0L, message.id));
        }
        if (TextUtils.isEmpty(path) && message.media != null) {
            TLRPC.MessageMedia m = MessageObject.getMedia(message);
            if (m instanceof TLRPC.TL_messageMediaDocument && m.document != null) {
                path = mediaPathCache.get(account + "_doc_" + m.document.id);
            } else if (m instanceof TLRPC.TL_messageMediaPhoto && m.photo != null) {
                path = mediaPathCache.get(account + "_photo_" + m.photo.id);
            }
        }
        if (!TextUtils.isEmpty(path)) {
            File f = new File(path);
            if (f.exists() && f.length() > 0) {
                return f;
            }
        }
        return null;
    }

    public static File getPreservedMediaByAttach(int account, TLObject attach) {
        if (!SaragramConfig.isAntiDeleteEnabled() || attach == null) {
            return null;
        }
        ensureCacheLoaded();
        String key = null;
        if (attach instanceof TLRPC.Document) {
            key = account + "_doc_" + ((TLRPC.Document) attach).id;
        } else if (attach instanceof TLRPC.Photo) {
            key = account + "_photo_" + ((TLRPC.Photo) attach).id;
        } else if (attach instanceof TLRPC.PhotoSize) {
            TLRPC.PhotoSize ps = (TLRPC.PhotoSize) attach;
            if (ps.location != null && ps.location.volume_id != 0) {
                key = account + "_photo_" + ps.location.volume_id;
            }
        }
        if (key != null) {
            String path = mediaPathCache.get(key);
            if (!TextUtils.isEmpty(path)) {
                File f = new File(path);
                if (f.exists() && f.length() > 0) {
                    return f;
                }
            }
        }
        return null;
    }

    public static boolean isDeleted(int account, long dialogId, int msgId) {
        if (!SaragramConfig.isAntiDeleteEnabled() || msgId <= 0) {
            return false;
        }
        ensureCacheLoaded();
        if (deletedCache.contains(makeKey(account, dialogId, msgId))) {
            return true;
        }
        // Private/basic-group delete updates arrive with dialogId == 0
        if (dialogId != 0L && deletedCache.contains(makeKey(account, 0L, msgId))) {
            return true;
        }
        return false;
    }

    public static boolean isDeletedStyled(int account, long dialogId, int msgId) {
        return SaragramConfig.isAntiDeleteStyleEnabled() && isDeleted(account, dialogId, msgId);
    }

    public static String getDeletedTagText() {
        String custom = SaragramConfig.getAntiDeleteCustomTag();
        return TextUtils.isEmpty(custom) ? SaragramStrings.get("msg_deleted_tag") : custom;
    }

    public static CharSequence buildStyledDeletedTag() {
        String text = getDeletedTagText();
        if (!SaragramConfig.isAntiDeleteStyleEnabled()) {
            return text;
        }
        int color = SaragramConfig.getAntiDeleteTagColor();
        if (color == 0) {
            return text;
        }
        android.text.SpannableString span = new android.text.SpannableString(text);
        span.setSpan(new android.text.style.ForegroundColorSpan(color), 0, text.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return span;
    }

    public static void recordEdit(int account, long dialogId, int msgId, String oldText, String newText, int editDateSec) {
        if (!SaragramConfig.isSaveEditHistoryEnabled() || msgId <= 0 || TextUtils.isEmpty(oldText)) {
            return;
        }
        if (oldText.equals(newText)) {
            return;
        }
        SharedPreferences p = getEditPrefs();
        if (p == null) {
            return;
        }
        String key = makeKey(account, dialogId, msgId);
        try {
            String existing = p.getString(key, "[]");
            JSONArray arr = new JSONArray(existing);
            if (arr.length() > 0) {
                JSONObject last = arr.optJSONObject(arr.length() - 1);
                if (last != null && oldText.equals(last.optString("text"))) {
                    return;
                }
            }
            JSONObject entry = new JSONObject();
            entry.put("text", oldText);
            entry.put("ts", editDateSec > 0 ? editDateSec * 1000L : System.currentTimeMillis());
            arr.put(entry);
            while (arr.length() > MAX_EDIT_VERSIONS) {
                JSONArray trimmed = new JSONArray();
                for (int i = 1; i < arr.length(); i++) {
                    trimmed.put(arr.get(i));
                }
                arr = trimmed;
            }
            p.edit().putString(key, arr.toString()).apply();
        } catch (Exception ignore) {
        }
    }

    public static boolean hasEditHistory(int account, long dialogId, int msgId) {
        if (msgId <= 0) {
            return false;
        }
        SharedPreferences p = getEditPrefs();
        return p != null && p.contains(makeKey(account, dialogId, msgId));
    }

    public static String formatEditHistoryText(int account, long dialogId, int msgId, String currentText) {
        SharedPreferences p = getEditPrefs();
        if (p == null) {
            return "";
        }
        String raw = p.getString(makeKey(account, dialogId, msgId), null);
        if (TextUtils.isEmpty(raw)) {
            return "";
        }
        try {
            JSONArray arr = new JSONArray(raw);
            if (arr.length() == 0) {
                return "";
            }
            StringBuilder sb = new StringBuilder();
            SimpleDateFormat timeFmt = new SimpleDateFormat("HH:mm:ss", Locale.US);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.optJSONObject(i);
                if (obj == null) {
                    continue;
                }
                long ts = obj.optLong("ts", 0L);
                String dateStr = ts > 0
                        ? (SaragramConfig.isJalaliEnabled()
                            ? JalaliCalendar.formatFullDate(ts) + " " + timeFmt.format(new Date(ts))
                            : LocaleController.getInstance().getFormatterYear().format(ts) + " " + timeFmt.format(new Date(ts)))
                        : "";
                if (sb.length() > 0) {
                    sb.append("\n\n");
                }
                sb.append(SaragramStrings.format("edit_history_version_fmt", i + 1, dateStr));
                sb.append("\n").append(obj.optString("text", ""));
            }
            if (!TextUtils.isEmpty(currentText)) {
                sb.append("\n\n").append(SaragramStrings.get("edit_history_current")).append("\n").append(currentText);
                if (SaragramConfig.isEditDiffViewEnabled() && arr.length() > 0) {
                    JSONObject lastObj = arr.optJSONObject(arr.length() - 1);
                    String lastOld = lastObj != null ? lastObj.optString("text", "") : "";
                    String diff = SaragramChatProTools.buildAccessibleDiff(lastOld, currentText);
                    if (!TextUtils.isEmpty(diff)) {
                        sb.append("\n\n").append(SaragramStrings.isPersian() ? "مقایسه تفاوت تغییرات:\n" : "Edit Diff:\n").append(diff);
                    }
                }
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    public static void showEditHistoryDialog(Context context, BaseFragment fragment, int account, long dialogId, int msgId, String currentText) {
        if (context == null) {
            return;
        }
        String body = formatEditHistoryText(account, dialogId, msgId, currentText);
        if (TextUtils.isEmpty(body)) {
            return;
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle(SaragramStrings.get("edit_history_title"));
        builder.setMessage(body);
        builder.setPositiveButton(SaragramStrings.get("ok"), null);
        if (fragment != null) {
            fragment.showDialog(builder.create());
        } else {
            builder.show();
        }
    }

    public static void clearAll() {
        deletedCache.clear();
        mediaPathCache.clear();
        SharedPreferences dp = getDeletedPrefs();
        if (dp != null) dp.edit().clear().apply();
        SharedPreferences ep = getEditPrefs();
        if (ep != null) ep.edit().clear().apply();
        SharedPreferences mp = getMediaPrefs();
        if (mp != null) mp.edit().clear().apply();
        Utilities.globalQueue.postRunnable(() -> {
            try {
                File dir = getVaultDir();
                File[] files = dir.listFiles();
                if (files != null) {
                    for (File f : files) {
                        f.delete();
                    }
                }
            } catch (Throwable ignore) {
            }
        });
    }
}

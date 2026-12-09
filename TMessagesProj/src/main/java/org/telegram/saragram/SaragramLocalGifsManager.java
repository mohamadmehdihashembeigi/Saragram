package org.telegram.saragram;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.AccountInstance;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Unlimited Local Favorite GIFs vault (stored on device to bypass Telegram's 200 cloud-GIF limit).
 */
public final class SaragramLocalGifsManager {

    private static final String PREFS_NAME = "saragram_local_gifs";
    private static final String KEY_ITEMS = "gifs_json";
    private static final String DIR_NAME = "saragram_local_gifs";

    public static final class LocalGif {
        public final String id;
        public final String label;
        public final String filePath;
        public final String mime;
        public final long savedAt;

        public LocalGif(String id, String label, String filePath, String mime, long savedAt) {
            this.id = id;
            this.label = label;
            this.filePath = filePath;
            this.mime = TextUtils.isEmpty(mime) ? "video/mp4" : mime;
            this.savedAt = savedAt;
        }
    }

    private SaragramLocalGifsManager() {
    }

    private static SharedPreferences getPrefs() {
        Context ctx = ApplicationLoader.applicationContext;
        return ctx == null ? null : ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static List<LocalGif> getAll() {
        List<LocalGif> out = new ArrayList<>();
        SharedPreferences p = getPrefs();
        if (p == null) {
            return out;
        }
        try {
            JSONArray arr = new JSONArray(p.getString(KEY_ITEMS, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                String path = o.optString("path", "");
                if (!TextUtils.isEmpty(path) && new File(path).exists()) {
                    out.add(new LocalGif(
                            o.optString("id", ""),
                            o.optString("label", "GIF"),
                            path,
                            o.optString("mime", "video/mp4"),
                            o.optLong("ts", 0L)
                    ));
                }
            }
        } catch (Throwable ignore) {
        }
        return out;
    }

    private static void saveAll(List<LocalGif> items) {
        SharedPreferences p = getPrefs();
        if (p == null) {
            return;
        }
        JSONArray arr = new JSONArray();
        for (LocalGif g : items) {
            try {
                JSONObject o = new JSONObject();
                o.put("id", g.id);
                o.put("label", g.label);
                o.put("path", g.filePath);
                o.put("mime", g.mime);
                o.put("ts", g.savedAt);
                arr.put(o);
            } catch (Throwable ignore) {
            }
        }
        p.edit().putString(KEY_ITEMS, arr.toString()).apply();
    }

    public static void saveGifMessage(Context context, BaseFragment fragment, int account, MessageObject msg) {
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
        final String mime = (msg.getDocument() != null && !TextUtils.isEmpty(msg.getDocument().mime_type))
                ? msg.getDocument().mime_type : "video/mp4";
        final String ext = mime.contains("gif") ? "gif" : "mp4";
        final String id = "gif_" + System.currentTimeMillis() + "_" + msg.getId();
        String label = !TextUtils.isEmpty(msg.caption) ? msg.caption.toString().trim() : ("GIF #" + msg.getId());
        if (label.length() > 40) {
            label = label.substring(0, 40) + "…";
        }
        final String finalLabel = label;

        Utilities.globalQueue.postRunnable(() -> {
            boolean ok = false;
            try {
                File dir = new File(context.getFilesDir(), DIR_NAME);
                if (!dir.exists()) dir.mkdirs();
                File dst = new File(dir, id + "." + ext);
                try (FileInputStream in = new FileInputStream(source); FileOutputStream out = new FileOutputStream(dst)) {
                    byte[] buf = new byte[16384];
                    int n;
                    while ((n = in.read(buf)) != -1) {
                        out.write(buf, 0, n);
                    }
                    out.flush();
                }
                List<LocalGif> list = getAll();
                list.add(0, new LocalGif(id, finalLabel, dst.getAbsolutePath(), mime, System.currentTimeMillis()));
                saveAll(list);
                ok = true;
            } catch (Throwable ignore) {
            }
            final boolean savedOk = ok;
            AndroidUtilities.runOnUIThread(() -> {
                if (fragment != null) {
                    if (savedOk) {
                        BulletinFactory.of(fragment).createSimpleBulletin(org.telegram.messenger.R.raw.contact_check, SaragramStrings.get("local_gifs_saved")).show();
                    } else {
                        BulletinFactory.of(fragment).createErrorBulletin(SaragramStrings.get("save_voice_failed")).show();
                    }
                }
            });
        });
    }

    public static void remove(String id) {
        List<LocalGif> list = getAll();
        List<LocalGif> keep = new ArrayList<>();
        for (LocalGif g : list) {
            if (g.id.equals(id)) {
                try {
                    new File(g.filePath).delete();
                } catch (Throwable ignore) {
                }
            } else {
                keep.add(g);
            }
        }
        saveAll(keep);
    }

    public static void sendToDialog(int account, long dialogId, LocalGif gif) {
        if (gif == null || dialogId == 0 || TextUtils.isEmpty(gif.filePath) || !new File(gif.filePath).exists()) {
            return;
        }
        SendMessagesHelper.prepareSendingDocument(
                AccountInstance.getInstance(account),
                gif.filePath,
                gif.filePath,
                null,
                null,
                gif.mime,
                dialogId,
                null,
                null,
                null,
                null,
                null,
                true,
                0,
                null,
                null,
                false
        );
    }

    public static void importFromUri(Context context, BaseFragment fragment, Uri uri, Runnable onDone) {
        if (context == null || uri == null) return;
        Utilities.globalQueue.postRunnable(() -> {
            boolean ok = false;
            try {
                String mime = context.getContentResolver().getType(uri);
                if (TextUtils.isEmpty(mime)) mime = "image/gif";
                String ext = mime.contains("mp4") || mime.contains("video") ? "mp4" : "gif";
                String id = "gif_imp_" + System.currentTimeMillis();
                File dir = new File(context.getFilesDir(), DIR_NAME);
                if (!dir.exists()) dir.mkdirs();
                File dst = new File(dir, id + "." + ext);
                long copied = 0L;
                try (InputStream in = context.getContentResolver().openInputStream(uri);
                     FileOutputStream out = new FileOutputStream(dst)) {
                    if (in == null) return;
                    byte[] buf = new byte[16384];
                    int n;
                    while ((n = in.read(buf)) != -1) {
                        out.write(buf, 0, n);
                        copied += n;
                    }
                    out.flush();
                }
                if (copied > 512) {
                    List<LocalGif> list = getAll();
                    list.add(0, new LocalGif(id, "GIF " + (list.size() + 1), dst.getAbsolutePath(), mime, System.currentTimeMillis()));
                    saveAll(list);
                    ok = true;
                } else {
                    dst.delete();
                }
            } catch (Throwable ignore) {
            }
            final boolean imported = ok;
            AndroidUtilities.runOnUIThread(() -> {
                if (imported) {
                    if (onDone != null) onDone.run();
                    if (fragment != null) {
                        BulletinFactory.of(fragment).createSimpleBulletin(R.raw.contact_check, SaragramStrings.get("local_gifs_saved")).show();
                    }
                } else if (fragment != null) {
                    BulletinFactory.of(fragment).createErrorBulletin(SaragramStrings.get("save_voice_failed")).show();
                }
            });
        });
    }

    public static void copyCloudGifs(Context context, BaseFragment fragment, int account, Runnable onDone) {
        if (context == null) return;
        ArrayList<TLRPC.Document> cloudGifs = MediaDataController.getInstance(account).getRecentGifs();
        if (cloudGifs == null || cloudGifs.isEmpty()) {
            if (fragment != null) {
                BulletinFactory.of(fragment).createSimpleBulletin(R.raw.info, SaragramStrings.get("local_gifs_empty")).show();
            }
            return;
        }
        final ArrayList<TLRPC.Document> snapshot = new ArrayList<>(cloudGifs);
        Utilities.globalQueue.postRunnable(() -> {
            int added = 0;
            try {
                File dir = new File(context.getFilesDir(), DIR_NAME);
                if (!dir.exists()) dir.mkdirs();
                List<LocalGif> existing = getAll();
                Set<String> seenIds = new HashSet<>();
                for (LocalGif g : existing) seenIds.add(g.id);
                for (TLRPC.Document doc : snapshot) {
                    if (doc == null) continue;
                    String id = "cloud_" + doc.id;
                    if (seenIds.contains(id)) continue;
                    File src = FileLoader.getInstance(account).getPathToAttach(doc, true);
                    if (src == null || !src.exists() || src.length() < 512) continue;
                    String mime = !TextUtils.isEmpty(doc.mime_type) ? doc.mime_type : "video/mp4";
                    String ext = mime.contains("gif") ? "gif" : "mp4";
                    File dst = new File(dir, id + "." + ext);
                    try (FileInputStream in = new FileInputStream(src); FileOutputStream out = new FileOutputStream(dst)) {
                        byte[] buf = new byte[16384];
                        int n;
                        while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
                    }
                    existing.add(0, new LocalGif(id, "Cloud GIF #" + (existing.size() + 1), dst.getAbsolutePath(), mime, System.currentTimeMillis()));
                    seenIds.add(id);
                    added++;
                }
                if (added > 0) saveAll(existing);
            } catch (Throwable ignore) {
            }
            final int count = added;
            AndroidUtilities.runOnUIThread(() -> {
                if (onDone != null) onDone.run();
                if (fragment != null) {
                    BulletinFactory.of(fragment).createSimpleBulletin(R.raw.contact_check, SaragramStrings.format("local_gifs_copied_fmt", count)).show();
                }
            });
        });
    }
}

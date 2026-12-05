package org.telegram.saragram;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.ApplicationLoader;

import java.util.ArrayList;
import java.util.List;

public final class SaragramBookmarksManager {

    public static final class Bookmark {
        public final long dialogId;
        public final int msgId;
        public final String chatTitle;
        public final String snippet;
        public final long savedAt;

        public Bookmark(long dialogId, int msgId, String chatTitle, String snippet, long savedAt) {
            this.dialogId = dialogId;
            this.msgId = msgId;
            this.chatTitle = chatTitle == null ? "" : chatTitle;
            this.snippet = snippet == null ? "" : snippet;
            this.savedAt = savedAt;
        }
    }

    private static final String PREFS_NAME = "saragram_bookmarks";
    private static final String KEY_ITEMS = "items_json";
    private static final int MAX_BOOKMARKS = 200;

    private static volatile SharedPreferences prefs;

    private SaragramBookmarksManager() {
    }

    private static SharedPreferences getPrefs() {
        if (prefs == null && ApplicationLoader.applicationContext != null) {
            synchronized (SaragramBookmarksManager.class) {
                if (prefs == null) {
                    prefs = ApplicationLoader.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                }
            }
        }
        return prefs;
    }

    public static synchronized List<Bookmark> getAll() {
        List<Bookmark> list = new ArrayList<>();
        SharedPreferences p = getPrefs();
        if (p == null) {
            return list;
        }
        try {
            JSONArray arr = new JSONArray(p.getString(KEY_ITEMS, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                list.add(new Bookmark(
                        o.optLong("d", 0L),
                        o.optInt("m", 0),
                        o.optString("t", ""),
                        o.optString("s", ""),
                        o.optLong("ts", 0L)
                ));
            }
        } catch (Exception ignore) {
        }
        return list;
    }

    public static synchronized boolean isBookmarked(long dialogId, int msgId) {
        for (Bookmark b : getAll()) {
            if (b.dialogId == dialogId && b.msgId == msgId) {
                return true;
            }
        }
        return false;
    }

    public static synchronized boolean toggle(long dialogId, int msgId, String chatTitle, String snippet) {
        if (dialogId == 0 || msgId <= 0) {
            return false;
        }
        List<Bookmark> list = getAll();
        for (int i = 0; i < list.size(); i++) {
            Bookmark b = list.get(i);
            if (b.dialogId == dialogId && b.msgId == msgId) {
                list.remove(i);
                saveAll(list);
                return false;
            }
        }
        String cleanSnippet = snippet == null ? "" : snippet.replace('\n', ' ').trim();
        if (cleanSnippet.length() > 140) {
            cleanSnippet = cleanSnippet.substring(0, 140) + "...";
        }
        if (TextUtils.isEmpty(cleanSnippet)) {
            cleanSnippet = SaragramStrings.get("bookmark_media_fallback");
        }
        list.add(0, new Bookmark(dialogId, msgId, chatTitle, cleanSnippet, System.currentTimeMillis()));
        while (list.size() > MAX_BOOKMARKS) {
            list.remove(list.size() - 1);
        }
        saveAll(list);
        return true;
    }

    public static synchronized void remove(long dialogId, int msgId) {
        List<Bookmark> list = getAll();
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).dialogId == dialogId && list.get(i).msgId == msgId) {
                list.remove(i);
                saveAll(list);
                return;
            }
        }
    }

    private static void saveAll(List<Bookmark> list) {
        SharedPreferences p = getPrefs();
        if (p == null) {
            return;
        }
        JSONArray arr = new JSONArray();
        try {
            for (Bookmark b : list) {
                JSONObject o = new JSONObject();
                o.put("d", b.dialogId);
                o.put("m", b.msgId);
                o.put("t", b.chatTitle);
                o.put("s", b.snippet);
                o.put("ts", b.savedAt);
                arr.put(o);
            }
            p.edit().putString(KEY_ITEMS, arr.toString()).apply();
        } catch (Exception ignore) {
        }
    }
}

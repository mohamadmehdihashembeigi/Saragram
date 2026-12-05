package org.telegram.saragram;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.ApplicationLoader;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Built-in offline Quick Notes & To-Do checklist storage with pin, search, and TXT export.
 */
public final class SaragramQuickNotesManager {

    private static final String PREFS_NAME = "saragram_quick_notes";
    private static final String KEY_NOTES = "notes_json";

    public static final class NoteItem {
        public final String id;
        public String title;
        public String body;
        public boolean isTodo;
        public boolean done;
        public boolean pinned;
        public long updatedAt;

        public NoteItem(String id, String title, String body, boolean isTodo, boolean done, boolean pinned, long updatedAt) {
            this.id = id;
            this.title = title == null ? "" : title;
            this.body = body == null ? "" : body;
            this.isTodo = isTodo;
            this.done = done;
            this.pinned = pinned;
            this.updatedAt = updatedAt;
        }
    }

    private SaragramQuickNotesManager() {
    }

    private static SharedPreferences getPrefs() {
        Context ctx = ApplicationLoader.applicationContext;
        return ctx == null ? null : ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static List<NoteItem> getAll() {
        List<NoteItem> out = new ArrayList<>();
        SharedPreferences p = getPrefs();
        if (p == null) {
            return out;
        }
        try {
            JSONArray arr = new JSONArray(p.getString(KEY_NOTES, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                out.add(new NoteItem(
                        o.optString("id", String.valueOf(i)),
                        o.optString("t", ""),
                        o.optString("b", ""),
                        o.optBoolean("td", false),
                        o.optBoolean("dn", false),
                        o.optBoolean("pn", false),
                        o.optLong("ts", 0L)
                ));
            }
        } catch (Throwable ignore) {
        }
        Collections.sort(out, (a, b) -> {
            if (a.pinned != b.pinned) return a.pinned ? -1 : 1;
            return Long.compare(b.updatedAt, a.updatedAt);
        });
        return out;
    }

    private static void saveAll(List<NoteItem> items) {
        SharedPreferences p = getPrefs();
        if (p == null) {
            return;
        }
        JSONArray arr = new JSONArray();
        for (NoteItem n : items) {
            try {
                JSONObject o = new JSONObject();
                o.put("id", n.id);
                o.put("t", n.title);
                o.put("b", n.body);
                o.put("td", n.isTodo);
                o.put("dn", n.done);
                o.put("pn", n.pinned);
                o.put("ts", n.updatedAt);
                arr.put(o);
            } catch (Throwable ignore) {
            }
        }
        p.edit().putString(KEY_NOTES, arr.toString()).apply();
    }

    public static void addOrUpdate(String existingId, String title, String body, boolean isTodo, boolean pinned) {
        if (TextUtils.isEmpty(title) && TextUtils.isEmpty(body)) {
            return;
        }
        List<NoteItem> list = getAll();
        long now = System.currentTimeMillis();
        String safeTitle = TextUtils.isEmpty(title) ? (body.length() > 32 ? body.substring(0, 32) + "…" : body) : title.trim();
        if (!TextUtils.isEmpty(existingId)) {
            for (NoteItem n : list) {
                if (existingId.equals(n.id)) {
                    n.title = safeTitle;
                    n.body = body == null ? "" : body.trim();
                    n.isTodo = isTodo;
                    n.pinned = pinned;
                    n.updatedAt = now;
                    saveAll(list);
                    return;
                }
            }
        }
        String newId = "n_" + now;
        list.add(0, new NoteItem(newId, safeTitle, body == null ? "" : body.trim(), isTodo, false, pinned, now));
        saveAll(list);
    }

    public static void toggleDone(String id) {
        List<NoteItem> list = getAll();
        for (NoteItem n : list) {
            if (n.id.equals(id)) {
                n.done = !n.done;
                n.updatedAt = System.currentTimeMillis();
                break;
            }
        }
        saveAll(list);
    }

    public static void togglePin(String id) {
        List<NoteItem> list = getAll();
        for (NoteItem n : list) {
            if (n.id.equals(id)) {
                n.pinned = !n.pinned;
                break;
            }
        }
        saveAll(list);
    }

    public static void delete(String id) {
        List<NoteItem> list = getAll();
        List<NoteItem> keep = new ArrayList<>();
        for (NoteItem n : list) {
            if (!n.id.equals(id)) {
                keep.add(n);
            }
        }
        saveAll(keep);
    }

    public static String exportAllToText() {
        List<NoteItem> list = getAll();
        StringBuilder sb = new StringBuilder();
        sb.append("=== ").append(SaragramStrings.get("quick_notes_title")).append(" ===\n\n");
        for (NoteItem n : list) {
            if (n.isTodo) {
                sb.append(n.done ? "[x] " : "[ ] ");
            }
            if (n.pinned) {
                sb.append("* ");
            }
            sb.append(n.title).append("\n");
            if (!TextUtils.isEmpty(n.body)) {
                sb.append(n.body).append("\n");
            }
            sb.append("\n");
        }
        return sb.toString();
    }

    public static String buildExportFileName() {
        int[] today = JalaliCalendar.fromMillis(System.currentTimeMillis());
        return String.format(Locale.US, "Saragram_Notes_%04d-%02d-%02d.txt", today[0], today[1], today[2]);
    }
}

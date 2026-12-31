package org.telegram.saragram;

import org.telegram.tlgen.*;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Tracks local snapshots of contact names, usernames, and bios to show change history on profile visit.
 */
public final class SaragramContactTracker {

    private static final String PREFS_NAME = "saragram_contact_tracker";
    private static final int MAX_HISTORY = 30;

    private SaragramContactTracker() {
    }

    private static SharedPreferences getPrefs() {
        Context ctx = ApplicationLoader.applicationContext;
        return ctx == null ? null : ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static String recordSnapshot(TLGen_User user, String bio) {
        if (!SaragramConfig.isContactChangeTrackerEnabled() || user == null || user.id == 0 || user.self) {
            return null;
        }
        SharedPreferences p = getPrefs();
        if (p == null) {
            return null;
        }
        String keySnap = "snap_" + user.id;
        String keyHist = "hist_" + user.id;

        String name = UserObject.getUserName(user);
        String username = UserObject.getPublicUsername(user);
        if (username == null) username = "";
        String cleanBio = bio == null ? "" : bio.trim();

        String prevJson = p.getString(keySnap, null);
        String diffSummary = null;
        if (prevJson != null) {
            try {
                JSONObject prev = new JSONObject(prevJson);
                String prevName = prev.optString("name", "");
                String prevUser = prev.optString("user", "");
                String prevBio = prev.optString("bio", "");

                List<String> changes = new ArrayList<>();
                if (!TextUtils.isEmpty(prevName) && !TextUtils.isEmpty(name) && !prevName.equals(name)) {
                    changes.add((SaragramStrings.isPersian() ? "نام: " : "Name: ") + prevName + " -> " + name);
                }
                if (!prevUser.equals(username) && (!prevUser.isEmpty() || !username.isEmpty())) {
                    changes.add((SaragramStrings.isPersian() ? "یوزرنیم: " : "Username: ")
                            + (prevUser.isEmpty() ? "-" : "@" + prevUser)
                            + " -> " + (username.isEmpty() ? "-" : "@" + username));
                }
                if (bio != null && !prevBio.equals(cleanBio) && (!prevBio.isEmpty() || !cleanBio.isEmpty())) {
                    changes.add((SaragramStrings.isPersian() ? "بیو: " : "Bio: ")
                            + (prevBio.isEmpty() ? "-" : prevBio) + " -> " + (cleanBio.isEmpty() ? "-" : cleanBio));
                }
                if (!changes.isEmpty()) {
                    diffSummary = TextUtils.join(" | ", changes);
                    appendHistory(p, keyHist, diffSummary);
                }
            } catch (Throwable ignore) {
            }
        }

        try {
            JSONObject cur = new JSONObject();
            cur.put("name", name == null ? "" : name);
            cur.put("user", username);
            if (bio != null) {
                cur.put("bio", cleanBio);
            } else if (prevJson != null) {
                cur.put("bio", new JSONObject(prevJson).optString("bio", ""));
            }
            p.edit().putString(keySnap, cur.toString()).apply();
        } catch (Throwable ignore) {
        }
        return diffSummary;
    }

    private static void appendHistory(SharedPreferences p, String keyHist, String diff) {
        try {
            JSONArray arr = new JSONArray(p.getString(keyHist, "[]"));
            JSONObject entry = new JSONObject();
            entry.put("ts", System.currentTimeMillis());
            entry.put("diff", diff);
            JSONArray next = new JSONArray();
            next.put(entry);
            for (int i = 0; i < Math.min(arr.length(), MAX_HISTORY - 1); i++) {
                next.put(arr.get(i));
            }
            p.edit().putString(keyHist, next.toString()).apply();
        } catch (Throwable ignore) {
        }
    }

    public static List<String> getHistory(long userId) {
        List<String> out = new ArrayList<>();
        SharedPreferences p = getPrefs();
        if (p == null || userId == 0) {
            return out;
        }
        try {
            JSONArray arr = new JSONArray(p.getString("hist_" + userId, "[]"));
            SimpleDateFormat tf = new SimpleDateFormat("HH:mm", Locale.US);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                long ts = o.optLong("ts", 0L);
                String diff = o.optString("diff", "");
                String dateStr = SaragramConfig.isJalaliEnabled()
                        ? JalaliCalendar.formatFullDate(ts)
                        : new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date(ts));
                String timeStr = tf.format(new Date(ts));
                if (SaragramStrings.isPersian()) {
                    timeStr = SaragramStrings.toPersianDigits(timeStr);
                }
                out.add(dateStr + " (" + timeStr + ")\n" + diff);
            }
        } catch (Throwable ignore) {
        }
        return out;
    }

    public static void showHistoryDialog(Context context, BaseFragment fragment, long userId) {
        if (context == null) {
            return;
        }
        List<String> items = getHistory(userId);
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle(SaragramStrings.get("contact_history_title"));
        if (items.isEmpty()) {
            builder.setMessage(SaragramStrings.get("contact_history_empty"));
        } else {
            builder.setMessage(TextUtils.join("\n\n", items));
        }
        builder.setPositiveButton(SaragramStrings.get("ok"), null);
        if (fragment != null) {
            fragment.showDialog(builder.create());
        } else {
            builder.show();
        }
    }
}

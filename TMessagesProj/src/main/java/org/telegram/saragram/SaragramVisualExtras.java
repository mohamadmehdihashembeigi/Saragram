package org.telegram.saragram;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;

import java.util.ArrayList;
import java.util.List;

/**
 * Visual & Organization extras for Saragram 2.0.0:
 * - Feature #32: Per-Chat Custom Accent Color
 * - Feature #38: Local Color Tags on Chats + Filter
 * - Feature #39: Recent 10 Chats Quick-Switcher Manager
 */
public final class SaragramVisualExtras {

    private static final String PREFS = "saragram_visual_extras";
    private static final String KEY_RECENT_JSON = "recent_chats_v2";

    public static final int[] TAG_COLORS = new int[]{
            0,          // 0 = None
            0xFFEF4444, // 1 = Red
            0xFFF97316, // 2 = Orange
            0xFFEAB308, // 3 = Yellow
            0xFF22C55E, // 4 = Green
            0xFF3B82F6, // 5 = Blue
            0xFFA855F7, // 6 = Purple
            0xFFEC4899  // 7 = Pink
    };

    public static final class RecentChat {
        public final long dialogId;
        public final String title;

        public RecentChat(long dialogId, String title) {
            this.dialogId = dialogId;
            this.title = title;
        }
    }

    private SaragramVisualExtras() {
    }

    private static SharedPreferences prefs() {
        Context ctx = ApplicationLoader.applicationContext;
        return ctx == null ? null : ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    // --- Feature #32: Per-Chat Custom Accent Color ---
    public static int getChatAccentColor(long dialogId) {
        SharedPreferences p = prefs();
        return p == null ? 0 : p.getInt("accent_" + dialogId, 0);
    }

    public static void setChatAccentColor(long dialogId, int color) {
        SharedPreferences p = prefs();
        if (p == null) return;
        if (color == 0) {
            p.edit().remove("accent_" + dialogId).apply();
        } else {
            p.edit().putInt("accent_" + dialogId, color).apply();
        }
    }

    public static void showChatAccentPicker(Context context, BaseFragment fragment, long dialogId, Runnable onChanged) {
        if (context == null || dialogId == 0) return;
        boolean fa = SaragramStrings.isPersian();
        CharSequence[] names = fa
                ? new CharSequence[]{"پیش‌فرض تم", "آبی اقیانوسی", "بنفش سلطنتی", "سبز زمردی", "قرمز یاقوتی", "نارنجی گرم", "صورتی مدرن", "مشکی ذغالی"}
                : new CharSequence[]{"Theme Default", "Ocean Blue", "Royal Purple", "Emerald Green", "Ruby Red", "Warm Orange", "Modern Pink", "Charcoal"};
        int[] colors = {0, 0xFF0284C7, 0xFF7C3AED, 0xFF059669, 0xFFDC2626, 0xFFEA580C, 0xFFDB2777, 0xFF1F2937};
        AlertDialog.Builder b = new AlertDialog.Builder(context);
        b.setTitle(SaragramStrings.get("v2_per_chat_accent_action"));
        b.setItems(names, (d, w) -> {
            setChatAccentColor(dialogId, colors[w]);
            if (onChanged != null) onChanged.run();
        });
        b.setNegativeButton(SaragramStrings.get("cancel"), null);
        if (fragment != null) fragment.showDialog(b.create()); else b.show();
    }

    // --- Feature #38: Local Color Tags ---
    public static int getChatColorTagIndex(long dialogId) {
        SharedPreferences p = prefs();
        return p == null ? 0 : p.getInt("tag_" + dialogId, 0);
    }

    public static int getChatColorTagArgb(long dialogId) {
        int idx = getChatColorTagIndex(dialogId);
        return (idx > 0 && idx < TAG_COLORS.length) ? TAG_COLORS[idx] : 0;
    }

    public static void setChatColorTagIndex(long dialogId, int idx) {
        SharedPreferences p = prefs();
        if (p == null) return;
        if (idx <= 0 || idx >= TAG_COLORS.length) {
            p.edit().remove("tag_" + dialogId).apply();
        } else {
            p.edit().putInt("tag_" + dialogId, idx).apply();
        }
    }

    public static void showColorTagPicker(Context context, BaseFragment fragment, long dialogId, Runnable onChanged) {
        if (context == null || dialogId == 0) return;
        boolean fa = SaragramStrings.isPersian();
        CharSequence[] names = fa
                ? new CharSequence[]{"بدون برچسب", "قرمز (فوری)", "نارنجی (کاری)", "زرد (مهم)", "سبز (خانواده)", "آبی (دوستان)", "بنفش (آموزشی)", "صورتی (شخصی)"}
                : new CharSequence[]{"No Tag", "Red (Urgent)", "Orange (Work)", "Yellow (Important)", "Green (Family)", "Blue (Friends)", "Purple (Study)", "Pink (Personal)"};
        AlertDialog.Builder b = new AlertDialog.Builder(context);
        b.setTitle(SaragramStrings.get("v2_color_tags_action"));
        b.setItems(names, (d, w) -> {
            setChatColorTagIndex(dialogId, w);
            if (onChanged != null) onChanged.run();
        });
        b.setNegativeButton(SaragramStrings.get("cancel"), null);
        if (fragment != null) fragment.showDialog(b.create()); else b.show();
    }

    // --- Feature #39: Recent 10 Chats Quick-Switcher ---
    public static synchronized void recordOpenedChat(long dialogId, String title) {
        if (dialogId == 0 || TextUtils.isEmpty(title)) return;
        List<RecentChat> list = getRecentChats();
        list.removeIf(c -> c.dialogId == dialogId);
        list.add(0, new RecentChat(dialogId, title.trim()));
        while (list.size() > 10) {
            list.remove(list.size() - 1);
        }
        SharedPreferences p = prefs();
        if (p == null) return;
        JSONArray arr = new JSONArray();
        for (RecentChat c : list) {
            try {
                JSONObject o = new JSONObject();
                o.put("id", c.dialogId);
                o.put("t", c.title);
                arr.put(o);
            } catch (Throwable ignore) {
            }
        }
        p.edit().putString(KEY_RECENT_JSON, arr.toString()).apply();
    }

    public static synchronized List<RecentChat> getRecentChats() {
        List<RecentChat> out = new ArrayList<>();
        SharedPreferences p = prefs();
        if (p == null) return out;
        try {
            JSONArray arr = new JSONArray(p.getString(KEY_RECENT_JSON, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o != null && o.optLong("id", 0) != 0) {
                    out.add(new RecentChat(o.optLong("id"), o.optString("t", "")));
                }
            }
        } catch (Throwable ignore) {
        }
        return out;
    }
}

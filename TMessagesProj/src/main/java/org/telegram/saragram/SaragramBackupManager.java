package org.telegram.saragram;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.Map;

public final class SaragramBackupManager {

    private static final String PREFS_NAME = "saragram_config";

    private SaragramBackupManager() {
    }

    public static boolean exportToUri(Context context, Uri uri) {
        if (context == null || uri == null) {
            return false;
        }
        try {
            SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            Map<String, ?> all = prefs.getAll();
            JSONObject entries = new JSONObject();
            for (Map.Entry<String, ?> entry : all.entrySet()) {
                String key = entry.getKey();
                Object val = entry.getValue();
                if (key == null || val == null || "last_update_check".equals(key)) {
                    continue;
                }
                JSONObject typed = new JSONObject();
                if (val instanceof Boolean) {
                    typed.put("t", "b");
                    typed.put("v", val);
                } else if (val instanceof Integer) {
                    typed.put("t", "i");
                    typed.put("v", val);
                } else if (val instanceof Long) {
                    typed.put("t", "l");
                    typed.put("v", val);
                } else if (val instanceof Float) {
                    typed.put("t", "f");
                    typed.put("v", ((Float) val).doubleValue());
                } else if (val instanceof String) {
                    typed.put("t", "s");
                    typed.put("v", val);
                } else {
                    continue;
                }
                entries.put(key, typed);
            }
            JSONObject root = new JSONObject();
            root.put("app", "Saragram");
            root.put("schema", 1);
            root.put("exportedAt", System.currentTimeMillis());
            root.put("prefs", entries);

            byte[] bytes = root.toString(2).getBytes(StandardCharsets.UTF_8);
            try (OutputStream out = context.getContentResolver().openOutputStream(uri)) {
                if (out == null) {
                    return false;
                }
                out.write(bytes);
                out.flush();
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean importFromUri(Context context, Uri uri) {
        if (context == null || uri == null) {
            return false;
        }
        try {
            ByteArrayOutputStream raw = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int total = 0;
            try (InputStream in = context.getContentResolver().openInputStream(uri)) {
                if (in == null) {
                    return false;
                }
                int n;
                while ((n = in.read(buf)) != -1) {
                    raw.write(buf, 0, n);
                    total += n;
                    if (total > 512 * 1024) {
                        return false;
                    }
                }
            }
            JSONObject root = new JSONObject(new String(raw.toByteArray(), StandardCharsets.UTF_8));
            if (!"Saragram".equals(root.optString("app"))) {
                return false;
            }
            JSONObject entries = root.optJSONObject("prefs");
            if (entries == null) {
                return false;
            }
            SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            SharedPreferences.Editor editor = prefs.edit();
            Iterator<String> keys = entries.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                JSONObject typed = entries.optJSONObject(key);
                if (typed == null) {
                    continue;
                }
                String type = typed.optString("t", "");
                switch (type) {
                    case "b":
                        editor.putBoolean(key, typed.optBoolean("v", false));
                        break;
                    case "i":
                        editor.putInt(key, typed.optInt("v", 0));
                        break;
                    case "l":
                        editor.putLong(key, typed.optLong("v", 0L));
                        break;
                    case "f":
                        editor.putFloat(key, (float) typed.optDouble("v", 0.0));
                        break;
                    case "s":
                        editor.putString(key, typed.optString("v", ""));
                        break;
                    default:
                        break;
                }
            }
            editor.apply();
            SaragramFontManager.invalidateCache();
            AndroidUtilities.clearSaragramTypefaceCache();
            SaragramConfig.bumpAccessibilityVersion();
            LocaleController.getInstance().recreateFormatters();
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}

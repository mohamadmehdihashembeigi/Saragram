package org.telegram.saragram;

import android.content.Context;
import android.database.Cursor;
import android.graphics.Typeface;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.text.TextUtils;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

public final class SaragramFontManager {

    private static final String CUSTOM_FONT_FILENAME = "saragram_custom_font.ttf";
    private static final long MAX_FONT_BYTES = 16L * 1024L * 1024L;

    private static final ConcurrentHashMap<String, Typeface> CACHE = new ConcurrentHashMap<>();

    private SaragramFontManager() {
    }

    public static void invalidateCache() {
        CACHE.clear();
    }

    public static Typeface resolveTypeface(String assetPath) {
        int mode = SaragramConfig.getFontMode();
        int weightMode = SaragramConfig.getFontWeightMode();
        if (mode == SaragramConfig.FONT_DEFAULT && weightMode == SaragramConfig.FONT_WEIGHT_NORMAL) {
            return null;
        }
        String path = assetPath == null ? "" : assetPath.toLowerCase(Locale.US);
        if (path.contains("mono")) {
            return Typeface.MONOSPACE;
        }
        boolean bold = path.contains("medium") || path.contains("bold") || weightMode == SaragramConfig.FONT_WEIGHT_BOLD;
        boolean italic = path.contains("italic");
        int style = (bold && italic) ? Typeface.BOLD_ITALIC
                : (bold ? Typeface.BOLD : (italic ? Typeface.ITALIC : Typeface.NORMAL));

        if (mode == SaragramConfig.FONT_DEFAULT || mode == SaragramConfig.FONT_SYSTEM) {
            Typeface base = Typeface.DEFAULT;
            return applyWeight(base, bold, italic, style, weightMode);
        }

        String cacheKey = mode + ":" + style + ":" + weightMode;
        Typeface cached = CACHE.get(cacheKey);
        if (cached != null) {
            return cached;
        }

        Typeface loaded = loadForMode(mode, bold, italic, style);
        if (loaded != null) {
            if (weightMode == SaragramConfig.FONT_WEIGHT_MEDIUM && !bold) {
                loaded = applyWeight(loaded, false, italic, style, weightMode);
            }
            CACHE.put(cacheKey, loaded);
        }
        return loaded;
    }

    private static Typeface applyWeight(Typeface base, boolean bold, boolean italic, int style, int weightMode) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            int w = bold ? 700 : (weightMode == SaragramConfig.FONT_WEIGHT_MEDIUM ? 500 : 400);
            try {
                return Typeface.create(base, w, italic);
            } catch (Throwable ignore) {
            }
        }
        if (bold && italic) {
            return Typeface.create(base, Typeface.BOLD_ITALIC);
        } else if (bold || weightMode == SaragramConfig.FONT_WEIGHT_MEDIUM) {
            return Typeface.create(base, Typeface.BOLD);
        } else if (italic) {
            return Typeface.create(base, Typeface.ITALIC);
        }
        return base;
    }

    private static Typeface loadForMode(int mode, boolean bold, boolean italic, int style) {
        Context context = ApplicationLoader.applicationContext;
        if (context == null) {
            return null;
        }
        try {
            if (mode == SaragramConfig.FONT_CUSTOM) {
                File customFile = getCustomFontFile(context);
                if (!customFile.exists() || customFile.length() < 1024) {
                    return null;
                }
                Typeface base = CACHE.get("custom_base");
                if (base == null) {
                    base = Typeface.createFromFile(customFile);
                    if (base != null) {
                        CACHE.put("custom_base", base);
                    }
                }
                if (base == null) {
                    return null;
                }
                return style == Typeface.NORMAL ? base : Typeface.create(base, style);
            }

            String assetName = getBundledAsset(mode, bold);
            if (assetName == null) {
                return null;
            }
            Typeface base = Typeface.createFromAsset(context.getAssets(), assetName);
            if (base == null) {
                return null;
            }
            return italic ? Typeface.create(base, bold ? Typeface.BOLD_ITALIC : Typeface.ITALIC) : base;
        } catch (Throwable e) {
            FileLog.e("SaragramFontManager failed loading font mode " + mode, e);
            return null;
        }
    }

    private static String getBundledAsset(int mode, boolean bold) {
        switch (mode) {
            case SaragramConfig.FONT_VAZIRMATN:
                return bold ? "fonts/saragram_vazirmatn_bold.ttf" : "fonts/saragram_vazirmatn_regular.ttf";
            case SaragramConfig.FONT_SAHEL:
                return bold ? "fonts/saragram_sahel_bold.ttf" : "fonts/saragram_sahel_regular.ttf";
            case SaragramConfig.FONT_ESTEDAD:
                return bold ? "fonts/saragram_estedad_bold.ttf" : "fonts/saragram_estedad_regular.ttf";
            case SaragramConfig.FONT_SHABNAM:
                return bold ? "fonts/saragram_shabnam_bold.ttf" : "fonts/saragram_shabnam_regular.ttf";
            default:
                return null;
        }
    }

    public static File getCustomFontFile(Context context) {
        return new File(context.getFilesDir(), CUSTOM_FONT_FILENAME);
    }

    public static boolean hasCustomFont(Context context) {
        if (context == null) {
            return false;
        }
        File f = getCustomFontFile(context);
        return f.exists() && f.length() >= 1024;
    }

    public static boolean importCustomFont(Context context, Uri uri) {
        if (context == null || uri == null) {
            return false;
        }
        File tempFile = new File(context.getFilesDir(), CUSTOM_FONT_FILENAME + ".tmp");
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) {
                return false;
            }
            byte[] header = new byte[4];
            int hRead = in.read(header);
            if (hRead < 4 || !isSupportedFontHeader(header)) {
                return false;
            }
            long total = hRead;
            try (FileOutputStream out = new FileOutputStream(tempFile)) {
                out.write(header, 0, hRead);
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) != -1) {
                    total += n;
                    if (total > MAX_FONT_BYTES) {
                        tempFile.delete();
                        return false;
                    }
                    out.write(buf, 0, n);
                }
            }
            Typeface test = Typeface.createFromFile(tempFile);
            if (test == null) {
                tempFile.delete();
                return false;
            }
            File target = getCustomFontFile(context);
            if (target.exists()) {
                target.delete();
            }
            if (!tempFile.renameTo(target)) {
                tempFile.delete();
                return false;
            }
            String displayName = queryDisplayName(context, uri);
            if (TextUtils.isEmpty(displayName)) {
                displayName = SaragramStrings.get("font_custom");
            }
            SaragramConfig.setCustomFontName(displayName);
            SaragramConfig.setFontMode(SaragramConfig.FONT_CUSTOM);
            return true;
        } catch (Throwable e) {
            FileLog.e("SaragramFontManager importCustomFont failed", e);
            if (tempFile.exists()) {
                tempFile.delete();
            }
            return false;
        }
    }

    private static boolean isSupportedFontHeader(byte[] h) {
        // TrueType (00 01 00 00 / "true"), OpenType ("OTTO"), or TrueType Collection ("ttcf")
        if (h[0] == 0x00 && h[1] == 0x01 && h[2] == 0x00 && h[3] == 0x00) {
            return true;
        }
        String tag = new String(h, 0, 4);
        return "OTTO".equals(tag) || "true".equals(tag) || "ttcf".equals(tag);
    }

    private static String queryDisplayName(Context context, Uri uri) {
        try (Cursor cursor = context.getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) {
                    String name = cursor.getString(idx);
                    if (!TextUtils.isEmpty(name)) {
                        return name;
                    }
                }
            }
        } catch (Throwable ignore) {
        }
        String last = uri.getLastPathSegment();
        return TextUtils.isEmpty(last) ? "" : last;
    }

    public static String getCurrentFontLabel() {
        switch (SaragramConfig.getFontMode()) {
            case SaragramConfig.FONT_SYSTEM:
                return SaragramStrings.get("font_system");
            case SaragramConfig.FONT_VAZIRMATN:
                return SaragramStrings.get("font_vazirmatn");
            case SaragramConfig.FONT_SAHEL:
                return SaragramStrings.get("font_sahel");
            case SaragramConfig.FONT_ESTEDAD:
                return SaragramStrings.get("font_estedad");
            case SaragramConfig.FONT_SHABNAM:
                return SaragramStrings.get("font_shabnam");
            case SaragramConfig.FONT_CUSTOM:
                String name = SaragramConfig.getCustomFontName();
                return TextUtils.isEmpty(name) ? SaragramStrings.get("font_custom") : name;
            default:
                return SaragramStrings.get("font_default");
        }
    }
}

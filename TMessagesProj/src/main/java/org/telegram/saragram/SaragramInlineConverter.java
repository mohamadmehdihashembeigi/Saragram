package org.telegram.saragram;

import android.text.TextUtils;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Smart inline converter for Jalali/Gregorian dates and common units right inside the chat composer.
 * Examples:
 *   =1405/01/01   -> 2026-03-21 (۱ فروردین ۱۴۰۵)
 *   =2026-03-21   -> 1405/01/01
 *   =10km to m    -> 10 km = 10000 m
 *   =100c to f    -> 100 °C = 212 °F
 *   =2gb to mb    -> 2 GB = 2048 MB
 */
public final class SaragramInlineConverter {

    private static final Pattern DATE_PATTERN = Pattern.compile("^=\\s*(\\d{4})[/\\-.](\\d{1,2})[/\\-.](\\d{1,2})\\s*$");
    private static final Pattern UNIT_PATTERN = Pattern.compile("^=\\s*([+-]?\\d+(?:\\.\\d+)?)\\s*([a-zA-Z]+)\\s+(?:to|in|به)\\s+([a-zA-Z]+)\\s*$", Pattern.CASE_INSENSITIVE);

    private SaragramInlineConverter() {
    }

    public static String tryConvert(String raw) {
        if (!SaragramConfig.isInlineConverterEnabled() || TextUtils.isEmpty(raw)) {
            return null;
        }
        String text = raw.trim()
                .replace('۰', '0').replace('۱', '1').replace('۲', '2').replace('۳', '3').replace('۴', '4')
                .replace('۵', '5').replace('۶', '6').replace('۷', '7').replace('۸', '8').replace('۹', '9');
        if (!text.startsWith("=")) {
            return null;
        }
        Matcher dm = DATE_PATTERN.matcher(text);
        if (dm.matches()) {
            try {
                int y = Integer.parseInt(dm.group(1));
                int m = Integer.parseInt(dm.group(2));
                int d = Integer.parseInt(dm.group(3));
                if (y >= 1200 && y <= 1599 && m >= 1 && m <= 12 && d >= 1 && d <= 31) {
                    int[] g = JalaliCalendar.jalaliToGregorian(y, m, d);
                    return String.format(Locale.US, "%04d/%02d/%02d = %04d-%02d-%02d", y, m, d, g[0], g[1], g[2]);
                } else if (y >= 1900 && y <= 2200 && m >= 1 && m <= 12 && d >= 1 && d <= 31) {
                    int[] j = JalaliCalendar.gregorianToJalali(y, m, d);
                    return String.format(Locale.US, "%04d-%02d-%02d = %04d/%02d/%02d", y, m, d, j[0], j[1], j[2]);
                }
            } catch (Throwable ignore) {
            }
        }
        Matcher um = UNIT_PATTERN.matcher(text);
        if (um.matches()) {
            try {
                double val = Double.parseDouble(um.group(1));
                String from = um.group(2).toLowerCase(Locale.ROOT);
                String to = um.group(3).toLowerCase(Locale.ROOT);
                Double res = convertUnits(val, from, to);
                if (res != null) {
                    String formatted = Math.abs(res - Math.rint(res)) < 1e-6
                            ? String.format(Locale.US, "%.0f", res)
                            : String.format(Locale.US, "%.4f", res).replaceAll("0+$", "").replaceAll("\\.$", "");
                    return um.group(1) + " " + from.toUpperCase(Locale.ROOT) + " = " + formatted + " " + to.toUpperCase(Locale.ROOT);
                }
            } catch (Throwable ignore) {
            }
        }
        return null;
    }

    private static Double convertUnits(double v, String f, String t) {
        if (f.equals(t)) return v;
        // Temperature
        if (f.equals("c") && t.equals("f")) return v * 9.0 / 5.0 + 32.0;
        if (f.equals("f") && t.equals("c")) return (v - 32.0) * 5.0 / 9.0;
        if (f.equals("c") && t.equals("k")) return v + 273.15;
        if (f.equals("k") && t.equals("c")) return v - 273.15;

        // Length (base: meter)
        Double lmF = lengthToMeters(f);
        Double lmT = lengthToMeters(t);
        if (lmF != null && lmT != null) return v * lmF / lmT;

        // Mass (base: gram)
        Double gF = massToGrams(f);
        Double gT = massToGrams(t);
        if (gF != null && gT != null) return v * gF / gT;

        // Data (base: byte)
        Double bF = dataToBytes(f);
        Double bT = dataToBytes(t);
        if (bF != null && bT != null) return v * bF / bT;

        // Time (base: second)
        Double sF = timeToSeconds(f);
        Double sT = timeToSeconds(t);
        if (sF != null && sT != null) return v * sF / sT;

        return null;
    }

    private static Double lengthToMeters(String u) {
        switch (u) {
            case "mm": return 0.001;
            case "cm": return 0.01;
            case "m": return 1.0;
            case "km": return 1000.0;
            case "in": return 0.0254;
            case "ft": return 0.3048;
            case "yd": return 0.9144;
            case "mi": return 1609.344;
            default: return null;
        }
    }

    private static Double massToGrams(String u) {
        switch (u) {
            case "mg": return 0.001;
            case "g": return 1.0;
            case "kg": return 1000.0;
            case "ton": return 1_000_000.0;
            case "oz": return 28.3495;
            case "lb": return 453.59237;
            default: return null;
        }
    }

    private static Double dataToBytes(String u) {
        switch (u) {
            case "b": return 1.0;
            case "kb": return 1024.0;
            case "mb": return 1024.0 * 1024.0;
            case "gb": return 1024.0 * 1024.0 * 1024.0;
            case "tb": return 1024.0 * 1024.0 * 1024.0 * 1024.0;
            default: return null;
        }
    }

    private static Double timeToSeconds(String u) {
        switch (u) {
            case "s": case "sec": return 1.0;
            case "m": case "min": return 60.0;
            case "h": case "hr": return 3600.0;
            case "d": case "day": return 86400.0;
            default: return null;
        }
    }
}

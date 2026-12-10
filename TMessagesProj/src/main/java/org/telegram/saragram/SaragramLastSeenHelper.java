package org.telegram.saragram;

import android.text.TextUtils;

import org.telegram.tgnet.ConnectionsManager;

/**
 * Formats exact offline user status timestamps according to the user's preferred mode:
 * - 0 (DEFAULT): Telegram default (exact time/date)
 * - 1 (RELATIVE): Relative elapsed time ("۵ دقیقه پیش اینجا بوده" / "5 min ago")
 * - 2 (BOTH): Relative elapsed time + exact time/date ("۵ دقیقه پیش اینجا بوده (ساعت ۱۴:۲۰)")
 */
public final class SaragramLastSeenHelper {

    public static final int MODE_DEFAULT = 0;
    public static final int MODE_RELATIVE = 1;
    public static final int MODE_BOTH = 2;

    private SaragramLastSeenHelper() {
    }

    public static String format(int currentAccount, int wasOnlineSec, String defaultFormatted) {
        int mode = SaragramConfig.getLastSeenFormatMode();
        if (mode == MODE_DEFAULT || wasOnlineSec <= 0) {
            return defaultFormatted;
        }
        int nowSec = ConnectionsManager.getInstance(currentAccount).getCurrentTime();
        long diff = Math.max(0L, (long) nowSec - (long) wasOnlineSec);
        boolean fa = SaragramStrings.isPersian();
        String rel = buildRelative(diff, fa);
        if (mode == MODE_RELATIVE || TextUtils.isEmpty(defaultFormatted)) {
            return rel;
        }
        String compactTime = stripLeadingPrefix(defaultFormatted, fa);
        if (TextUtils.isEmpty(compactTime)) {
            return rel;
        }
        return rel + " (" + compactTime + ")";
    }

    private static String buildRelative(long diffSec, boolean fa) {
        if (diffSec < 60) {
            return fa ? "لحظاتی پیش اینجا بوده" : "last seen just now";
        }
        long mins = diffSec / 60;
        if (mins < 60) {
            return fa ? (mins + " دقیقه پیش اینجا بوده") : (mins + " min ago");
        }
        long hours = mins / 60;
        long remMins = mins % 60;
        if (hours < 24) {
            if (hours < 6 && remMins > 0) {
                return fa
                        ? (hours + " ساعت و " + remMins + " دقیقه پیش اینجا بوده")
                        : (hours + "h " + remMins + "m ago");
            }
            return fa ? (hours + " ساعت پیش اینجا بوده") : (hours + "h ago");
        }
        long days = hours / 24;
        if (days < 30) {
            return fa ? (days + " روز پیش اینجا بوده") : (days + "d ago");
        }
        long months = Math.max(1L, days / 30);
        if (months < 12) {
            return fa ? (months + " ماه پیش اینجا بوده") : (months + "mo ago");
        }
        long years = Math.max(1L, months / 12);
        return fa ? (years + " سال پیش اینجا بوده") : (years + "y ago");
    }

    private static String stripLeadingPrefix(String formatted, boolean fa) {
        if (TextUtils.isEmpty(formatted)) return "";
        String s = formatted.trim();
        if (fa) {
            String[] prefixes = {"آخرین بازدید در ", "آخرین بازدید ", "آخرین حضور "};
            for (String p : prefixes) {
                if (s.startsWith(p)) {
                    s = s.substring(p.length()).trim();
                    break;
                }
            }
        } else {
            String lower = s.toLowerCase(java.util.Locale.US);
            if (lower.startsWith("last seen ")) {
                s = s.substring("last seen ".length()).trim();
            }
        }
        return s;
    }
}

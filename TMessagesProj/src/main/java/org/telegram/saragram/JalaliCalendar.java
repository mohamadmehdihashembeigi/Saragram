package org.telegram.saragram;

import java.util.Calendar;
import java.util.Locale;

public final class JalaliCalendar {

    private static final String[] MONTHS_FA = {
            "فروردین", "اردیبهشت", "خرداد",
            "تیر", "مرداد", "شهریور",
            "مهر", "آبان", "آذر",
            "دی", "بهمن", "اسفند"
    };

    private static final String[] MONTHS_EN = {
            "Farvardin", "Ordibehesht", "Khordad",
            "Tir", "Mordad", "Shahrivar",
            "Mehr", "Aban", "Azar",
            "Dey", "Bahman", "Esfand"
    };

    private static final String[] WEEKDAYS_FA = {
            "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنج‌شنبه", "جمعه", "شنبه"
    };

    private static final String[] WEEKDAYS_EN = {
            "Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"
    };

    private JalaliCalendar() {
    }

    public static int[] gregorianToJalali(int gy, int gm, int gd) {
        int[] gdm = {0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334};
        int gy2 = (gm > 2) ? (gy + 1) : gy;
        int days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) + ((gy2 + 399) / 400) + gd + gdm[gm - 1];
        int jy = -1595 + (33 * (days / 12053));
        days %= 12053;
        jy += 4 * (days / 1461);
        days %= 1461;
        if (days > 365) {
            jy += (days - 1) / 365;
            days = (days - 1) % 365;
        }
        int jm;
        int jd;
        if (days < 186) {
            jm = 1 + (days / 31);
            jd = 1 + (days % 31);
        } else {
            jm = 7 + ((days - 186) / 30);
            jd = 1 + ((days - 186) % 30);
        }
        return new int[]{jy, jm, jd};
    }

    public static int[] jalaliToGregorian(int jy, int jm, int jd) {
        jy += 1595;
        int days = -355668 + (365 * jy) + ((jy / 33) * 8) + (((jy % 33) + 3) / 4) + jd + ((jm < 7) ? ((jm - 1) * 31) : (((jm - 7) * 30) + 186));
        int gy = 400 * (days / 146097);
        days %= 146097;
        if (days > 36524) {
            gy += 100 * (--days / 36524);
            days %= 36524;
            if (days >= 365) {
                days++;
            }
        }
        gy += 4 * (days / 1461);
        days %= 1461;
        if (days > 365) {
            gy += (days - 1) / 365;
            days = (days - 1) % 365;
        }
        int gd = days + 1;
        int[] salA = {0, 31, ((gy % 4 == 0 && gy % 100 != 0) || (gy % 400 == 0)) ? 29 : 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31};
        int gm = 0;
        while (gm < 13 && gd > salA[gm]) {
            gd -= salA[gm];
            gm++;
        }
        return new int[]{gy, gm, gd};
    }

    public static long toMillis(int jy, int jm, int jd) {
        int[] g = jalaliToGregorian(jy, jm, jd);
        Calendar cal = Calendar.getInstance();
        cal.set(g[0], g[1] - 1, g[2], 12, 0, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    public static String[] getMonthNames() {
        return SaragramStrings.isPersian() ? MONTHS_FA : MONTHS_EN;
    }

    public static int[] fromMillis(long millis) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(millis);
        return gregorianToJalali(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH)
        );
    }

    public static boolean isSameJalaliYear(long millisA, long millisB) {
        return fromMillis(millisA)[0] == fromMillis(millisB)[0];
    }

    private static String monthName(int month) {
        int idx = Math.max(0, Math.min(11, month - 1));
        return SaragramStrings.isPersian() ? MONTHS_FA[idx] : MONTHS_EN[idx];
    }

    public static String formatDayMonth(long millis) {
        int[] j = fromMillis(millis);
        String text = j[2] + " " + monthName(j[1]);
        return SaragramStrings.isPersian() ? SaragramStrings.toPersianDigits(text) : text;
    }

    public static String formatFullDate(long millis) {
        int[] j = fromMillis(millis);
        String text = j[2] + " " + monthName(j[1]) + " " + j[0];
        return SaragramStrings.isPersian() ? SaragramStrings.toPersianDigits(text) : text;
    }

    public static String formatShortNumeric(long millis) {
        int[] j = fromMillis(millis);
        String text = String.format(Locale.US, "%04d/%02d/%02d", j[0], j[1], j[2]);
        return SaragramStrings.isPersian() ? SaragramStrings.toPersianDigits(text) : text;
    }

    public static String formatMonthYear(long millis, boolean alwaysShowYear) {
        int[] j = fromMillis(millis);
        int[] now = fromMillis(System.currentTimeMillis());
        if (!alwaysShowYear && j[0] == now[0]) {
            return monthName(j[1]);
        }
        String text = monthName(j[1]) + " " + j[0];
        return SaragramStrings.isPersian() ? SaragramStrings.toPersianDigits(text) : text;
    }

    public static String formatWeekday(long millis) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(millis);
        int dow = cal.get(Calendar.DAY_OF_WEEK); // 1=Sun .. 7=Sat
        int idx = Math.max(0, Math.min(6, dow - 1));
        return SaragramStrings.isPersian() ? WEEKDAYS_FA[idx] : WEEKDAYS_EN[idx];
    }

    public static String formatDateChat(long millis, boolean checkYear) {
        long now = System.currentTimeMillis();
        boolean samePeriod = checkYear
                ? isSameJalaliYear(now, millis)
                : Math.abs(now - millis) < 31536000000L && isSameJalaliYear(now, millis);
        String base = samePeriod ? formatDayMonth(millis) : formatFullDate(millis);
        if (SaragramConfig.isShowWeekdayInDates()) {
            return formatWeekday(millis) + " " + base;
        }
        return base;
    }
}

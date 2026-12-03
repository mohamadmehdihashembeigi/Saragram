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

    public static String formatDateChat(long millis, boolean checkYear) {
        long now = System.currentTimeMillis();
        boolean samePeriod = checkYear
                ? isSameJalaliYear(now, millis)
                : Math.abs(now - millis) < 31536000000L && isSameJalaliYear(now, millis);
        return samePeriod ? formatDayMonth(millis) : formatFullDate(millis);
    }
}

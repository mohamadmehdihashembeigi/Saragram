package org.telegram.saragram;

import java.util.Calendar;

/**
 * Offline account creation date estimator based on calibrated Telegram user ID milestones.
 */
public final class SaragramAccountAge {

    // Pairs of {userId, epochMillis} calibrated from public Telegram ID registration milestones.
    private static final long[][] MILESTONES = {
            {10_000_000L, 1383264000000L},      // Nov 2013
            {50_000_000L, 1404172800000L},      // Jul 2014
            {100_000_000L, 1425168000000L},     // Mar 2015
            {180_000_000L, 1451606400000L},     // Jan 2016
            {300_000_000L, 1483228800000L},     // Jan 2017
            {480_000_000L, 1514764800000L},     // Jan 2018
            {720_000_000L, 1546300800000L},     // Jan 2019
            {1_020_000_000L, 1577836800000L},   // Jan 2020
            {1_520_000_000L, 1609459200000L},   // Jan 2021
            {5_050_000_000L, 1640995200000L},   // Jan 2022
            {5_950_000_000L, 1672531200000L},   // Jan 2023
            {6_850_000_000L, 1704067200000L},   // Jan 2024
            {7_700_000_000L, 1735689600000L},   // Jan 2025
            {8_400_000_000L, 1767225600000L},   // Jan 2026
            {9_100_000_000L, 1798761600000L}    // Jan 2027
    };

    private static final String[] EN_MONTHS = {
            "Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    };

    private SaragramAccountAge() {
    }

    public static String estimateLabel(long userId) {
        if (userId <= 0) {
            return "";
        }
        if (userId < MILESTONES[0][0]) {
            return SaragramStrings.get("account_age_older");
        }
        long lastId = MILESTONES[MILESTONES.length - 1][0];
        if (userId >= lastId) {
            return SaragramStrings.get("account_age_newer");
        }
        long estimatedMillis = MILESTONES[0][1];
        for (int i = 0; i < MILESTONES.length - 1; i++) {
            long id0 = MILESTONES[i][0];
            long id1 = MILESTONES[i + 1][0];
            if (userId >= id0 && userId <= id1) {
                double ratio = (double) (userId - id0) / (double) (id1 - id0);
                estimatedMillis = MILESTONES[i][1] + (long) (ratio * (MILESTONES[i + 1][1] - MILESTONES[i][1]));
                break;
            }
        }
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(estimatedMillis);
        int gYear = cal.get(Calendar.YEAR);
        int gMonth = cal.get(Calendar.MONTH);

        if (SaragramConfig.isJalaliEnabled()) {
            String jalali = JalaliCalendar.formatMonthYear(estimatedMillis, true);
            String label = SaragramStrings.format("account_age_jalali_fmt", jalali, gYear);
            return SaragramStrings.isPersian() ? SaragramStrings.toPersianDigits(label) : label;
        }
        String month = EN_MONTHS[Math.max(0, Math.min(11, gMonth))];
        return SaragramStrings.format("account_age_greg_fmt", month, gYear);
    }
}

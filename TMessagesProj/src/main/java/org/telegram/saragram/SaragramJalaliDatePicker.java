package org.telegram.saragram;

import android.content.Context;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.NumberPicker;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;

/**
 * Accessible Jalali Year/Month/Day picker that converts to Unix seconds for ChatActivity.jumpToDate.
 */
public final class SaragramJalaliDatePicker {

    public interface OnDatePicked {
        void onDatePicked(int unixSeconds);
    }

    private SaragramJalaliDatePicker() {
    }

    public static void show(Context context, BaseFragment fragment, OnDatePicked callback) {
        if (context == null || callback == null) {
            return;
        }
        int[] today = JalaliCalendar.fromMillis(System.currentTimeMillis());

        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        int pad = AndroidUtilities.dp(12);
        row.setPadding(pad, AndroidUtilities.dp(8), pad, AndroidUtilities.dp(8));

        NumberPicker yearPicker = new NumberPicker(context);
        yearPicker.setMinValue(1392);
        yearPicker.setMaxValue(Math.max(1415, today[0] + 2));
        yearPicker.setValue(today[0]);
        yearPicker.setContentDescription(SaragramStrings.get("jalali_year"));

        NumberPicker monthPicker = new NumberPicker(context);
        String[] months = JalaliCalendar.getMonthNames();
        monthPicker.setMinValue(1);
        monthPicker.setMaxValue(12);
        monthPicker.setDisplayedValues(months);
        monthPicker.setValue(today[1]);
        monthPicker.setContentDescription(SaragramStrings.get("jalali_month"));

        NumberPicker dayPicker = new NumberPicker(context);
        dayPicker.setMinValue(1);
        dayPicker.setMaxValue(today[1] <= 6 ? 31 : 30);
        dayPicker.setValue(Math.min(today[2], dayPicker.getMaxValue()));
        dayPicker.setContentDescription(SaragramStrings.get("jalali_day"));

        monthPicker.setOnValueChangedListener((picker, oldVal, newVal) -> {
            int maxDay = newVal <= 6 ? 31 : (newVal == 12 ? 29 : 30);
            dayPicker.setMaxValue(maxDay);
        });

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        row.addView(dayPicker, lp);
        row.addView(monthPicker, lp);
        row.addView(yearPicker, lp);

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle(SaragramStrings.get("jalali_jump_action"));
        builder.setView(row);
        builder.setPositiveButton(SaragramStrings.get("jump_action"), (d, w) -> {
            long millis = JalaliCalendar.toMillis(yearPicker.getValue(), monthPicker.getValue(), dayPicker.getValue());
            callback.onDatePicked((int) (millis / 1000L));
        });
        builder.setNegativeButton(SaragramStrings.get("cancel"), null);
        if (fragment != null) {
            fragment.showDialog(builder.create());
        } else {
            builder.show();
        }
    }
}

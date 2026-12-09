package org.telegram.saragram;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;
import android.widget.ScrollView;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.BuildConfig;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;

/**
 * Displays a clear, scrollable, screen-reader-friendly "What's New" changelog confirmation modal
 * automatically after every Saragram update so users review all new features and tap Confirm.
 */
public final class SaragramChangelogHelper {

    private static final String PREFS = "saragram_changelog";
    private static final String KEY_LAST_SEEN = "last_seen_version";
    private static boolean shownThisProcess = false;

    private SaragramChangelogHelper() {
    }

    public static void maybeShowAfterUpdate(Activity activity) {
        if (activity == null || activity.isFinishing() || shownThisProcess) {
            return;
        }
        Context ctx = ApplicationLoader.applicationContext;
        if (ctx == null) return;
        SharedPreferences p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String current = BuildConfig.SARAGRAM_VERSION;
        String lastSeen = p.getString(KEY_LAST_SEEN, "");
        if (TextUtils.equals(current, lastSeen)) {
            return;
        }
        shownThisProcess = true;
        AndroidUtilities.runOnUIThread(() -> {
            if (!activity.isFinishing()) {
                showChangelogDialog(activity, true);
            }
        }, 700);
    }

    public static void showChangelogDialog(Activity activity, boolean requireConfirm) {
        if (activity == null || activity.isFinishing()) return;
        String current = BuildConfig.SARAGRAM_VERSION;
        String remote = SaragramPanelClient.getRemoteChangelogForVersion(current);
        String body = !TextUtils.isEmpty(remote) ? remote : SaragramStrings.get("whats_new_v2_body");

        ScrollView scroll = new ScrollView(activity);
        TextView tv = new TextView(activity);
        int pad = AndroidUtilities.dp(20);
        tv.setPadding(pad, AndroidUtilities.dp(10), pad, AndroidUtilities.dp(10));
        tv.setTextSize(15);
        tv.setLineSpacing(AndroidUtilities.dp(4), 1.0f);
        tv.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        tv.setText(body);
        tv.setFocusable(true);
        scroll.addView(tv);

        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle(SaragramStrings.format("whats_new_title_fmt", current));
        b.setView(scroll);
        b.setPositiveButton(SaragramStrings.get("whats_new_confirm"), (d, w) -> markCurrentVersionSeen());
        AlertDialog dialog = b.create();
        if (requireConfirm) {
            dialog.setCancelable(false);
            dialog.setCanceledOnTouchOutside(false);
        }
        dialog.show();
    }

    public static void markCurrentVersionSeen() {
        Context ctx = ApplicationLoader.applicationContext;
        if (ctx == null) return;
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LAST_SEEN, BuildConfig.SARAGRAM_VERSION)
                .apply();
    }
}

package org.telegram.saragram;

import android.content.Context;
import android.graphics.Color;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.LayoutHelper;

/**
 * Distraction-free full-screen Reader Mode for long channel posts & messages (Feature #46).
 */
public class SaragramReaderModeActivity extends BaseFragment {

    private final String titleText;
    private final String bodyText;
    private float fontSizeSp = 18f;
    private int themeMode = 0; // 0 = Theme default, 1 = Sepia, 2 = Pitch Black AMOLED

    private ScrollView scrollView;
    private TextView bodyView;

    public SaragramReaderModeActivity(String title, String body) {
        this.titleText = TextUtils.isEmpty(title) ? SaragramStrings.get("v2_reader_mode_action") : title;
        this.bodyText = body == null ? "" : body;
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle(titleText);

        ActionBarMenu menu = actionBar.createMenu();
        menu.addItem(1, R.drawable.msg_copy).setContentDescription(SaragramStrings.get("copy_action"));
        menu.addItem(2, R.drawable.msg_theme).setContentDescription(SaragramStrings.isPersian() ? "تغییر رنگ پس‌زمینه" : "Switch reading theme");

        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                } else if (id == 1) {
                    AndroidUtilities.addToClipboard(bodyText);
                    BulletinFactory.of(SaragramReaderModeActivity.this).createSimpleBulletin(
                            R.raw.contact_check, SaragramStrings.get("acc_copied_announcement")
                    ).show();
                } else if (id == 2) {
                    themeMode = (themeMode + 1) % 3;
                    applyStyle();
                }
            }
        });

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);

        // Accessible font-size toolbar
        LinearLayout bar = new LinearLayout(context);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(8), AndroidUtilities.dp(16), AndroidUtilities.dp(8));

        TextView smaller = makeControlBtn(context, "A-", v -> {
            fontSizeSp = Math.max(13f, fontSizeSp - 2f);
            applyStyle();
        });
        TextView larger = makeControlBtn(context, "A+", v -> {
            fontSizeSp = Math.min(34f, fontSizeSp + 2f);
            applyStyle();
        });
        bar.addView(smaller, new LinearLayout.LayoutParams(0, AndroidUtilities.dp(40), 1f));
        bar.addView(larger, new LinearLayout.LayoutParams(0, AndroidUtilities.dp(40), 1f));
        root.addView(bar, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        scrollView = new ScrollView(context);
        bodyView = new TextView(context);
        bodyView.setText(bodyText);
        bodyView.setTextIsSelectable(true);
        bodyView.setPadding(AndroidUtilities.dp(20), AndroidUtilities.dp(14), AndroidUtilities.dp(20), AndroidUtilities.dp(36));
        bodyView.setLineSpacing(AndroidUtilities.dp(Math.max(4, SaragramConfig.getPersianLineSpacingDp() + 4)), 1.25f);
        scrollView.addView(bodyView, new ScrollView.LayoutParams(ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        root.addView(scrollView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 0, 1f));

        applyStyle();
        fragmentView = root;
        return fragmentView;
    }

    private TextView makeControlBtn(Context ctx, String label, View.OnClickListener l) {
        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setGravity(Gravity.CENTER);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        tv.setTypeface(AndroidUtilities.bold());
        tv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText));
        tv.setOnClickListener(l);
        return tv;
    }

    private void applyStyle() {
        if (bodyView == null || scrollView == null) return;
        bodyView.setTextSize(TypedValue.COMPLEX_UNIT_SP, fontSizeSp);
        if (themeMode == 1) {
            scrollView.setBackgroundColor(0xFFF6EFE2);
            bodyView.setTextColor(0xFF2C2217);
        } else if (themeMode == 2) {
            scrollView.setBackgroundColor(Color.BLACK);
            bodyView.setTextColor(0xFFE5E7EB);
        } else {
            scrollView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            bodyView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        }
    }
}

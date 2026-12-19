package org.telegram.saragram;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;

/**
 * Visual Theme Studio & Custom Chat Bubble Color Picker for Saragram.
 * Includes 8 designer presets plus a user-friendly named color menu
 * (30 curated colors with visual swatches + accessible Persian/English names)
 * and optional custom hex entry for advanced users.
 */
public class SaragramThemeSettingsActivity extends UniversalFragment {

    private static final int ID_PREVIEW = 10;
    private static final int ID_PRESET_BASE = 100;
    private static final int ID_CUSTOM_OUT = 201;
    private static final int ID_CUSTOM_IN = 202;
    private static final int ID_CUSTOM_HEADER = 203;
    private static final int ID_CUSTOM_BG = 204;
    private static final int ID_RESET_DEFAULT = 300;

    private static final String[] SWATCH_NAMES_FA = {
            "زرشکی سلطنتی", "قرمز یاقوتی", "شرابی تیره", "قرمز مرجانی",
            "آبی روشن تلگرامی", "آبی کلاسیک", "آبی فیروزه‌ای", "آبی نفتی",
            "سرمه‌ای شب", "آبی آسمانی",
            "سبز زمردی", "سبز جنگلی", "سبز نعنایی تیره", "سبز یشمی",
            "بنفش کهکشانی", "بنفش یاسی تیره", "بنفش ارغوانی",
            "رزگلد صورتی", "صورتی مخملی",
            "طلایی کهربایی", "نارنجی غروب", "قهوه‌ای شکلاتی",
            "خاکستری گرافیتی", "ذغالی مشکی", "مشکی سرمه‌ای", "مشکی مطلق (AMOLED)",
            "کرم روشن", "خاکستری نقره‌ای", "سفید یخی", "سفید کلاسیک"
    };
    private static final String[] SWATCH_NAMES_EN = {
            "Royal Crimson", "Ruby Red", "Deep Wine", "Coral Red",
            "Bright Blue", "Classic Blue", "Ocean Teal", "Petrol Blue",
            "Midnight Navy", "Sky Blue",
            "Emerald Green", "Forest Green", "Deep Mint", "Jade Green",
            "Cosmic Violet", "Deep Plum", "Royal Purple",
            "Rose Gold", "Velvet Pink",
            "Amber Gold", "Sunset Orange", "Chocolate Brown",
            "Graphite Gray", "Charcoal Black", "Dark Slate", "Pitch Black (AMOLED)",
            "Warm Cream", "Silver Gray", "Ice White", "Classic White"
    };
    private static final int[] SWATCH_COLORS = {
            0xFF8F1D3E, 0xFFB91C1C, 0xFF5B1026, 0xFFE11D48,
            0xFF1D63ED, 0xFF1E40AF, 0xFF0E7490, 0xFF155E75,
            0xFF0F172A, 0xFF0284C7,
            0xFF0F7657, 0xFF094D38, 0xFF0D9488, 0xFF15803D,
            0xFF6633B3, 0xFF401D78, 0xFF7E22CE,
            0xFFAD4D6E, 0xFFBE185D,
            0xFF966A12, 0xFFC2410C, 0xFF5C3A21,
            0xFF334155, 0xFF161920, 0xFF111827, 0xFF000000,
            0xFFF5F0E6, 0xFFCBD5E1, 0xFFE2E8F0, 0xFFFFFFFF
    };

    @Override
    protected boolean useSimpleActionBar() {
        return true;
    }

    @Override
    public View createView(Context context) {
        setHasOwnBackground(true);
        fragmentView = super.createView(context);
        listView.setSections();
        listView.setSectionsDrawBackground(true);
        return fragmentView;
    }

    @Override
    protected RecyclerListView getListViewForSimpleGlass() {
        return listView;
    }

    @Override
    public boolean isSupportEdgeToEdge() {
        return true;
    }

    @Override
    protected CharSequence getTitle() {
        return SaragramStrings.get("v21_theme_studio");
    }

    private void refresh() {
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        boolean fa = SaragramStrings.isPersian();
        int activePreset = SaragramConfig.getChatThemePreset();

        if (getParentActivity() != null) {
            items.add(UItem.asCustom(ID_PREVIEW, buildPreviewCard(getParentActivity())));
        }

        items.add(UItem.asHeader(fa ? "تم‌های آماده و حرفه‌ای چت" : "Ready-Made Designer Chat Themes"));
        items.add(UItem.asCheck(ID_PRESET_BASE + SaragramThemeStudio.PRESET_DEFAULT,
                fa ? "تم پیش‌فرض تلگرام (خاموش)" : "Telegram Default (Off)")
                .setChecked(activePreset == SaragramThemeStudio.PRESET_DEFAULT));

        for (SaragramThemeStudio.Palette p : SaragramThemeStudio.PRESETS) {
            items.add(UItem.asCheck(ID_PRESET_BASE + p.id, fa ? p.nameFa : p.nameEn)
                    .setChecked(activePreset == p.id));
        }

        items.add(UItem.asHeader(fa ? "شخصی‌سازی رنگ‌ها (انتخاب از منوی رنگ)" : "Custom Theme Colors (Color Menu)"));
        items.add(UItem.asButton(ID_CUSTOM_OUT,
                fa ? "رنگ حباب پیام من" : "My Message Bubble Color",
                resolveColorLabel(SaragramConfig.getCustomThemeOutBubble(), fa)));
        items.add(UItem.asButton(ID_CUSTOM_IN,
                fa ? "رنگ حباب پیام طرف مقابل" : "Incoming Message Bubble Color",
                resolveColorLabel(SaragramConfig.getCustomThemeInBubble(), fa)));
        items.add(UItem.asButton(ID_CUSTOM_HEADER,
                fa ? "رنگ نوار بالا (هدر)" : "Top Header Bar Color",
                resolveColorLabel(SaragramConfig.getCustomThemeHeader(), fa)));
        items.add(UItem.asButton(ID_CUSTOM_BG,
                fa ? "رنگ پس‌زمینه چت" : "Chat Background Color",
                resolveColorLabel(SaragramConfig.getCustomThemeChatBg(), fa)));

        items.add(UItem.asButton(ID_RESET_DEFAULT,
                fa ? "بازگشت به تم پیش‌فرض تلگرام" : "Reset to Telegram Default"));
        items.add(UItem.asShadow(fa
                ? "تم انتخاب‌شده بدون هیچ تاخیری روی کل چت‌ها و پیام‌های قدیمی و جدید اعمال می‌شود. از منوی رنگ‌ها می‌توانید هر رنگ را با نام فارسی انتخاب کنید."
                : "Your selected theme applies immediately across all chats and older messages. Pick any named color from the menu or enter a custom hex code."));
    }

    private View buildPreviewCard(Context context) {
        boolean fa = SaragramStrings.isPersian();
        SaragramThemeStudio.Palette pal = SaragramThemeStudio.getActivePalette();
        int bg = pal != null ? pal.chatBg : 0xFF10151C;
        int hdr = pal != null ? pal.header : 0xFF1C2733;
        int inC = pal != null ? pal.inBubble : 0xFF1F2937;
        int outC = pal != null ? pal.outBubble : 0xFF1D63ED;

        LinearLayout wrapper = new LinearLayout(context);
        wrapper.setOrientation(LinearLayout.VERTICAL);
        wrapper.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(12), AndroidUtilities.dp(14), AndroidUtilities.dp(12));

        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(bg);
        cardBg.setCornerRadius(AndroidUtilities.dp(16));
        cardBg.setStroke(AndroidUtilities.dp(1), 0x33FFFFFF);
        card.setBackground(cardBg);

        TextView headerView = new TextView(context);
        headerView.setText(fa ? ("پیش‌نمایش زنده: " + SaragramThemeStudio.getCurrentThemeLabel())
                : ("Live Preview: " + SaragramThemeStudio.getCurrentThemeLabel()));
        headerView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        headerView.setTextColor(SaragramThemeStudio.isDark(hdr) ? Color.WHITE : 0xFF111827);
        headerView.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(10), AndroidUtilities.dp(14), AndroidUtilities.dp(10));
        GradientDrawable hdrBg = new GradientDrawable();
        hdrBg.setColor(hdr);
        hdrBg.setCornerRadii(new float[]{
                AndroidUtilities.dp(15), AndroidUtilities.dp(15),
                AndroidUtilities.dp(15), AndroidUtilities.dp(15), 0, 0, 0, 0
        });
        headerView.setBackground(hdrBg);
        card.addView(headerView);

        LinearLayout body = new LinearLayout(context);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(10), AndroidUtilities.dp(12), AndroidUtilities.dp(12));

        TextView inBubble = new TextView(context);
        inBubble.setText(fa ? "سلام رفیق! چطوری؟ تم جدید چطوره؟" : "Hey friend! How is the new theme?");
        inBubble.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        inBubble.setTextColor(SaragramThemeStudio.isDark(inC) ? 0xFFF3F4F6 : 0xFF111827);
        inBubble.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(8), AndroidUtilities.dp(12), AndroidUtilities.dp(8));
        GradientDrawable inBg = new GradientDrawable();
        inBg.setColor(inC);
        inBg.setCornerRadius(AndroidUtilities.dp(12));
        inBubble.setBackground(inBg);
        LinearLayout.LayoutParams inLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        inLp.gravity = Gravity.START;
        inLp.bottomMargin = AndroidUtilities.dp(8);
        body.addView(inBubble, inLp);

        TextView outBubble = new TextView(context);
        outBubble.setText(fa ? "عالیه! خیلی شیک و خوانا شده." : "Looks awesome and super clean!");
        outBubble.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        outBubble.setTextColor(SaragramThemeStudio.isDark(outC) ? Color.WHITE : 0xFF111827);
        outBubble.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(8), AndroidUtilities.dp(12), AndroidUtilities.dp(8));
        GradientDrawable outBg = new GradientDrawable();
        outBg.setColor(outC);
        outBg.setCornerRadius(AndroidUtilities.dp(12));
        outBubble.setBackground(outBg);
        LinearLayout.LayoutParams outLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        outLp.gravity = Gravity.END;
        body.addView(outBubble, outLp);

        card.addView(body);
        wrapper.addView(card);
        wrapper.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        wrapper.setContentDescription(fa
                ? ("پیش‌نمایش تم فعال: " + SaragramThemeStudio.getCurrentThemeLabel())
                : ("Active theme preview: " + SaragramThemeStudio.getCurrentThemeLabel()));
        return wrapper;
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id >= ID_PRESET_BASE && item.id < ID_PRESET_BASE + 20) {
            int presetId = item.id - ID_PRESET_BASE;
            SaragramConfig.setChatThemePreset(presetId);
            SaragramThemeStudio.invalidateCache();
            if (presetId >= SaragramThemeStudio.PRESET_BLUE_BLACK && presetId <= SaragramThemeStudio.PRESET_ROSE_GOLD) {
                SaragramThemeStudio.Palette p = SaragramThemeStudio.getActivePalette();
                if (p != null) {
                    SaragramConfig.setCustomThemeOutBubble(p.outBubble);
                    SaragramConfig.setCustomThemeInBubble(p.inBubble);
                    SaragramConfig.setCustomThemeHeader(p.header);
                    SaragramConfig.setCustomThemeChatBg(p.chatBg);
                }
            }
            SaragramThemeStudio.applyLiveRefresh(getParentActivity());
            SaragramUi.showBulletinSafe(this, R.raw.contact_check, SaragramThemeStudio.getCurrentThemeLabel());
            refresh();
            return;
        }
        switch (item.id) {
            case ID_CUSTOM_OUT:
                showColorPickerDialog(SaragramStrings.isPersian() ? "انتخاب رنگ حباب پیام من" : "Pick My Message Bubble Color",
                        SaragramConfig.getCustomThemeOutBubble(), c -> {
                            SaragramConfig.setCustomThemeOutBubble(c);
                            activateCustomAndRefresh();
                        });
                return;
            case ID_CUSTOM_IN:
                showColorPickerDialog(SaragramStrings.isPersian() ? "انتخاب رنگ حباب پیام طرف مقابل" : "Pick Incoming Bubble Color",
                        SaragramConfig.getCustomThemeInBubble(), c -> {
                            SaragramConfig.setCustomThemeInBubble(c);
                            activateCustomAndRefresh();
                        });
                return;
            case ID_CUSTOM_HEADER:
                showColorPickerDialog(SaragramStrings.isPersian() ? "انتخاب رنگ نوار بالا (هدر)" : "Pick Top Header Bar Color",
                        SaragramConfig.getCustomThemeHeader(), c -> {
                            SaragramConfig.setCustomThemeHeader(c);
                            activateCustomAndRefresh();
                        });
                return;
            case ID_CUSTOM_BG:
                showColorPickerDialog(SaragramStrings.isPersian() ? "انتخاب رنگ پس‌زمینه چت" : "Pick Chat Background Color",
                        SaragramConfig.getCustomThemeChatBg(), c -> {
                            SaragramConfig.setCustomThemeChatBg(c);
                            activateCustomAndRefresh();
                        });
                return;
            case ID_RESET_DEFAULT:
                SaragramConfig.setChatThemePreset(SaragramThemeStudio.PRESET_DEFAULT);
                SaragramThemeStudio.applyLiveRefresh(getParentActivity());
                SaragramUi.showBulletinSafe(this, R.raw.contact_check,
                        SaragramStrings.isPersian() ? "تم به حالت پیش‌فرض برگشت." : "Reset to default theme.");
                refresh();
                return;
            default:
                return;
        }
    }

    private void activateCustomAndRefresh() {
        SaragramConfig.setChatThemePreset(SaragramThemeStudio.PRESET_CUSTOM);
        SaragramThemeStudio.applyLiveRefresh(getParentActivity());
        refresh();
    }

    private interface ColorCallback {
        void onPicked(int color);
    }

    private void showColorPickerDialog(String title, int currentColor, ColorCallback cb) {
        if (!SaragramUi.isActivityUsable(getParentActivity())) return;
        final Context ctx = getParentActivity();
        final boolean fa = SaragramStrings.isPersian();

        ListView colorList = new ListView(ctx);
        colorList.setDivider(null);
        colorList.setDividerHeight(0);
        colorList.setPadding(0, AndroidUtilities.dp(6), 0, AndroidUtilities.dp(6));
        colorList.setClipToPadding(false);

        final int totalCount = SWATCH_COLORS.length + 1;
        colorList.setAdapter(new BaseAdapter() {
            @Override
            public int getCount() {
                return totalCount;
            }

            @Override
            public Object getItem(int position) {
                return position;
            }

            @Override
            public long getItemId(int position) {
                return position;
            }

            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                LinearLayout row = new LinearLayout(ctx);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(AndroidUtilities.dp(20), AndroidUtilities.dp(11), AndroidUtilities.dp(20), AndroidUtilities.dp(11));

                View dot = new View(ctx);
                LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(AndroidUtilities.dp(24), AndroidUtilities.dp(24));
                dotLp.setMarginEnd(AndroidUtilities.dp(14));
                GradientDrawable dotBg = new GradientDrawable();
                dotBg.setShape(GradientDrawable.OVAL);

                TextView label = new TextView(ctx);
                label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
                label.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));

                if (position < SWATCH_COLORS.length) {
                    int color = SWATCH_COLORS[position];
                    boolean selected = (color & 0xFFFFFF) == (currentColor & 0xFFFFFF);
                    dotBg.setColor(color);
                    dotBg.setStroke(AndroidUtilities.dp(1), 0x44888888);
                    dot.setBackground(dotBg);
                    String name = fa ? SWATCH_NAMES_FA[position] : SWATCH_NAMES_EN[position];
                    label.setText(selected ? (name + (fa ? " (انتخاب فعلی)" : " (Selected)")) : name);
                    row.setContentDescription(label.getText());
                } else {
                    dotBg.setColor(currentColor);
                    dotBg.setStroke(AndroidUtilities.dp(2), Theme.getColor(Theme.key_windowBackgroundWhiteBlueHeader));
                    dot.setBackground(dotBg);
                    label.setText(fa ? "ورود کد رنگ دلخواه (پیشرفته)" : "Enter custom hex code (Advanced)");
                    row.setContentDescription(label.getText());
                }

                row.addView(dot, dotLp);
                row.addView(label, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                return row;
            }
        });

        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle(title);
        b.setView(colorList);
        b.setNegativeButton(SaragramStrings.get("cancel"), null);
        final AlertDialog dialog = b.create();
        colorList.setOnItemClickListener((parent, v, which, id) -> {
            dialog.dismiss();
            if (which == SWATCH_COLORS.length) {
                showHexInputDialog(title, currentColor, cb);
            } else if (which >= 0 && which < SWATCH_COLORS.length) {
                cb.onPicked(SWATCH_COLORS[which]);
                String pickedName = fa ? SWATCH_NAMES_FA[which] : SWATCH_NAMES_EN[which];
                SaragramUi.showBulletinSafe(this, R.raw.contact_check, pickedName);
            }
        });
        showDialog(dialog);
    }

    private void showHexInputDialog(String title, int currentColor, ColorCallback cb) {
        if (!SaragramUi.isActivityUsable(getParentActivity())) return;
        boolean fa = SaragramStrings.isPersian();
        LinearLayout box = new LinearLayout(getParentActivity());
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = AndroidUtilities.dp(20);
        box.setPadding(pad, AndroidUtilities.dp(8), pad, AndroidUtilities.dp(4));
        EditText input = SaragramUi.addLabeledInput(box, getParentActivity(),
                fa ? "کد رنگ هگز (مثال #8F1D3E):" : "Hex color code (e.g. #8F1D3E):",
                "#8F1D3E", InputType.TYPE_CLASS_TEXT, false);
        input.setText(colorHex(currentColor));

        AlertDialog.Builder b = new AlertDialog.Builder(getParentActivity());
        b.setTitle(title);
        b.setView(box);
        b.setPositiveButton(SaragramStrings.get("save"), (d, w) -> {
            String raw = input.getText() != null ? input.getText().toString().trim() : "";
            if (!raw.startsWith("#")) raw = "#" + raw;
            try {
                int parsed = Color.parseColor(raw);
                cb.onPicked(parsed | 0xFF000000);
            } catch (Throwable ignore) {
                SaragramUi.showErrorBulletinSafe(this, fa ? "کد رنگ معتبر نیست (مثال: #8F1D3E)." : "Invalid hex color (e.g. #8F1D3E).");
            }
        });
        b.setNegativeButton(SaragramStrings.get("cancel"), null);
        SaragramUi.showDialogSafe(getParentActivity(), this, b);
    }

    private static String resolveColorLabel(int color, boolean fa) {
        int rgb = color & 0xFFFFFF;
        for (int i = 0; i < SWATCH_COLORS.length; i++) {
            if ((SWATCH_COLORS[i] & 0xFFFFFF) == rgb) {
                return fa ? SWATCH_NAMES_FA[i] : SWATCH_NAMES_EN[i];
            }
        }
        return (fa ? "رنگ دلخواه (" : "Custom (") + colorHex(color) + ")";
    }

    private static String colorHex(int color) {
        return String.format("#%06X", (color & 0xFFFFFF));
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }
}

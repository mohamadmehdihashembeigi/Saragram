package org.telegram.saragram;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Full Custom Language editor UI: toggle ON/OFF, 8 auto-multilingual fun packs (Panda, Meowi,
 * Juju, Pirate, Robot/Space, Royal, Gamer, Classic Fun), curated popular labels, live search,
 * global word replacement rules, cloud packs, and JSON export/import.
 */
public class SaragramCustomLanguageActivity extends UniversalFragment {

    private static final int REQ_EXPORT_LANG = 7610;
    private static final int REQ_IMPORT_LANG = 7611;

    private static final int ID_SEARCH = 1;
    private static final int ID_ENABLE = 10;
    private static final int ID_ADD_WORD_RULE = 11;
    private static final int ID_CLOUD_PACKS = 13;
    private static final int ID_EXPORT = 14;
    private static final int ID_IMPORT = 15;
    private static final int ID_RESET = 16;

    private static final int BASE_BUILTIN_PACK = 500;
    private static final int BASE_WORD_RULE = 1000;
    private static final int BASE_PRESET_ITEM = 3000;

    private String searchQuery = "";
    private List<SaragramCustomLanguageManager.WordRule> shownRules = new ArrayList<>();
    private List<SaragramCustomLanguageManager.PresetItem> shownPresets = new ArrayList<>();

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

        if (actionBar != null) {
            ActionBarMenu menu = actionBar.createMenu();
            ActionBarMenuItem searchItem = menu.addItem(ID_SEARCH, R.drawable.outline_header_search)
                    .setIsSearchField(true)
                    .setActionBarMenuItemSearchListener(new ActionBarMenuItem.ActionBarMenuItemSearchListener() {
                        @Override
                        public void onSearchCollapse() {
                            searchQuery = "";
                            refresh();
                        }

                        @Override
                        public void onTextChanged(EditText editText) {
                            searchQuery = editText != null && editText.getText() != null
                                    ? editText.getText().toString().trim() : "";
                            refresh();
                        }
                    });
            searchItem.setSearchFieldHint(SaragramStrings.get("custom_lang_search_hint"));
            searchItem.setContentDescription(SaragramStrings.get("custom_lang_search_hint"));
        }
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
        return SaragramStrings.get("cat_custom_lang");
    }

    private void refresh() {
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }

    private void notifyLanguageChanged() {
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.reloadInterface);
        getNotificationCenter().postNotificationName(NotificationCenter.dialogsNeedReload);
        getNotificationCenter().postNotificationName(NotificationCenter.updateInterfaces, 0);
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        boolean fa = SaragramStrings.isPersian();

        if (!TextUtils.isEmpty(searchQuery)) {
            shownPresets = SaragramCustomLanguageManager.searchKnownStrings(searchQuery);
            if (shownPresets.isEmpty()) {
                items.add(UItem.asShadow(SaragramStrings.get("settings_search_empty")));
                return;
            }
            items.add(UItem.asHeader(SaragramStrings.format("settings_search_results_fmt", shownPresets.size())));
            for (int i = 0; i < shownPresets.size(); i++) {
                SaragramCustomLanguageManager.PresetItem p = shownPresets.get(i);
                String val = SaragramCustomLanguageManager.getEffectiveDisplayValue(p.key, p.getSample());
                items.add(UItem.asButton(BASE_PRESET_ITEM + i, p.getLabel(), val));
            }
            return;
        }

        items.add(UItem.asHeader(SaragramStrings.get("custom_lang_sec_main")));
        items.add(UItem.asCheck(ID_ENABLE, SaragramStrings.get("custom_lang_enable"))
                .setChecked(SaragramCustomLanguageManager.isEnabled()));
        items.add(UItem.asButton(ID_ADD_WORD_RULE, SaragramStrings.get("custom_lang_add_word")));
        items.add(UItem.asShadow(SaragramStrings.get("custom_lang_brand_lock_info")));

        items.add(UItem.asHeader(fa ? "پک‌های بامزه و هوشمند (هماهنگ با هر زبان تلگرام)" : "Multilingual Fun Packs (Auto-Adapts to App Language)"));
        String activeId = SaragramCustomLanguageManager.getActivePackId();
        List<SaragramCustomLanguageManager.FunPackInfo> packs = SaragramCustomLanguageManager.BUILTIN_PACKS;
        for (int i = 0; i < packs.size(); i++) {
            SaragramCustomLanguageManager.FunPackInfo pack = packs.get(i);
            boolean isActive = SaragramCustomLanguageManager.isEnabled() && pack.id.equals(activeId);
            String badge = isActive ? (fa ? "فعال" : "Active") : "";
            items.add(UItem.asButton(BASE_BUILTIN_PACK + i, pack.getTitle() + " — " + pack.getDesc(), badge));
        }
        items.add(UItem.asShadow(fa
                ? "هر پک بامزه‌ای انتخاب کنید، با تغییر زبان تلگرام (فارسی، انگلیسی، عربی، ترکی، روسی، اسپانیایی، فرانسوی، آلمانی و...) به‌صورت خودکار به همان زبان نمایش داده می‌شود."
                : "Every fun pack automatically adapts to whichever Telegram interface language you choose while keeping its playful personality."));

        shownRules = SaragramCustomLanguageManager.getWordRules();
        if (!shownRules.isEmpty()) {
            items.add(UItem.asHeader(SaragramStrings.get("custom_lang_word_rules")));
            for (int i = 0; i < shownRules.size(); i++) {
                SaragramCustomLanguageManager.WordRule r = shownRules.get(i);
                items.add(UItem.asButton(BASE_WORD_RULE + i, r.find, r.replace));
            }
        }

        shownPresets = SaragramCustomLanguageManager.searchKnownStrings("");
        String lastCat = "";
        for (int i = 0; i < shownPresets.size(); i++) {
            SaragramCustomLanguageManager.PresetItem p = shownPresets.get(i);
            String cat = p.getCategory();
            if (!cat.equals(lastCat)) {
                lastCat = cat;
                items.add(UItem.asHeader(lastCat));
            }
            String curVal = SaragramCustomLanguageManager.getEffectiveDisplayValue(p.key, p.getSample());
            items.add(UItem.asButton(BASE_PRESET_ITEM + i, p.getLabel(), curVal));
        }

        items.add(UItem.asHeader(SaragramStrings.get("custom_lang_sec_packs")));
        items.add(UItem.asButton(ID_CLOUD_PACKS, SaragramStrings.get("cloud_lang_packs")));
        items.add(UItem.asButton(ID_EXPORT, SaragramStrings.get("custom_lang_export")));
        items.add(UItem.asButton(ID_IMPORT, SaragramStrings.get("custom_lang_import")));
        items.add(UItem.asButton(ID_RESET, SaragramStrings.get("custom_lang_reset")).red());
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_ENABLE) {
            SaragramCustomLanguageManager.setEnabled(!SaragramCustomLanguageManager.isEnabled());
            notifyLanguageChanged();
            refresh();
            return;
        }
        if (item.id == ID_ADD_WORD_RULE) {
            showAddWordRuleDialog();
            return;
        }
        if (item.id >= BASE_BUILTIN_PACK && item.id < BASE_WORD_RULE) {
            int idx = item.id - BASE_BUILTIN_PACK;
            List<SaragramCustomLanguageManager.FunPackInfo> packs = SaragramCustomLanguageManager.BUILTIN_PACKS;
            if (idx >= 0 && idx < packs.size()) {
                SaragramCustomLanguageManager.FunPackInfo pack = packs.get(idx);
                SaragramCustomLanguageManager.applyBuiltInPack(pack.id);
                notifyLanguageChanged();
                String msg = SaragramStrings.isPersian()
                        ? (pack.getTitle() + " فعال شد.")
                        : (pack.getTitle() + " activated.");
                SaragramUi.showBulletinSafe(this, R.raw.contact_check, msg);
                SaragramAccessibility.announce(msg);
                refresh();
            }
            return;
        }
        if (item.id == ID_CLOUD_PACKS) {
            SaragramPanelClient.showCloudLangPacksDialog(getParentActivity(), this, () -> {
                notifyLanguageChanged();
                refresh();
            });
            return;
        }
        if (item.id == ID_EXPORT) {
            try {
                Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("application/json");
                i.putExtra(Intent.EXTRA_TITLE, "saragram_custom_lang.json");
                startActivityForResult(i, REQ_EXPORT_LANG);
            } catch (Exception ignore) {
            }
            return;
        }
        if (item.id == ID_IMPORT) {
            try {
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("*/*");
                startActivityForResult(i, REQ_IMPORT_LANG);
            } catch (Exception ignore) {
            }
            return;
        }
        if (item.id == ID_RESET) {
            SaragramCustomLanguageManager.resetAll();
            notifyLanguageChanged();
            SaragramUi.showBulletinSafe(this, R.raw.contact_check, SaragramStrings.get("custom_lang_reset_done"));
            SaragramAccessibility.announce(SaragramStrings.get("custom_lang_reset_done"));
            refresh();
            return;
        }
        if (item.id >= BASE_WORD_RULE && item.id < BASE_PRESET_ITEM) {
            int idx = item.id - BASE_WORD_RULE;
            if (idx >= 0 && idx < shownRules.size()) {
                SaragramCustomLanguageManager.WordRule r = shownRules.get(idx);
                AlertDialog.Builder b = new AlertDialog.Builder(getParentActivity());
                b.setTitle(r.find);
                b.setMessage(r.find + " -> " + r.replace);
                b.setPositiveButton(SaragramStrings.get("clear"), (d, w) -> {
                    SaragramCustomLanguageManager.removeWordRule(r.find);
                    notifyLanguageChanged();
                    refresh();
                });
                b.setNegativeButton(SaragramStrings.get("cancel"), null);
                showDialog(b.create());
            }
            return;
        }
        if (item.id >= BASE_PRESET_ITEM) {
            int idx = item.id - BASE_PRESET_ITEM;
            if (idx >= 0 && idx < shownPresets.size()) {
                showEditPresetDialog(shownPresets.get(idx));
            }
        }
    }

    private EditText createStyledInput(Context ctx, String hint) {
        EditText et = new EditText(ctx);
        et.setId(View.generateViewId());
        et.setHint(hint);
        et.setSingleLine(true);
        et.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        et.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        et.setHintTextColor(Theme.getColor(Theme.key_dialogTextHint));
        int hPad = AndroidUtilities.dp(12);
        int vPad = AndroidUtilities.dp(10);
        et.setPadding(hPad, vPad, hPad, vPad);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(AndroidUtilities.dp(8));
        bg.setColor(Theme.getColor(Theme.key_windowBackgroundGray));
        bg.setStroke(AndroidUtilities.dp(1), Theme.getColor(Theme.key_divider));
        et.setBackground(bg);
        return et;
    }

    private TextView createFieldLabel(Context ctx, String text, int labelForId, int topMarginDp) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
        tv.setTypeface(AndroidUtilities.bold());
        tv.setTextColor(Theme.getColor(Theme.key_dialogTextBlue2));
        tv.setLabelFor(labelForId);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = AndroidUtilities.dp(topMarginDp);
        lp.bottomMargin = AndroidUtilities.dp(6);
        tv.setLayoutParams(lp);
        return tv;
    }

    private void showEditPresetDialog(SaragramCustomLanguageManager.PresetItem item) {
        Activity act = getParentActivity();
        if (act == null) return;
        String sample = item.getSample();
        EditText input = createStyledInput(act, sample);
        Map<String, String> overrides = SaragramCustomLanguageManager.getKeyOverrides();
        input.setText(overrides.containsKey(item.key) ? overrides.get(item.key) : "");

        LinearLayout box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = AndroidUtilities.dp(20);
        box.setPadding(pad, AndroidUtilities.dp(10), pad, AndroidUtilities.dp(6));
        boolean fa = SaragramStrings.isPersian();
        box.addView(createFieldLabel(act,
                fa ? ("متن جایگزین برای «" + sample + "»:") : ("Replacement text for \"" + sample + "\":"),
                input.getId(), 0));
        box.addView(input, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        AlertDialog.Builder b = new AlertDialog.Builder(act);
        b.setTitle(item.getLabel());
        b.setView(box);
        b.setPositiveButton(SaragramStrings.get("save"), (d, w) -> {
            String val = input.getText() != null ? input.getText().toString().trim() : "";
            SaragramCustomLanguageManager.setKeyOverride(item.key, val);
            notifyLanguageChanged();
            refresh();
        });
        b.setNeutralButton(SaragramStrings.get("custom_lang_restore_one"), (d, w) -> {
            SaragramCustomLanguageManager.setKeyOverride(item.key, "");
            notifyLanguageChanged();
            refresh();
        });
        b.setNegativeButton(SaragramStrings.get("cancel"), null);
        showDialog(b.create());
    }

    private void showAddWordRuleDialog() {
        Activity act = getParentActivity();
        if (act == null) return;
        boolean fa = SaragramStrings.isPersian();
        LinearLayout box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = AndroidUtilities.dp(20);
        box.setPadding(pad, AndroidUtilities.dp(10), pad, AndroidUtilities.dp(6));

        EditText findInput = createStyledInput(act, SaragramStrings.get("custom_lang_find_hint"));
        box.addView(createFieldLabel(act,
                fa ? "عبارت فعلی در برنامه (متنی که می‌خواهید تغییر کند):" : "Current phrase in app (to find):",
                findInput.getId(), 0));
        box.addView(findInput, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        EditText repInput = createStyledInput(act, SaragramStrings.get("custom_lang_replace_hint"));
        box.addView(createFieldLabel(act,
                fa ? "متن جایگزین دلخواه شما:" : "Your custom replacement text:",
                repInput.getId(), 14));
        box.addView(repInput, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        AlertDialog.Builder b = new AlertDialog.Builder(act);
        b.setTitle(SaragramStrings.get("custom_lang_add_word"));
        b.setView(box);
        b.setPositiveButton(SaragramStrings.get("save"), (d, w) -> {
            String f = findInput.getText() != null ? findInput.getText().toString().trim() : "";
            String r = repInput.getText() != null ? repInput.getText().toString().trim() : "";
            if (SaragramCustomLanguageManager.isProtectedBrandTerm(f)) {
                SaragramUi.showErrorBulletinSafe(this, SaragramStrings.get("custom_lang_brand_protected"));
                return;
            }
            if (SaragramCustomLanguageManager.addWordRule(f, r)) {
                notifyLanguageChanged();
                refresh();
            }
        });
        b.setNegativeButton(SaragramStrings.get("cancel"), null);
        showDialog(b.create());
    }

    @Override
    public void onActivityResultFragment(int requestCode, int resultCode, Intent data) {
        super.onActivityResultFragment(requestCode, resultCode, data);
        if (resultCode != Activity.RESULT_OK || data == null || data.getData() == null || getParentActivity() == null) {
            return;
        }
        Uri uri = data.getData();
        if (requestCode == REQ_EXPORT_LANG) {
            boolean ok = SaragramCustomLanguageManager.exportToUri(getParentActivity(), uri);
            if (ok) SaragramUi.showBulletinSafe(this, R.raw.contact_check, SaragramStrings.get("custom_lang_exported"));
        } else if (requestCode == REQ_IMPORT_LANG) {
            boolean ok = SaragramCustomLanguageManager.importFromUri(getParentActivity(), uri);
            if (ok) {
                notifyLanguageChanged();
                SaragramUi.showBulletinSafe(this, R.raw.contact_check, SaragramStrings.get("custom_lang_imported"));
                refresh();
            } else {
                SaragramUi.showErrorBulletinSafe(this, SaragramStrings.get("custom_lang_import_failed"));
            }
        }
    }
}

package org.telegram.saragram;

import android.content.Context;
import android.view.View;

import org.telegram.messenger.BuildConfig;
import org.telegram.messenger.browser.Browser;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;

public class SaragramSettingsActivity extends UniversalFragment {

    private static final int ID_CAT_PROXY = 1;
    private static final int ID_CAT_GENERAL = 2;
    private static final int ID_CAT_CHAT = 3;
    private static final int ID_CAT_ACCESSIBILITY = 4;

    private static final int ID_AUTO_CHECK_UPDATES = 40;
    private static final int ID_CHECK_UPDATES_NOW = 41;
    private static final int ID_OPEN_CHANNEL = 42;
    private static final int ID_OPEN_GITHUB = 43;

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
    public void onResume() {
        super.onResume();
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(false);
        }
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
        return SaragramStrings.get("settings_title");
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asHeader(SaragramStrings.get("sec_categories")));
        items.add(UItem.asButton(ID_CAT_PROXY, SaragramStrings.get("cat_proxy"), SaragramProxyManager.getCurrentSummary()));
        items.add(UItem.asButton(ID_CAT_GENERAL, SaragramStrings.get("cat_general")));
        items.add(UItem.asButton(ID_CAT_CHAT, SaragramStrings.get("cat_chat")));
        items.add(UItem.asButton(ID_CAT_ACCESSIBILITY, SaragramStrings.get("cat_accessibility")));
        items.add(UItem.asShadow(SaragramStrings.get("sec_categories_info")));

        items.add(UItem.asHeader(SaragramStrings.get("sec_updates_about")));
        items.add(UItem.asCheck(ID_AUTO_CHECK_UPDATES, SaragramStrings.get("auto_check_updates"))
                .setChecked(SaragramConfig.isAutoCheckUpdatesEnabled()));
        items.add(UItem.asButton(ID_CHECK_UPDATES_NOW, SaragramStrings.get("check_updates_now"), "v" + BuildConfig.SARAGRAM_VERSION));
        items.add(UItem.asButton(ID_OPEN_CHANNEL, SaragramStrings.get("open_channel")));
        items.add(UItem.asButton(ID_OPEN_GITHUB, SaragramStrings.get("open_github")));
        items.add(UItem.asShadow(SaragramStrings.format(
                "about_footer_fmt",
                BuildConfig.SARAGRAM_VERSION
        )));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        switch (item.id) {
            case ID_CAT_PROXY:
                presentFragment(new SaragramProxySettingsActivity());
                return;
            case ID_CAT_GENERAL:
                presentFragment(new SaragramGeneralSettingsActivity());
                return;
            case ID_CAT_CHAT:
                presentFragment(new SaragramChatSettingsActivity());
                return;
            case ID_CAT_ACCESSIBILITY:
                presentFragment(new SaragramAccessibilitySettingsActivity());
                return;
            case ID_AUTO_CHECK_UPDATES:
                SaragramConfig.setAutoCheckUpdatesEnabled(!SaragramConfig.isAutoCheckUpdatesEnabled());
                listView.adapter.update(true);
                return;
            case ID_CHECK_UPDATES_NOW:
                SaragramUpdater.checkForUpdates(getParentActivity(), true);
                return;
            case ID_OPEN_CHANNEL:
                if (getParentActivity() != null) {
                    Browser.openUrl(getParentActivity(), SaragramUpdater.CHANNEL_URL);
                }
                return;
            case ID_OPEN_GITHUB:
                if (getParentActivity() != null) {
                    Browser.openUrl(getParentActivity(), SaragramUpdater.REPO_URL);
                }
                return;
            default:
                return;
        }
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }
}

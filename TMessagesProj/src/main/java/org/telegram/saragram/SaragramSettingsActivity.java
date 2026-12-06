package org.telegram.saragram;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BuildConfig;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.browser.Browser;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;
import java.util.List;

public class SaragramSettingsActivity extends UniversalFragment {

    private static final int REQ_EXPORT_BACKUP = 7492;
    private static final int REQ_IMPORT_BACKUP = 7493;

    private static final int ID_SEARCH = 900;

    private static final int ID_CAT_PROXY = 1;
    private static final int ID_CAT_PRIVACY = 2;
    private static final int ID_CAT_GENERAL = 3;
    private static final int ID_CAT_CHAT = 4;
    private static final int ID_CAT_ACCESSIBILITY = 5;

    private static final int ID_BACKUP_EXPORT = 30;
    private static final int ID_BACKUP_IMPORT = 31;
    private static final int ID_QUICK_CACHE_CLEAN = 32;
    private static final int ID_SELECTIVE_CACHE_CLEAN = 33;
    private static final int ID_BOOKMARKS = 34;
    private static final int ID_QUICK_NOTES = 35;
    private static final int ID_REMINDERS = 36;
    private static final int ID_SCHEDULED_CALLS = 38;
    private static final int ID_LOCAL_GIFS = 37;

    private long cachedSizeBytes = -1L;
    private boolean cleaningCache = false;
    private String searchQuery = "";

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

        if (actionBar != null) {
            ActionBarMenu menu = actionBar.createMenu();
            ActionBarMenuItem searchItem = menu.addItem(ID_SEARCH, R.drawable.outline_header_search)
                    .setIsSearchField(true)
                    .setActionBarMenuItemSearchListener(new ActionBarMenuItem.ActionBarMenuItemSearchListener() {
                        @Override
                        public void onSearchExpand() {
                            if (listView != null && listView.adapter != null) {
                                listView.adapter.update(true);
                            }
                        }

                        @Override
                        public void onSearchCollapse() {
                            searchQuery = "";
                            if (listView != null && listView.adapter != null) {
                                listView.adapter.update(true);
                            }
                        }

                        @Override
                        public void onTextChanged(EditText editText) {
                            searchQuery = editText != null && editText.getText() != null
                                    ? editText.getText().toString().trim()
                                    : "";
                            if (listView != null && listView.adapter != null) {
                                listView.adapter.update(true);
                            }
                        }
                    });
            searchItem.setSearchFieldHint(SaragramStrings.get("settings_search_hint"));
            searchItem.setContentDescription(SaragramStrings.get("settings_search_hint"));
        }

        return fragmentView;
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshCacheSize();
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(false);
        }
    }

    private void refreshCacheSize() {
        if (getParentActivity() == null) {
            return;
        }
        SaragramCacheCleaner.computeCacheSizeAsync(getParentActivity(), bytes -> {
            cachedSizeBytes = bytes;
            if (listView != null && listView.adapter != null) {
                listView.adapter.update(true);
            }
        });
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
        if (!TextUtils.isEmpty(searchQuery)) {
            List<SaragramSettingsSearch.Entry> matches = SaragramSettingsSearch.search(searchQuery);
            if (matches.isEmpty()) {
                items.add(UItem.asShadow(SaragramStrings.get("settings_search_empty")));
                return;
            }
            items.add(UItem.asHeader(SaragramStrings.format("settings_search_results_fmt", matches.size())));
            for (SaragramSettingsSearch.Entry e : matches) {
                String title = SaragramStrings.get(e.titleKey);
                if (e.isToggle()) {
                    items.add(UItem.asCheck(e.id, title).setChecked(e.getter.get()));
                } else {
                    items.add(UItem.asButton(e.id, title, SaragramStrings.get(e.categoryKey)));
                }
            }
            return;
        }

        items.add(UItem.asHeader(SaragramStrings.get("sec_categories")));
        items.add(UItem.asButton(ID_CAT_PROXY, SaragramStrings.get("cat_proxy"), SaragramProxyManager.getCurrentSummary()));
        items.add(UItem.asButton(
                ID_CAT_PRIVACY,
                SaragramStrings.get("cat_privacy"),
                SaragramConfig.isAnyGhostActive() ? SaragramStrings.get("cat_privacy_on") : ""
        ));
        items.add(UItem.asButton(ID_CAT_GENERAL, SaragramStrings.get("cat_general")));
        items.add(UItem.asButton(ID_CAT_CHAT, SaragramStrings.get("cat_chat")));
        items.add(UItem.asButton(ID_CAT_ACCESSIBILITY, SaragramStrings.get("cat_accessibility")));
        items.add(UItem.asShadow(SaragramStrings.get("sec_categories_info")));

        items.add(UItem.asHeader(SaragramStrings.get("sec_backup")));
        String cacheVal = (cachedSizeBytes < 0 || cleaningCache)
                ? SaragramStrings.get("cache_calculating")
                : AndroidUtilities.formatFileSize(cachedSizeBytes);
        items.add(UItem.asButton(ID_QUICK_CACHE_CLEAN, SaragramStrings.get("quick_cache_clean"), cacheVal));
        items.add(UItem.asButton(ID_SELECTIVE_CACHE_CLEAN, SaragramStrings.get("selective_cache_clean")));
        items.add(UItem.asButton(ID_BOOKMARKS, SaragramStrings.get("bookmarks_title")));
        items.add(UItem.asButton(ID_QUICK_NOTES, SaragramStrings.get("quick_notes_title")));
        items.add(UItem.asButton(ID_REMINDERS, SaragramStrings.get("reminders_title")));
        items.add(UItem.asButton(ID_SCHEDULED_CALLS, SaragramStrings.get("call_schedule_manager_title")));
        items.add(UItem.asButton(ID_LOCAL_GIFS, SaragramStrings.get("local_gifs_title")));
        items.add(UItem.asButton(ID_BACKUP_EXPORT, SaragramStrings.get("backup_export")));
        items.add(UItem.asButton(ID_BACKUP_IMPORT, SaragramStrings.get("backup_import")));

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
        if (item.id >= 5000) {
            SaragramSettingsSearch.Entry entry = SaragramSettingsSearch.findById(item.id);
            if (entry != null) {
                if (entry.isToggle()) {
                    boolean next = !entry.getter.get();
                    entry.setter.set(next);
                    getNotificationCenter().postNotificationName(NotificationCenter.updateInterfaces, 0);
                    listView.adapter.update(true);
                } else if (entry.action != null) {
                    entry.action.run(this);
                }
            }
            return;
        }
        switch (item.id) {
            case ID_CAT_PROXY:
                presentFragment(new SaragramProxySettingsActivity());
                return;
            case ID_CAT_PRIVACY:
                presentFragment(new SaragramPrivacySettingsActivity());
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
            case ID_BACKUP_EXPORT:
                launchBackupExport();
                return;
            case ID_BACKUP_IMPORT:
                launchBackupImport();
                return;
            case ID_QUICK_CACHE_CLEAN:
                confirmAndCleanCache();
                return;
            case ID_SELECTIVE_CACHE_CLEAN:
                SaragramCacheCleaner.showSelectiveCleanerDialog(getParentActivity(), this, this::refreshCacheSize);
                return;
            case ID_BOOKMARKS:
                presentFragment(new SaragramBookmarksActivity());
                return;
            case ID_QUICK_NOTES:
                presentFragment(new SaragramQuickNotesActivity());
                return;
            case ID_REMINDERS:
                presentFragment(new SaragramRemindersActivity());
                return;
            case ID_SCHEDULED_CALLS:
                presentFragment(new SaragramScheduledCallsActivity());
                return;
            case ID_LOCAL_GIFS:
                presentFragment(new SaragramLocalGifsActivity());
                return;
            case ID_AUTO_CHECK_UPDATES:
                SaragramConfig.setAutoCheckUpdatesEnabled(!SaragramConfig.isAutoCheckUpdatesEnabled());
                listView.adapter.update(true);
                return;
            case ID_CHECK_UPDATES_NOW:
                SaragramUpdater.checkForUpdates(getParentActivity(), true);
                return;
            case ID_OPEN_CHANNEL:
                getMessagesController().openByUserName("avanet_team", this, 1);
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

    private void confirmAndCleanCache() {
        if (getParentActivity() == null || cleaningCache) {
            return;
        }
        if (cachedSizeBytes == 0L) {
            BulletinFactory.of(this).createSimpleBulletin(
                    R.raw.contact_check,
                    SaragramStrings.get("cache_already_clean")
            ).show();
            return;
        }
        String sizeStr = cachedSizeBytes > 0 ? AndroidUtilities.formatFileSize(cachedSizeBytes) : "...";
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(SaragramStrings.get("quick_cache_clean"));
        builder.setMessage(SaragramStrings.format("cache_clean_confirm_fmt", sizeStr));
        builder.setPositiveButton(SaragramStrings.get("clear"), (d, w) -> {
            cleaningCache = true;
            if (listView != null && listView.adapter != null) {
                listView.adapter.update(true);
            }
            SaragramCacheCleaner.clearCacheAsync(getParentActivity(), freed -> {
                cleaningCache = false;
                refreshCacheSize();
                String msg = freed > 0
                        ? SaragramStrings.format("cache_clean_done_fmt", AndroidUtilities.formatFileSize(freed))
                        : SaragramStrings.get("cache_already_clean");
                BulletinFactory.of(this).createSimpleBulletin(R.raw.contact_check, msg).show();
                SaragramAccessibility.announce(msg);
            });
        });
        builder.setNegativeButton(SaragramStrings.get("cancel"), null);
        showDialog(builder.create());
    }

    private void launchBackupExport() {
        try {
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("application/json");
            intent.putExtra(Intent.EXTRA_TITLE, "saragram_settings_backup.json");
            startActivityForResult(intent, REQ_EXPORT_BACKUP);
        } catch (Exception ignore) {
            BulletinFactory.of(this).createErrorBulletin(SaragramStrings.get("backup_export_failed")).show();
        }
    }

    private void launchBackupImport() {
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"application/json", "text/plain", "application/octet-stream"});
            startActivityForResult(intent, REQ_IMPORT_BACKUP);
        } catch (Exception ignore) {
            BulletinFactory.of(this).createErrorBulletin(SaragramStrings.get("backup_import_failed")).show();
        }
    }

    @Override
    public void onActivityResultFragment(int requestCode, int resultCode, Intent data) {
        super.onActivityResultFragment(requestCode, resultCode, data);
        if (resultCode != Activity.RESULT_OK || data == null || data.getData() == null || getParentActivity() == null) {
            return;
        }
        Uri uri = data.getData();
        if (requestCode == REQ_EXPORT_BACKUP) {
            boolean ok = SaragramBackupManager.exportToUri(getParentActivity(), uri);
            if (ok) {
                BulletinFactory.of(this).createSimpleBulletin(
                        R.raw.contact_check,
                        SaragramStrings.get("backup_export_ok")
                ).show();
            } else {
                BulletinFactory.of(this).createErrorBulletin(SaragramStrings.get("backup_export_failed")).show();
            }
        } else if (requestCode == REQ_IMPORT_BACKUP) {
            boolean ok = SaragramBackupManager.importFromUri(getParentActivity(), uri);
            if (ok) {
                getNotificationCenter().postNotificationName(NotificationCenter.updateInterfaces, 0);
                getNotificationCenter().postNotificationName(NotificationCenter.mainUserInfoChanged);
                getNotificationCenter().postNotificationName(NotificationCenter.dialogFiltersUpdated);
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
                BulletinFactory.of(this).createSimpleBulletin(
                        R.raw.contact_check,
                        SaragramStrings.get("backup_import_ok")
                ).show();
            } else {
                BulletinFactory.of(this).createErrorBulletin(SaragramStrings.get("backup_import_failed")).show();
            }
        }
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }
}

package org.telegram.saragram;

import android.content.Context;
import android.view.View;

import org.telegram.messenger.NotificationCenter;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Adapters.DialogsSearchAdapter;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;

public class SaragramPrivacySettingsActivity extends UniversalFragment {

    private static final int ID_GHOST_DONT_READ = 1;
    private static final int ID_GHOST_DONT_TYPE = 2;
    private static final int ID_GHOST_STAY_OFFLINE = 3;
    private static final int ID_GHOST_READ_ON_SEND = 4;

    private static final int ID_ANTI_DELETE = 10;
    private static final int ID_ANTI_DELETE_STYLE = 13;
    private static final int ID_SAVE_EDIT_HISTORY = 11;
    private static final int ID_CLEAR_ANTIDELETE_DATA = 12;

    private static final int ID_SAVE_TIMED_MEDIA = 38;
    private static final int ID_ALLOW_TIMED_SCREENSHOT = 39;
    private static final int ID_ALLOW_RESTRICTED_CONTENT = 40;

    private static final int ID_LOCAL_CHAT_LOCK = 20;
    private static final int ID_CHAT_LOCK_BIOMETRIC = 26;
    private static final int ID_SET_CHAT_LOCK_PIN = 21;
    private static final int ID_SET_DECOY_PIN = 27;
    private static final int ID_HIDDEN_CHATS_ENABLED = 28;
    private static final int ID_OPEN_HIDDEN_VAULT = 29;
    private static final int ID_HIDE_LOCKED_NOTIF = 32;
    private static final int ID_SCREEN_SECURITY = 33;
    private static final int ID_CONTACT_TRACKER = 34;
    private static final int ID_SCREENSHOT_ALERT = 35;
    private static final int ID_SCREENSHOT_LOG = 36;
    private static final int ID_NO_FORWARDS_SHORTCUT = 37;
    private static final int ID_STRIP_PHOTO_EXIF = 22;
    private static final int ID_DISABLE_CLOUD_DRAFTS = 23;
    private static final int ID_DISABLE_SEARCH_HISTORY = 24;
    private static final int ID_CLEAR_SEARCH_HISTORY = 25;

    private static final int ID_HIDE_PROXY_SPONSOR = 30;
    private static final int ID_DISABLE_ADS = 31;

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
        return SaragramStrings.get("cat_privacy");
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asHeader(SaragramStrings.get("sec_ghost_mode")));
        items.add(UItem.asCheck(ID_GHOST_DONT_READ, SaragramStrings.get("ghost_dont_read"))
                .setChecked(SaragramConfig.isGhostDontRead()));
        items.add(UItem.asCheck(ID_GHOST_DONT_TYPE, SaragramStrings.get("ghost_dont_type"))
                .setChecked(SaragramConfig.isGhostDontType()));
        items.add(UItem.asCheck(ID_GHOST_STAY_OFFLINE, SaragramStrings.get("ghost_stay_offline"))
                .setChecked(SaragramConfig.isGhostStayOffline()));
        items.add(UItem.asCheck(ID_GHOST_READ_ON_SEND, SaragramStrings.get("ghost_read_on_send"))
                .setChecked(SaragramConfig.isGhostReadOnSend()));
        items.add(UItem.asShadow(SaragramStrings.get("sec_ghost_info")));

        items.add(UItem.asHeader(SaragramStrings.get("sec_anti_delete")));
        items.add(UItem.asCheck(ID_ANTI_DELETE, SaragramStrings.get("anti_delete_enabled"))
                .setChecked(SaragramConfig.isAntiDeleteEnabled()));
        items.add(UItem.asButton(ID_ANTI_DELETE_STYLE, SaragramStrings.get("antidelete_style_title"), SaragramAntiDeleteStyleActivity.getSummary()));
        items.add(UItem.asCheck(ID_SAVE_EDIT_HISTORY, SaragramStrings.get("save_edit_history"))
                .setChecked(SaragramConfig.isSaveEditHistoryEnabled()));
        items.add(UItem.asButton(ID_CLEAR_ANTIDELETE_DATA, SaragramStrings.get("clear_antidelete_data")));
        items.add(UItem.asShadow(SaragramStrings.get("sec_antidelete_info")));

        items.add(UItem.asHeader(SaragramStrings.get("sec_local_privacy")));
        items.add(UItem.asCheck(ID_LOCAL_CHAT_LOCK, SaragramStrings.get("local_chat_lock"))
                .setChecked(SaragramConfig.isLocalChatLockEnabled()));
        items.add(UItem.asCheck(ID_CHAT_LOCK_BIOMETRIC, SaragramStrings.get("chat_lock_biometric"))
                .setChecked(SaragramConfig.isChatLockBiometricEnabled()));
        items.add(UItem.asButton(
                ID_SET_CHAT_LOCK_PIN,
                SaragramStrings.get("chat_lock_change_pin"),
                SaragramChatLockManager.hasPin() ? SaragramStrings.get("chat_lock_pin_set") : SaragramStrings.get("chat_lock_pin_not_set")
        ));
        items.add(UItem.asButton(
                ID_SET_DECOY_PIN,
                SaragramStrings.get("chat_lock_decoy_pin"),
                SaragramChatLockManager.hasDecoyPin() ? SaragramStrings.get("chat_lock_pin_set") : SaragramStrings.get("chat_lock_pin_not_set")
        ));
        items.add(UItem.asCheck(ID_HIDDEN_CHATS_ENABLED, SaragramStrings.get("hidden_chats_enabled"))
                .setChecked(SaragramConfig.isHiddenChatsEnabled()));
        if (SaragramConfig.isHiddenChatsEnabled()) {
            items.add(UItem.asButton(ID_OPEN_HIDDEN_VAULT, SaragramStrings.get("hidden_chats_open")));
        }
        items.add(UItem.asCheck(ID_HIDE_LOCKED_NOTIF, SaragramStrings.get("hide_locked_notif_preview"))
                .setChecked(SaragramConfig.isHideLockedNotificationPreview()));
        items.add(UItem.asCheck(ID_SCREEN_SECURITY, SaragramStrings.get("screen_security_flag"))
                .setChecked(SaragramConfig.isScreenSecurityEnabled()));
        items.add(UItem.asCheck(ID_CONTACT_TRACKER, SaragramStrings.get("contact_change_tracker"))
                .setChecked(SaragramConfig.isContactChangeTrackerEnabled()));
        items.add(UItem.asCheck(ID_SCREENSHOT_ALERT, SaragramStrings.get("screenshot_alert_enabled"))
                .setChecked(SaragramConfig.isScreenshotAlertEnabled()));
        items.add(UItem.asButton(ID_SCREENSHOT_LOG, SaragramStrings.get("screenshot_log_title")));
        items.add(UItem.asCheck(ID_NO_FORWARDS_SHORTCUT, SaragramStrings.get("no_forwards_shortcut"))
                .setChecked(SaragramConfig.isNoForwardsShortcutEnabled()));
        items.add(UItem.asCheck(ID_SAVE_TIMED_MEDIA, SaragramStrings.get("save_timed_media_enabled"))
                .setChecked(SaragramConfig.isSaveTimedMediaEnabled()));
        items.add(UItem.asCheck(ID_ALLOW_TIMED_SCREENSHOT, SaragramStrings.get("allow_timed_media_screenshot"))
                .setChecked(SaragramConfig.isAllowTimedMediaScreenshot()));
        items.add(UItem.asCheck(ID_ALLOW_RESTRICTED_CONTENT, SaragramStrings.get("allow_restricted_content"))
                .setChecked(SaragramConfig.isAllowRestrictedContent()));
        items.add(UItem.asCheck(ID_STRIP_PHOTO_EXIF, SaragramStrings.get("strip_photo_exif"))
                .setChecked(SaragramConfig.isStripPhotoExif()));
        items.add(UItem.asCheck(ID_DISABLE_CLOUD_DRAFTS, SaragramStrings.get("disable_cloud_drafts"))
                .setChecked(SaragramConfig.isDisableCloudDrafts()));
        items.add(UItem.asCheck(ID_DISABLE_SEARCH_HISTORY, SaragramStrings.get("disable_search_history"))
                .setChecked(SaragramConfig.isDisableSaveSearchHistory()));
        items.add(UItem.asButton(ID_CLEAR_SEARCH_HISTORY, SaragramStrings.get("clear_search_history")));

        items.add(UItem.asHeader(SaragramStrings.get("sec_ads_sponsor")));
        items.add(UItem.asCheck(ID_HIDE_PROXY_SPONSOR, SaragramStrings.get("hide_proxy_sponsor"))
                .setChecked(SaragramConfig.isHideProxySponsor()));
        items.add(UItem.asCheck(ID_DISABLE_ADS, SaragramStrings.get("disable_ads"))
                .setChecked(SaragramConfig.isDisableAds()));
        items.add(UItem.asShadow(SaragramStrings.get("sec_ads_sponsor_info")));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        switch (item.id) {
            case ID_GHOST_DONT_READ:
                SaragramConfig.setGhostDontRead(!SaragramConfig.isGhostDontRead());
                break;
            case ID_GHOST_DONT_TYPE:
                SaragramConfig.setGhostDontType(!SaragramConfig.isGhostDontType());
                break;
            case ID_GHOST_STAY_OFFLINE:
                SaragramConfig.setGhostStayOffline(!SaragramConfig.isGhostStayOffline());
                break;
            case ID_GHOST_READ_ON_SEND:
                SaragramConfig.setGhostReadOnSend(!SaragramConfig.isGhostReadOnSend());
                break;
            case ID_ANTI_DELETE:
                SaragramConfig.setAntiDeleteEnabled(!SaragramConfig.isAntiDeleteEnabled());
                break;
            case ID_ANTI_DELETE_STYLE:
                presentFragment(new SaragramAntiDeleteStyleActivity());
                return;
            case ID_SAVE_TIMED_MEDIA:
                SaragramConfig.setSaveTimedMediaEnabled(!SaragramConfig.isSaveTimedMediaEnabled());
                break;
            case ID_ALLOW_TIMED_SCREENSHOT:
                SaragramConfig.setAllowTimedMediaScreenshot(!SaragramConfig.isAllowTimedMediaScreenshot());
                break;
            case ID_ALLOW_RESTRICTED_CONTENT:
                SaragramConfig.setAllowRestrictedContent(!SaragramConfig.isAllowRestrictedContent());
                getNotificationCenter().postNotificationName(NotificationCenter.updateInterfaces, 0);
                break;
            case ID_SAVE_EDIT_HISTORY:
                SaragramConfig.setSaveEditHistoryEnabled(!SaragramConfig.isSaveEditHistoryEnabled());
                break;
            case ID_CLEAR_ANTIDELETE_DATA:
                if (getParentActivity() != null) {
                    new AlertDialog.Builder(getParentActivity())
                            .setTitle(SaragramStrings.get("clear_antidelete_data"))
                            .setMessage(SaragramStrings.get("clear_antidelete_confirm"))
                            .setPositiveButton(SaragramStrings.get("clear"), (d, w) -> {
                                SaragramAntiDeleteManager.clearAll();
                                BulletinFactory.of(this).createSimpleBulletin(org.telegram.messenger.R.raw.contact_check, SaragramStrings.get("clear_antidelete_done")).show();
                            })
                            .setNegativeButton(SaragramStrings.get("cancel"), null)
                            .show();
                }
                return;
            case ID_LOCAL_CHAT_LOCK:
                SaragramConfig.setLocalChatLockEnabled(!SaragramConfig.isLocalChatLockEnabled());
                break;
            case ID_CHAT_LOCK_BIOMETRIC:
                SaragramConfig.setChatLockBiometricEnabled(!SaragramConfig.isChatLockBiometricEnabled());
                break;
            case ID_SET_CHAT_LOCK_PIN:
                SaragramChatLockManager.promptCreatePin(getParentActivity(), this, () -> {
                    BulletinFactory.of(this).createSimpleBulletin(org.telegram.messenger.R.raw.contact_check, SaragramStrings.get("chat_lock_pin_saved")).show();
                    if (listView != null && listView.adapter != null) {
                        listView.adapter.update(true);
                    }
                });
                return;
            case ID_SET_DECOY_PIN:
                SaragramChatLockManager.promptSetDecoyPin(getParentActivity(), this);
                return;
            case ID_HIDDEN_CHATS_ENABLED:
                SaragramConfig.setHiddenChatsEnabled(!SaragramConfig.isHiddenChatsEnabled());
                getNotificationCenter().postNotificationName(NotificationCenter.dialogsNeedReload);
                break;
            case ID_OPEN_HIDDEN_VAULT:
                SaragramHiddenChatsManager.openVaultFromHost(this);
                return;
            case ID_HIDE_LOCKED_NOTIF:
                SaragramConfig.setHideLockedNotificationPreview(!SaragramConfig.isHideLockedNotificationPreview());
                break;
            case ID_SCREEN_SECURITY:
                SaragramConfig.setScreenSecurityEnabled(!SaragramConfig.isScreenSecurityEnabled());
                if (getParentActivity() instanceof org.telegram.ui.LaunchActivity) {
                    ((org.telegram.ui.LaunchActivity) getParentActivity()).applySaragramScreenSecurity();
                }
                BulletinFactory.of(this).createSimpleBulletin(org.telegram.messenger.R.raw.contact_check, SaragramStrings.get("screen_security_applied")).show();
                break;
            case ID_CONTACT_TRACKER:
                SaragramConfig.setContactChangeTrackerEnabled(!SaragramConfig.isContactChangeTrackerEnabled());
                break;
            case ID_SCREENSHOT_ALERT:
                SaragramConfig.setScreenshotAlertEnabled(!SaragramConfig.isScreenshotAlertEnabled());
                break;
            case ID_SCREENSHOT_LOG:
                SaragramScreenshotTracker.showLogDialog(getParentActivity(), this);
                return;
            case ID_NO_FORWARDS_SHORTCUT:
                SaragramConfig.setNoForwardsShortcutEnabled(!SaragramConfig.isNoForwardsShortcutEnabled());
                break;
            case ID_STRIP_PHOTO_EXIF:
                SaragramConfig.setStripPhotoExif(!SaragramConfig.isStripPhotoExif());
                break;
            case ID_DISABLE_CLOUD_DRAFTS:
                SaragramConfig.setDisableCloudDrafts(!SaragramConfig.isDisableCloudDrafts());
                break;
            case ID_DISABLE_SEARCH_HISTORY:
                SaragramConfig.setDisableSaveSearchHistory(!SaragramConfig.isDisableSaveSearchHistory());
                break;
            case ID_CLEAR_SEARCH_HISTORY:
                DialogsSearchAdapter.clearRecentSearch(currentAccount);
                BulletinFactory.of(this).createSimpleBulletin(org.telegram.messenger.R.raw.contact_check, SaragramStrings.get("search_history_cleared")).show();
                SaragramAccessibility.announce(SaragramStrings.get("search_history_cleared"));
                return;
            case ID_HIDE_PROXY_SPONSOR:
                SaragramConfig.setHideProxySponsor(!SaragramConfig.isHideProxySponsor());
                getMessagesController().checkPromoInfo(true);
                getNotificationCenter().postNotificationName(NotificationCenter.dialogsNeedReload);
                break;
            case ID_DISABLE_ADS:
                SaragramConfig.setDisableAds(!SaragramConfig.isDisableAds());
                break;
            default:
                return;
        }
        listView.adapter.update(true);
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }
}

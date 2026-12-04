package org.telegram.saragram;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;

public class SaragramGeneralSettingsActivity extends UniversalFragment {

    private static final int REQ_PICK_FONT = 7491;

    private static final int ID_APP_FONT = 1;
    private static final int ID_IMPORT_FONT = 2;

    private static final int ID_JALALI_MODE = 10;
    private static final int ID_SHOW_TIME_SECONDS = 11;

    private static final int ID_SHOW_NAME_HEADER = 20;
    private static final int ID_HIDE_STORIES = 21;
    private static final int ID_HIDE_FAB = 22;
    private static final int ID_DISABLE_SWIPE_ARCHIVE = 23;
    private static final int ID_DISABLE_FOLDER_SWIPE = 24;
    private static final int ID_HIDE_ALL_CHATS_TAB = 25;
    private static final int ID_SHOW_DIRECT_PHONE = 26;
    private static final int ID_SHOW_MARK_ALL_READ = 27;

    private static final int ID_HIDE_PHONE_SETTINGS = 30;
    private static final int ID_HIDE_PHONE_PROFILE = 31;
    private static final int ID_SHOW_ID_PROFILE = 32;
    private static final int ID_SHOW_DC_PROFILE = 33;
    private static final int ID_SHOW_ACCOUNT_AGE = 34;
    private static final int ID_HIDE_CHAT_AVATARS = 35;
    private static final int ID_DISABLE_STICKER_AUTOPLAY = 36;
    private static final int ID_DISABLE_HEAVY_BLUR = 37;
    private static final int ID_EXACT_FILE_SIZE = 38;
    private static final int ID_CONFIRM_EXIT_APP = 39;

    private static final int ID_OPEN_LINKS_EXTERNAL = 40;
    private static final int ID_CLEAN_TRACKING_LINKS = 41;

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
        return SaragramStrings.get("cat_general");
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asHeader(SaragramStrings.get("sec_fonts")));
        items.add(UItem.asButton(ID_APP_FONT, SaragramStrings.get("app_font"), SaragramFontManager.getCurrentFontLabel()));
        items.add(UItem.asButton(ID_IMPORT_FONT, SaragramStrings.get("import_custom_font")));
        items.add(UItem.asShadow(SaragramStrings.get("sec_fonts_info")));

        items.add(UItem.asHeader(SaragramStrings.get("sec_calendar")));
        items.add(UItem.asButton(ID_JALALI_MODE, SaragramStrings.get("jalali_mode"), getJalaliModeLabel()));
        items.add(UItem.asCheck(ID_SHOW_TIME_SECONDS, SaragramStrings.get("show_time_seconds"))
                .setChecked(SaragramConfig.isShowTimeSeconds()));
        items.add(UItem.asShadow(SaragramStrings.get("sec_calendar_info")));

        items.add(UItem.asHeader(SaragramStrings.get("sec_header_chatlist")));
        items.add(UItem.asCheck(ID_SHOW_NAME_HEADER, SaragramStrings.get("show_name_in_header"))
                .setChecked(SaragramConfig.isShowNameInHeader()));
        items.add(UItem.asCheck(ID_HIDE_STORIES, SaragramStrings.get("hide_stories"))
                .setChecked(SaragramConfig.isHideStories()));
        items.add(UItem.asCheck(ID_HIDE_FAB, SaragramStrings.get("hide_fab"))
                .setChecked(SaragramConfig.isHideFab()));
        items.add(UItem.asCheck(ID_DISABLE_SWIPE_ARCHIVE, SaragramStrings.get("disable_swipe_archive"))
                .setChecked(SaragramConfig.isDisableSwipeArchive()));
        items.add(UItem.asCheck(ID_DISABLE_FOLDER_SWIPE, SaragramStrings.get("disable_folder_swipe"))
                .setChecked(SaragramConfig.isDisableFolderSwipe()));
        items.add(UItem.asCheck(ID_HIDE_ALL_CHATS_TAB, SaragramStrings.get("hide_all_chats_tab"))
                .setChecked(SaragramConfig.isHideAllChatsTab()));
        items.add(UItem.asCheck(ID_SHOW_DIRECT_PHONE, SaragramStrings.get("show_direct_phone_chat"))
                .setChecked(SaragramConfig.isShowDirectChatByPhone()));
        items.add(UItem.asCheck(ID_SHOW_MARK_ALL_READ, SaragramStrings.get("show_mark_all_read"))
                .setChecked(SaragramConfig.isShowMarkAllRead()));

        items.add(UItem.asHeader(SaragramStrings.get("sec_general_ui")));
        items.add(UItem.asCheck(ID_HIDE_PHONE_SETTINGS, SaragramStrings.get("hide_phone_settings"))
                .setChecked(SaragramConfig.isHidePhoneInSettings()));
        items.add(UItem.asCheck(ID_HIDE_PHONE_PROFILE, SaragramStrings.get("hide_phone_profile"))
                .setChecked(SaragramConfig.isHidePhoneInProfile()));
        items.add(UItem.asCheck(ID_SHOW_ID_PROFILE, SaragramStrings.get("show_id_profile"))
                .setChecked(SaragramConfig.isShowIdInProfile()));
        items.add(UItem.asCheck(ID_SHOW_DC_PROFILE, SaragramStrings.get("show_dc_profile"))
                .setChecked(SaragramConfig.isShowDcInProfile()));
        items.add(UItem.asCheck(ID_SHOW_ACCOUNT_AGE, SaragramStrings.get("show_account_age"))
                .setChecked(SaragramConfig.isShowAccountAgeInProfile()));
        items.add(UItem.asCheck(ID_HIDE_CHAT_AVATARS, SaragramStrings.get("hide_chat_avatars"))
                .setChecked(SaragramConfig.isHideChatAvatars()));
        items.add(UItem.asCheck(ID_DISABLE_STICKER_AUTOPLAY, SaragramStrings.get("disable_sticker_emoji_autoplay"))
                .setChecked(SaragramConfig.isDisableStickerEmojiAutoplay()));
        items.add(UItem.asCheck(ID_DISABLE_HEAVY_BLUR, SaragramStrings.get("disable_heavy_blur"))
                .setChecked(SaragramConfig.isDisableHeavyBlur()));
        items.add(UItem.asCheck(ID_EXACT_FILE_SIZE, SaragramStrings.get("exact_file_size"))
                .setChecked(SaragramConfig.isExactFileSize()));
        items.add(UItem.asCheck(ID_CONFIRM_EXIT_APP, SaragramStrings.get("confirm_exit_app"))
                .setChecked(SaragramConfig.isConfirmExitApp()));
        items.add(UItem.asShadow(SaragramStrings.get("sec_general_ui_info")));

        items.add(UItem.asHeader(SaragramStrings.get("sec_links")));
        items.add(UItem.asCheck(ID_OPEN_LINKS_EXTERNAL, SaragramStrings.get("open_links_external"))
                .setChecked(SaragramConfig.isOpenLinksExternal()));
        items.add(UItem.asCheck(ID_CLEAN_TRACKING_LINKS, SaragramStrings.get("clean_tracking_links"))
                .setChecked(SaragramConfig.isCleanTrackingLinks()));
        items.add(UItem.asShadow(SaragramStrings.get("sec_links_info")));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        switch (item.id) {
            case ID_APP_FONT:
                showFontPickerDialog();
                return;
            case ID_IMPORT_FONT:
                launchFontFilePicker();
                return;
            case ID_JALALI_MODE:
                showJalaliModeDialog();
                return;
            case ID_SHOW_TIME_SECONDS:
                SaragramConfig.setShowTimeSeconds(!SaragramConfig.isShowTimeSeconds());
                LocaleController.getInstance().recreateFormatters();
                getNotificationCenter().postNotificationName(NotificationCenter.updateInterfaces, 0);
                break;
            case ID_SHOW_NAME_HEADER:
                SaragramConfig.setShowNameInHeader(!SaragramConfig.isShowNameInHeader());
                getNotificationCenter().postNotificationName(NotificationCenter.mainUserInfoChanged);
                break;
            case ID_HIDE_STORIES:
                SaragramConfig.setHideStories(!SaragramConfig.isHideStories());
                getNotificationCenter().postNotificationName(NotificationCenter.storiesUpdated);
                break;
            case ID_HIDE_FAB:
                SaragramConfig.setHideFab(!SaragramConfig.isHideFab());
                getNotificationCenter().postNotificationName(NotificationCenter.updateInterfaces, 0);
                break;
            case ID_DISABLE_SWIPE_ARCHIVE:
                SaragramConfig.setDisableSwipeArchive(!SaragramConfig.isDisableSwipeArchive());
                break;
            case ID_DISABLE_FOLDER_SWIPE:
                SaragramConfig.setDisableFolderSwipe(!SaragramConfig.isDisableFolderSwipe());
                break;
            case ID_HIDE_ALL_CHATS_TAB:
                SaragramConfig.setHideAllChatsTab(!SaragramConfig.isHideAllChatsTab());
                getNotificationCenter().postNotificationName(NotificationCenter.dialogFiltersUpdated);
                break;
            case ID_SHOW_DIRECT_PHONE:
                SaragramConfig.setShowDirectChatByPhone(!SaragramConfig.isShowDirectChatByPhone());
                break;
            case ID_SHOW_MARK_ALL_READ:
                SaragramConfig.setShowMarkAllRead(!SaragramConfig.isShowMarkAllRead());
                break;
            case ID_HIDE_PHONE_SETTINGS:
                SaragramConfig.setHidePhoneInSettings(!SaragramConfig.isHidePhoneInSettings());
                getNotificationCenter().postNotificationName(NotificationCenter.mainUserInfoChanged);
                break;
            case ID_HIDE_PHONE_PROFILE:
                SaragramConfig.setHidePhoneInProfile(!SaragramConfig.isHidePhoneInProfile());
                break;
            case ID_SHOW_ID_PROFILE:
                SaragramConfig.setShowIdInProfile(!SaragramConfig.isShowIdInProfile());
                break;
            case ID_SHOW_DC_PROFILE:
                SaragramConfig.setShowDcInProfile(!SaragramConfig.isShowDcInProfile());
                break;
            case ID_SHOW_ACCOUNT_AGE:
                SaragramConfig.setShowAccountAgeInProfile(!SaragramConfig.isShowAccountAgeInProfile());
                break;
            case ID_HIDE_CHAT_AVATARS:
                SaragramConfig.setHideChatAvatars(!SaragramConfig.isHideChatAvatars());
                getNotificationCenter().postNotificationName(NotificationCenter.updateInterfaces, 0);
                break;
            case ID_DISABLE_STICKER_AUTOPLAY:
                SaragramConfig.setDisableStickerEmojiAutoplay(!SaragramConfig.isDisableStickerEmojiAutoplay());
                break;
            case ID_DISABLE_HEAVY_BLUR:
                SaragramConfig.setDisableHeavyBlur(!SaragramConfig.isDisableHeavyBlur());
                getNotificationCenter().postNotificationName(NotificationCenter.updateInterfaces, 0);
                break;
            case ID_EXACT_FILE_SIZE:
                SaragramConfig.setExactFileSize(!SaragramConfig.isExactFileSize());
                getNotificationCenter().postNotificationName(NotificationCenter.updateInterfaces, 0);
                break;
            case ID_CONFIRM_EXIT_APP:
                SaragramConfig.setConfirmExitApp(!SaragramConfig.isConfirmExitApp());
                break;
            case ID_OPEN_LINKS_EXTERNAL:
                SaragramConfig.setOpenLinksExternal(!SaragramConfig.isOpenLinksExternal());
                break;
            case ID_CLEAN_TRACKING_LINKS:
                SaragramConfig.setCleanTrackingLinks(!SaragramConfig.isCleanTrackingLinks());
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

    private void showFontPickerDialog() {
        if (getParentActivity() == null) {
            return;
        }
        final boolean hasCustom = SaragramFontManager.hasCustomFont(getParentActivity());
        final ArrayList<CharSequence> labels = new ArrayList<>();
        final ArrayList<Integer> modes = new ArrayList<>();

        labels.add(SaragramStrings.get("font_default"));
        modes.add(SaragramConfig.FONT_DEFAULT);
        labels.add(SaragramStrings.get("font_system"));
        modes.add(SaragramConfig.FONT_SYSTEM);
        labels.add(SaragramStrings.get("font_vazirmatn"));
        modes.add(SaragramConfig.FONT_VAZIRMATN);
        labels.add(SaragramStrings.get("font_sahel"));
        modes.add(SaragramConfig.FONT_SAHEL);
        labels.add(SaragramStrings.get("font_estedad"));
        modes.add(SaragramConfig.FONT_ESTEDAD);
        labels.add(SaragramStrings.get("font_shabnam"));
        modes.add(SaragramConfig.FONT_SHABNAM);
        if (hasCustom) {
            String cname = SaragramConfig.getCustomFontName();
            labels.add((cname == null || cname.isEmpty()) ? SaragramStrings.get("font_custom") : cname);
            modes.add(SaragramConfig.FONT_CUSTOM);
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(SaragramStrings.get("app_font"));
        builder.setItems(labels.toArray(new CharSequence[0]), (dialog, which) -> {
            if (which >= 0 && which < modes.size()) {
                SaragramConfig.setFontMode(modes.get(which));
                AndroidUtilities.clearSaragramTypefaceCache();
                listView.adapter.update(true);
            }
        });
        showDialog(builder.create());
    }

    private void launchFontFilePicker() {
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{
                    "font/ttf",
                    "font/otf",
                    "application/x-font-ttf",
                    "application/x-font-otf",
                    "application/octet-stream"
            });
            startActivityForResult(intent, REQ_PICK_FONT);
        } catch (Exception e) {
            try {
                Intent fallback = new Intent(Intent.ACTION_GET_CONTENT);
                fallback.setType("*/*");
                startActivityForResult(fallback, REQ_PICK_FONT);
            } catch (Exception ignore) {
            }
        }
    }

    @Override
    public void onActivityResultFragment(int requestCode, int resultCode, Intent data) {
        super.onActivityResultFragment(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_FONT && resultCode == Activity.RESULT_OK && data != null) {
            Uri uri = data.getData();
            Context context = getParentActivity();
            if (uri != null && context != null) {
                boolean ok = SaragramFontManager.importCustomFont(context, uri);
                if (ok) {
                    AndroidUtilities.clearSaragramTypefaceCache();
                    if (listView != null && listView.adapter != null) {
                        listView.adapter.update(true);
                    }
                    BulletinFactory.of(this).createSimpleBulletin(
                            org.telegram.messenger.R.raw.contact_check,
                            SaragramStrings.get("font_imported_ok")
                    ).show();
                } else {
                    BulletinFactory.of(this).createErrorBulletin(
                            SaragramStrings.get("font_import_failed")
                    ).show();
                }
            }
        }
    }

    private String getJalaliModeLabel() {
        switch (SaragramConfig.getJalaliMode()) {
            case SaragramConfig.JALALI_ALWAYS_ON:
                return SaragramStrings.get("jalali_always");
            case SaragramConfig.JALALI_OFF:
                return SaragramStrings.get("jalali_off");
            default:
                return SaragramStrings.get("jalali_auto");
        }
    }

    private void showJalaliModeDialog() {
        if (getParentActivity() == null) {
            return;
        }
        CharSequence[] choices = new CharSequence[]{
                SaragramStrings.get("jalali_auto"),
                SaragramStrings.get("jalali_always"),
                SaragramStrings.get("jalali_off")
        };
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(SaragramStrings.get("jalali_mode"));
        builder.setItems(choices, (dialog, which) -> {
            SaragramConfig.setJalaliMode(which);
            LocaleController.getInstance().recreateFormatters();
            getNotificationCenter().postNotificationName(NotificationCenter.updateInterfaces, 0);
            listView.adapter.update(true);
        });
        showDialog(builder.create());
    }
}

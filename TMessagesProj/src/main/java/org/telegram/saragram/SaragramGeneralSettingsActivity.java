package org.telegram.saragram;

import android.content.Context;
import android.view.View;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;

public class SaragramGeneralSettingsActivity extends UniversalFragment {

    private static final int ID_JALALI_MODE = 1;
    private static final int ID_SHOW_TIME_SECONDS = 2;
    private static final int ID_HIDE_PHONE_SETTINGS = 3;
    private static final int ID_SHOW_ID_PROFILE = 4;
    private static final int ID_HIDE_STORIES = 5;
    private static final int ID_USE_SYSTEM_FONT = 6;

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
        items.add(UItem.asHeader(SaragramStrings.get("sec_calendar")));
        items.add(UItem.asButton(ID_JALALI_MODE, SaragramStrings.get("jalali_mode"), getJalaliModeLabel()));
        items.add(UItem.asCheck(ID_SHOW_TIME_SECONDS, SaragramStrings.get("show_time_seconds"))
                .setChecked(SaragramConfig.isShowTimeSeconds()));
        items.add(UItem.asShadow(SaragramStrings.get("sec_calendar_info")));

        items.add(UItem.asHeader(SaragramStrings.get("sec_general_ui")));
        items.add(UItem.asCheck(ID_HIDE_PHONE_SETTINGS, SaragramStrings.get("hide_phone_settings"))
                .setChecked(SaragramConfig.isHidePhoneInSettings()));
        items.add(UItem.asCheck(ID_SHOW_ID_PROFILE, SaragramStrings.get("show_id_profile"))
                .setChecked(SaragramConfig.isShowIdInProfile()));
        items.add(UItem.asCheck(ID_HIDE_STORIES, SaragramStrings.get("hide_stories"))
                .setChecked(SaragramConfig.isHideStories()));
        items.add(UItem.asCheck(ID_USE_SYSTEM_FONT, SaragramStrings.get("use_system_font"))
                .setChecked(SaragramConfig.isUseSystemFont()));
        items.add(UItem.asShadow(SaragramStrings.get("sec_general_ui_info")));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        switch (item.id) {
            case ID_JALALI_MODE:
                showJalaliModeDialog();
                return;
            case ID_SHOW_TIME_SECONDS:
                SaragramConfig.setShowTimeSeconds(!SaragramConfig.isShowTimeSeconds());
                LocaleController.getInstance().recreateFormatters();
                getNotificationCenter().postNotificationName(NotificationCenter.updateInterfaces, 0);
                break;
            case ID_HIDE_PHONE_SETTINGS:
                SaragramConfig.setHidePhoneInSettings(!SaragramConfig.isHidePhoneInSettings());
                getNotificationCenter().postNotificationName(NotificationCenter.mainUserInfoChanged);
                break;
            case ID_SHOW_ID_PROFILE:
                SaragramConfig.setShowIdInProfile(!SaragramConfig.isShowIdInProfile());
                break;
            case ID_HIDE_STORIES:
                SaragramConfig.setHideStories(!SaragramConfig.isHideStories());
                getNotificationCenter().postNotificationName(NotificationCenter.storiesUpdated);
                break;
            case ID_USE_SYSTEM_FONT:
                SaragramConfig.setUseSystemFont(!SaragramConfig.isUseSystemFont());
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

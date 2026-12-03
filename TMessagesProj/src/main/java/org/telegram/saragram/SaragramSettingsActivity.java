package org.telegram.saragram;

import android.content.Context;
import android.view.View;

import org.telegram.messenger.BuildConfig;
import org.telegram.messenger.BuildVars;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.browser.Browser;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;

public class SaragramSettingsActivity extends UniversalFragment {

    private static final int ID_FIX_WRONG_TODAY = 1;
    private static final int ID_QUICK_MSG_ACTIONS = 2;
    private static final int ID_ANNOUNCE_PINNED = 3;
    private static final int ID_ANNOUNCE_PLAYBACK = 4;
    private static final int ID_HIDE_READ_STATUS = 5;
    private static final int ID_HIDE_VIEWS = 6;
    private static final int ID_HIDE_REACTIONS = 7;
    private static final int ID_COMPACT_CHAT_LIST = 8;

    private static final int ID_JALALI_MODE = 20;

    private static final int ID_SHOW_FWD_NO_QUOTE = 30;
    private static final int ID_FWD_NO_QUOTE_DEFAULT = 31;
    private static final int ID_FWD_HIDE_CAPTION_DEFAULT = 32;
    private static final int ID_VOICE_SKIP_STEP = 33;
    private static final int ID_EXTENDED_VOICE_SPEEDS = 34;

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
        items.add(UItem.asHeader(SaragramStrings.get("sec_accessibility")));
        items.add(UItem.asCheck(ID_FIX_WRONG_TODAY, SaragramStrings.get("fix_wrong_today"))
                .setChecked(SaragramConfig.isFixWrongTodayEnabled()));
        items.add(UItem.asCheck(ID_QUICK_MSG_ACTIONS, SaragramStrings.get("quick_msg_actions"))
                .setChecked(SaragramConfig.isQuickMessageActionsEnabled()));
        items.add(UItem.asCheck(ID_ANNOUNCE_PINNED, SaragramStrings.get("announce_pinned"))
                .setChecked(SaragramConfig.isAnnouncePinnedChatsEnabled()));
        items.add(UItem.asCheck(ID_ANNOUNCE_PLAYBACK, SaragramStrings.get("announce_playback"))
                .setChecked(SaragramConfig.isAnnouncePlaybackChangesEnabled()));
        items.add(UItem.asCheck(ID_HIDE_READ_STATUS, SaragramStrings.get("hide_read_status"))
                .setChecked(SaragramConfig.isHideReadStatusInMessages()));
        items.add(UItem.asCheck(ID_HIDE_VIEWS, SaragramStrings.get("hide_views"))
                .setChecked(SaragramConfig.isHideViewsInMessages()));
        items.add(UItem.asCheck(ID_HIDE_REACTIONS, SaragramStrings.get("hide_reactions"))
                .setChecked(SaragramConfig.isHideReactionsInMessages()));
        items.add(UItem.asCheck(ID_COMPACT_CHAT_LIST, SaragramStrings.get("compact_chat_list"))
                .setChecked(SaragramConfig.isCompactChatListReading()));
        items.add(UItem.asShadow(SaragramStrings.get("sec_accessibility_info")));

        items.add(UItem.asHeader(SaragramStrings.get("sec_calendar")));
        items.add(UItem.asButton(ID_JALALI_MODE, SaragramStrings.get("jalali_mode"), getJalaliModeLabel()));
        items.add(UItem.asShadow(SaragramStrings.get("sec_calendar_info")));

        items.add(UItem.asHeader(SaragramStrings.get("sec_forward_voice")));
        items.add(UItem.asCheck(ID_SHOW_FWD_NO_QUOTE, SaragramStrings.get("show_fwd_no_quote"))
                .setChecked(SaragramConfig.showForwardNoQuoteInMenu()));
        items.add(UItem.asCheck(ID_FWD_NO_QUOTE_DEFAULT, SaragramStrings.get("fwd_no_quote_default"))
                .setChecked(SaragramConfig.isForwardNoQuoteDefault()));
        items.add(UItem.asCheck(ID_FWD_HIDE_CAPTION_DEFAULT, SaragramStrings.get("fwd_hide_caption_default"))
                .setChecked(SaragramConfig.isForwardHideCaptionDefault()));
        items.add(UItem.asButton(
                ID_VOICE_SKIP_STEP,
                SaragramStrings.get("voice_skip_step"),
                SaragramStrings.format("voice_skip_seconds_fmt", SaragramConfig.getVoiceSkipSeconds())
        ));
        items.add(UItem.asCheck(ID_EXTENDED_VOICE_SPEEDS, SaragramStrings.get("extended_voice_speeds"))
                .setChecked(SaragramConfig.isExtendedVoiceSpeedsEnabled()));
        items.add(UItem.asShadow(SaragramStrings.get("sec_forward_voice_info")));

        items.add(UItem.asHeader(SaragramStrings.get("sec_updates_about")));
        items.add(UItem.asCheck(ID_AUTO_CHECK_UPDATES, SaragramStrings.get("auto_check_updates"))
                .setChecked(SaragramConfig.isAutoCheckUpdatesEnabled()));
        items.add(UItem.asButton(ID_CHECK_UPDATES_NOW, SaragramStrings.get("check_updates_now"), "v" + BuildConfig.SARAGRAM_VERSION));
        items.add(UItem.asButton(ID_OPEN_CHANNEL, SaragramStrings.get("open_channel")));
        items.add(UItem.asButton(ID_OPEN_GITHUB, SaragramStrings.get("open_github")));
        items.add(UItem.asShadow(SaragramStrings.format(
                "about_footer_fmt",
                BuildConfig.SARAGRAM_VERSION,
                BuildVars.BUILD_VERSION_STRING
        )));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        switch (item.id) {
            case ID_FIX_WRONG_TODAY:
                SaragramConfig.setFixWrongTodayEnabled(!SaragramConfig.isFixWrongTodayEnabled());
                break;
            case ID_QUICK_MSG_ACTIONS:
                SaragramConfig.setQuickMessageActionsEnabled(!SaragramConfig.isQuickMessageActionsEnabled());
                break;
            case ID_ANNOUNCE_PINNED:
                SaragramConfig.setAnnouncePinnedChatsEnabled(!SaragramConfig.isAnnouncePinnedChatsEnabled());
                break;
            case ID_ANNOUNCE_PLAYBACK:
                SaragramConfig.setAnnouncePlaybackChangesEnabled(!SaragramConfig.isAnnouncePlaybackChangesEnabled());
                break;
            case ID_HIDE_READ_STATUS:
                SaragramConfig.setHideReadStatusInMessages(!SaragramConfig.isHideReadStatusInMessages());
                break;
            case ID_HIDE_VIEWS:
                SaragramConfig.setHideViewsInMessages(!SaragramConfig.isHideViewsInMessages());
                break;
            case ID_HIDE_REACTIONS:
                SaragramConfig.setHideReactionsInMessages(!SaragramConfig.isHideReactionsInMessages());
                break;
            case ID_COMPACT_CHAT_LIST:
                SaragramConfig.setCompactChatListReading(!SaragramConfig.isCompactChatListReading());
                break;
            case ID_JALALI_MODE:
                showJalaliModeDialog();
                return;
            case ID_SHOW_FWD_NO_QUOTE:
                SaragramConfig.setShowForwardNoQuoteInMenu(!SaragramConfig.showForwardNoQuoteInMenu());
                break;
            case ID_FWD_NO_QUOTE_DEFAULT:
                SaragramConfig.setForwardNoQuoteDefault(!SaragramConfig.isForwardNoQuoteDefault());
                break;
            case ID_FWD_HIDE_CAPTION_DEFAULT:
                SaragramConfig.setForwardHideCaptionDefault(!SaragramConfig.isForwardHideCaptionDefault());
                break;
            case ID_VOICE_SKIP_STEP:
                showVoiceSkipDialog();
                return;
            case ID_EXTENDED_VOICE_SPEEDS:
                SaragramConfig.setExtendedVoiceSpeedsEnabled(!SaragramConfig.isExtendedVoiceSpeedsEnabled());
                break;
            case ID_AUTO_CHECK_UPDATES:
                SaragramConfig.setAutoCheckUpdatesEnabled(!SaragramConfig.isAutoCheckUpdatesEnabled());
                break;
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

    private void showVoiceSkipDialog() {
        if (getParentActivity() == null) {
            return;
        }
        final int[] steps = new int[]{5, 10, 15};
        CharSequence[] choices = new CharSequence[]{
                SaragramStrings.format("voice_skip_seconds_fmt", 5),
                SaragramStrings.format("voice_skip_seconds_fmt", 10),
                SaragramStrings.format("voice_skip_seconds_fmt", 15)
        };
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(SaragramStrings.get("voice_skip_step"));
        builder.setItems(choices, (dialog, which) -> {
            if (which >= 0 && which < steps.length) {
                SaragramConfig.setVoiceSkipSeconds(steps[which]);
                listView.adapter.update(true);
            }
        });
        showDialog(builder.create());
    }
}

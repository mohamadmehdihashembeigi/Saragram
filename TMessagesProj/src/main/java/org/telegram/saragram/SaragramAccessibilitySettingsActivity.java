package org.telegram.saragram;

import android.content.Context;
import android.view.View;

import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;

public class SaragramAccessibilitySettingsActivity extends UniversalFragment {

    private static final int ID_FIX_WRONG_TODAY = 1;
    private static final int ID_QUICK_MSG_ACTIONS = 2;
    private static final int ID_ANNOUNCE_PINNED = 3;
    private static final int ID_ANNOUNCE_PLAYBACK = 4;
    private static final int ID_HIDE_READ_STATUS = 5;
    private static final int ID_HIDE_VIEWS = 6;
    private static final int ID_HIDE_REACTIONS = 7;
    private static final int ID_COMPACT_CHAT_LIST = 8;
    private static final int ID_HIDE_CHAT_APPEARANCE = 9;
    private static final int ID_EXACT_COUNTS = 10;
    private static final int ID_SHOW_PROGRESS_PERCENT = 11;
    private static final int ID_TALKBACK_NOISE_CLEANER = 12;
    private static final int ID_AUTO_READ_INCOMING = 13;
    private static final int ID_SMART_CHAT_STATUS = 14;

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
        return SaragramStrings.get("cat_accessibility");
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
        items.add(UItem.asCheck(ID_EXACT_COUNTS, SaragramStrings.get("exact_counts"))
                .setChecked(SaragramConfig.isExactCounts()));
        items.add(UItem.asCheck(ID_SHOW_PROGRESS_PERCENT, SaragramStrings.get("show_progress_percent"))
                .setChecked(SaragramConfig.isShowProgressPercent()));
        items.add(UItem.asCheck(ID_TALKBACK_NOISE_CLEANER, SaragramStrings.get("talkback_noise_cleaner"))
                .setChecked(SaragramConfig.isTalkBackNoiseCleaner()));
        items.add(UItem.asCheck(ID_AUTO_READ_INCOMING, SaragramStrings.get("auto_read_incoming"))
                .setChecked(SaragramConfig.isAutoReadIncoming()));
        items.add(UItem.asCheck(ID_SMART_CHAT_STATUS, SaragramStrings.get("smart_chat_status"))
                .setChecked(SaragramConfig.isSmartChatStatusAnnouncer()));
        items.add(UItem.asCheck(ID_HIDE_CHAT_APPEARANCE, SaragramStrings.get("hide_chat_appearance"))
                .setChecked(SaragramConfig.isHideChatAppearance()));
        items.add(UItem.asShadow(SaragramStrings.get("hide_chat_appearance_info")));
        items.add(UItem.asShadow(SaragramStrings.get("sec_accessibility_info")));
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
            case ID_EXACT_COUNTS:
                SaragramConfig.setExactCounts(!SaragramConfig.isExactCounts());
                getNotificationCenter().postNotificationName(org.telegram.messenger.NotificationCenter.updateInterfaces, 0);
                break;
            case ID_SHOW_PROGRESS_PERCENT:
                SaragramConfig.setShowProgressPercent(!SaragramConfig.isShowProgressPercent());
                break;
            case ID_TALKBACK_NOISE_CLEANER:
                SaragramConfig.setTalkBackNoiseCleaner(!SaragramConfig.isTalkBackNoiseCleaner());
                break;
            case ID_AUTO_READ_INCOMING:
                SaragramConfig.setAutoReadIncoming(!SaragramConfig.isAutoReadIncoming());
                break;
            case ID_SMART_CHAT_STATUS:
                SaragramConfig.setSmartChatStatusAnnouncer(!SaragramConfig.isSmartChatStatusAnnouncer());
                break;
            case ID_HIDE_CHAT_APPEARANCE:
                SaragramConfig.setHideChatAppearance(!SaragramConfig.isHideChatAppearance());
                getNotificationCenter().postNotificationName(org.telegram.messenger.NotificationCenter.updateInterfaces, 0);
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

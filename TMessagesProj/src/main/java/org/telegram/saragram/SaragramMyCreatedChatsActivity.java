package org.telegram.saragram;

import org.telegram.tlgen.*;

import android.content.Context;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.ProfileSearchCell;
import org.telegram.ui.Cells.TextCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;

/**
 * Dedicated "My Channels, Groups & Topics" screen:
 * Lists every channel, group, and forum topic created/owned by the current user,
 * organized into 4 accessible top tabs: All, My Channels, My Groups, My Topics.
 */
public class SaragramMyCreatedChatsActivity extends BaseFragment {

    private static final int TAB_ALL = 0;
    private static final int TAB_CHANNELS = 1;
    private static final int TAB_GROUPS = 2;
    private static final int TAB_TOPICS = 3;

    private static final int VIEW_TYPE_CHAT = 0;
    private static final int VIEW_TYPE_TOPIC = 1;

    private static final class CreatedItem {
        final TLGen_Chat chat;
        final TLRPC.TL_forumTopic topic;
        final TLGen_Chat parentForum;

        CreatedItem(TLGen_Chat chat) {
            this.chat = chat;
            this.topic = null;
            this.parentForum = null;
        }

        CreatedItem(TLRPC.TL_forumTopic topic, TLGen_Chat parentForum) {
            this.chat = null;
            this.topic = topic;
            this.parentForum = parentForum;
        }

        boolean isTopic() {
            return topic != null && parentForum != null;
        }

        String sortKey() {
            if (isTopic()) return topic.title != null ? topic.title : "";
            return chat != null && chat.title != null ? chat.title : "";
        }
    }

    private final ArrayList<TLGen_Chat> allCreatedChats = new ArrayList<>();
    private final ArrayList<CreatedItem> allCreatedTopics = new ArrayList<>();
    private final ArrayList<CreatedItem> visibleItems = new ArrayList<>();

    private int currentTab = TAB_ALL;
    private String searchQuery = "";
    private boolean loadingFromServer = false;

    private TextView tabAllView;
    private TextView tabChannelsView;
    private TextView tabGroupsView;
    private TextView tabTopicsView;
    private TextView emptyView;
    private RecyclerListView listView;
    private ListAdapter adapter;

    @Override
    public View createView(Context context) {
        boolean fa = SaragramStrings.isPersian();

        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle(fa ? "کانال‌ها، گروه‌ها و تاپیک‌های من" : "My Channels, Groups & Topics");
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                } else if (id == 2) {
                    refreshFromServer();
                }
            }
        });

        ActionBarMenu menu = actionBar.createMenu();
        ActionBarMenuItem searchItem = menu.addItem(1, R.drawable.outline_header_search).setIsSearchField(true).setActionBarMenuItemSearchListener(new ActionBarMenuItem.ActionBarMenuItemSearchListener() {
            @Override
            public void onTextChanged(EditText editText) {
                searchQuery = editText.getText() != null ? editText.getText().toString().trim() : "";
                applyFilterAndRefresh();
            }

            @Override
            public void onSearchCollapse() {
                searchQuery = "";
                applyFilterAndRefresh();
            }
        });
        searchItem.setSearchFieldHint(fa ? "جست‌وجو بین کانال‌ها، گروه‌ها و تاپیک‌های من..." : "Search my channels, groups & topics...");
        searchItem.setContentDescription(fa ? "جست‌وجو" : "Search");

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));

        // 4 accessible top tabs: All | My Channels | My Groups | My Topics
        LinearLayout tabBar = new LinearLayout(context);
        tabBar.setOrientation(LinearLayout.HORIZONTAL);
        tabBar.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        tabBar.setPadding(AndroidUtilities.dp(6), AndroidUtilities.dp(6), AndroidUtilities.dp(6), AndroidUtilities.dp(6));

        tabAllView = createTabButton(context, fa ? "همه" : "All", TAB_ALL);
        tabChannelsView = createTabButton(context, fa ? "کانال‌های من" : "Channels", TAB_CHANNELS);
        tabGroupsView = createTabButton(context, fa ? "گروه‌های من" : "Groups", TAB_GROUPS);
        tabTopicsView = createTabButton(context, fa ? "تاپیک‌های من" : "Topics", TAB_TOPICS);

        tabBar.addView(tabAllView, new LinearLayout.LayoutParams(0, AndroidUtilities.dp(40), 1f));
        tabBar.addView(tabChannelsView, new LinearLayout.LayoutParams(0, AndroidUtilities.dp(40), 1f));
        tabBar.addView(tabGroupsView, new LinearLayout.LayoutParams(0, AndroidUtilities.dp(40), 1f));
        tabBar.addView(tabTopicsView, new LinearLayout.LayoutParams(0, AndroidUtilities.dp(40), 1f));
        root.addView(tabBar, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        View divider = new View(context);
        divider.setBackgroundColor(Theme.getColor(Theme.key_divider));
        root.addView(divider, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 1));

        FrameLayout contentContainer = new FrameLayout(context);
        listView = new RecyclerListView(context);
        listView.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false));
        listView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        adapter = new ListAdapter(context);
        listView.setAdapter(adapter);
        listView.setOnItemClickListener((view, position) -> {
            if (position < 0 || position >= visibleItems.size()) return;
            CreatedItem item = visibleItems.get(position);
            if (item == null) return;
            if (item.isTopic()) {
                Bundle args = new Bundle();
                args.putLong("chat_id", item.parentForum.id);
                args.putLong("topic_id", item.topic.id);
                presentFragment(new ChatActivity(args));
            } else if (item.chat != null) {
                Bundle args = new Bundle();
                args.putLong("chat_id", item.chat.id);
                presentFragment(new ChatActivity(args));
            }
        });
        contentContainer.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        emptyView = new TextView(context);
        emptyView.setGravity(Gravity.CENTER);
        emptyView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        emptyView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        emptyView.setPadding(AndroidUtilities.dp(24), AndroidUtilities.dp(24), AndroidUtilities.dp(24), AndroidUtilities.dp(24));
        emptyView.setVisibility(View.GONE);
        contentContainer.addView(emptyView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        root.addView(contentContainer, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 0, 1f));

        loadFromLocalCache();
        updateTabStyles();
        refreshFromServer();

        fragmentView = root;
        return fragmentView;
    }

    private TextView createTabButton(Context context, String label, int tabIndex) {
        TextView tv = new TextView(context);
        tv.setText(label);
        tv.setGravity(Gravity.CENTER);
        tv.setSingleLine(true);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
        tv.setTypeface(AndroidUtilities.bold());
        tv.setFocusable(true);
        tv.setClickable(true);
        tv.setOnClickListener(v -> {
            if (currentTab != tabIndex) {
                currentTab = tabIndex;
                updateTabStyles();
                applyFilterAndRefresh();
                SaragramAccessibility.announce(tv.getText());
            }
        });
        return tv;
    }

    private void updateTabStyles() {
        boolean fa = SaragramStrings.isPersian();
        int groupsCount = 0;
        int channelsCount = 0;
        for (TLGen_Chat c : allCreatedChats) {
            if (ChatObject.isChannelAndNotMegaGroup(c)) channelsCount++;
            else groupsCount++;
        }
        int topicsCount = allCreatedTopics.size();
        int totalCount = allCreatedChats.size() + topicsCount;

        styleTab(tabAllView, (fa ? "همه" : "All") + " (" + totalCount + ")", currentTab == TAB_ALL);
        styleTab(tabChannelsView, (fa ? "کانال‌ها" : "Channels") + " (" + channelsCount + ")", currentTab == TAB_CHANNELS);
        styleTab(tabGroupsView, (fa ? "گروه‌ها" : "Groups") + " (" + groupsCount + ")", currentTab == TAB_GROUPS);
        styleTab(tabTopicsView, (fa ? "تاپیک‌ها" : "Topics") + " (" + topicsCount + ")", currentTab == TAB_TOPICS);
    }

    private void styleTab(TextView tv, String text, boolean selected) {
        if (tv == null) return;
        tv.setText(text);
        tv.setSelected(selected);
        int accent = Theme.getColor(Theme.key_windowBackgroundWhiteBlueText4);
        int normal = Theme.getColor(Theme.key_windowBackgroundWhiteGrayText);
        tv.setTextColor(selected ? Theme.getColor(Theme.key_featuredStickers_buttonText) : normal);
        tv.setBackground(selected ? Theme.createRoundRectDrawable(AndroidUtilities.dp(10), accent) : null);
        boolean fa = SaragramStrings.isPersian();
        tv.setContentDescription(text + (selected ? (fa ? "، انتخاب شده" : ", selected") : ""));
    }

    private void loadFromLocalCache() {
        LinkedHashMap<Long, TLGen_Chat> map = new LinkedHashMap<>();
        MessagesController mc = getMessagesController();
        if (mc != null) {
            ArrayList<TLGen_Dialog> dialogs = mc.getAllDialogs();
            if (dialogs != null) {
                for (int i = 0; i < dialogs.size(); i++) {
                    TLGen_Dialog d = dialogs.get(i);
                    if (d == null || d.id >= 0) continue;
                    TLGen_Chat chat = mc.getChat(-d.id);
                    if (isOwnedGroupOrChannel(chat)) {
                        map.put(chat.id, chat);
                    }
                }
            }
        }
        mergeChats(map);
    }

    private void refreshFromServer() {
        if (loadingFromServer) return;
        loadingFromServer = true;

        final LinkedHashMap<Long, TLGen_Chat> collected = new LinkedHashMap<>();
        for (TLGen_Chat c : allCreatedChats) {
            collected.put(c.id, c);
        }

        // 1) Fetch admined/owned public channels
        TLMethod_channels_getAdminedPublicChannels reqPub = new TLMethod_channels_getAdminedPublicChannels();
        getConnectionsManager().sendRequest(reqPub, (res2, err2) -> {
            if (res2 instanceof TLGen_messages_Chats) {
                TLGen_messages_Chats pubRes = (TLGen_messages_Chats) res2;
                getMessagesController().putChats(pubRes.chats, false);
                synchronized (collected) {
                    for (TLGen_Chat c : pubRes.chats) {
                        if (isOwnedGroupOrChannel(c)) {
                            collected.put(c.id, c);
                        }
                    }
                }
            }
            AndroidUtilities.runOnUIThread(() -> {
                loadingFromServer = false;
                synchronized (collected) {
                    mergeChats(collected);
                }
            });
        }, ConnectionsManager.RequestFlagFailOnServerErrors);

        // 2) Scan forum supergroups for topics created by the current user ("My Topics")
        loadMyCreatedTopicsFromForums();
    }

    private void loadMyCreatedTopicsFromForums() {
        MessagesController mc = getMessagesController();
        if (mc == null) return;
        final long myUid = UserConfig.getInstance(currentAccount).getClientUserId();
        final ArrayList<TLGen_Chat> forums = new ArrayList<>();
        ArrayList<TLGen_Dialog> dialogs = mc.getAllDialogs();
        if (dialogs != null) {
            for (TLGen_Dialog d : dialogs) {
                if (d == null || d.id >= 0) continue;
                TLGen_Chat c = mc.getChat(-d.id);
                if (c != null && c.forum && !c.left && !c.kicked) {
                    forums.add(c);
                    if (forums.size() >= 25) break;
                }
            }
        }
        if (forums.isEmpty()) return;

        final LinkedHashMap<String, CreatedItem> foundTopics = new LinkedHashMap<>();
        final int[] remaining = {forums.size()};
        for (TLGen_Chat forum : forums) {
            TLMethod_messages_getForumTopics req = new TLMethod_messages_getForumTopics();
            req.peer = mc.getInputPeer(-forum.id);
            req.limit = 50;
            getConnectionsManager().sendRequest(req, (res, err) -> {
                if (res instanceof TLGen_messages_ForumTopics) {
                    TLGen_messages_ForumTopics ft = (TLGen_messages_ForumTopics) res;
                    if (ft.topics != null) {
                        for (TLRPC.TL_forumTopic t : ft.topics) {
                            if (t == null || t instanceof TLRPC.TL_forumTopicDeleted) continue;
                            boolean isMine = t.my || (t.from_id != null && t.from_id.user_id == myUid);
                            if (isMine) {
                                synchronized (foundTopics) {
                                    foundTopics.put(forum.id + "_" + t.id, new CreatedItem(t, forum));
                                }
                            }
                        }
                    }
                }
                boolean done;
                synchronized (remaining) {
                    remaining[0]--;
                    done = remaining[0] <= 0;
                }
                if (done) {
                    AndroidUtilities.runOnUIThread(() -> {
                        allCreatedTopics.clear();
                        synchronized (foundTopics) {
                            allCreatedTopics.addAll(foundTopics.values());
                        }
                        Collections.sort(allCreatedTopics, (a, b) -> a.sortKey().compareToIgnoreCase(b.sortKey()));
                        updateTabStyles();
                        applyFilterAndRefresh();
                    });
                }
            });
        }
    }

    private static boolean isOwnedGroupOrChannel(TLGen_Chat chat) {
        if (chat == null || chat.deactivated || chat.left || chat.kicked || chat.migrated_to != null) {
            return false;
        }
        return chat.creator;
    }

    private void mergeChats(LinkedHashMap<Long, TLGen_Chat> map) {
        allCreatedChats.clear();
        allCreatedChats.addAll(map.values());
        Collections.sort(allCreatedChats, (a, b) -> {
            String ta = a != null && a.title != null ? a.title : "";
            String tb = b != null && b.title != null ? b.title : "";
            return ta.compareToIgnoreCase(tb);
        });
        updateTabStyles();
        applyFilterAndRefresh();
    }

    private void applyFilterAndRefresh() {
        visibleItems.clear();
        String q = searchQuery == null ? "" : searchQuery.toLowerCase(Locale.ROOT);

        if (currentTab != TAB_TOPICS) {
            for (TLGen_Chat c : allCreatedChats) {
                boolean isChannel = ChatObject.isChannelAndNotMegaGroup(c);
                if (currentTab == TAB_GROUPS && isChannel) continue;
                if (currentTab == TAB_CHANNELS && !isChannel) continue;
                if (!TextUtils.isEmpty(q)) {
                    String title = c.title != null ? c.title.toLowerCase(Locale.ROOT) : "";
                    String uname = c.username != null ? c.username.toLowerCase(Locale.ROOT) : "";
                    if (!title.contains(q) && !uname.contains(q)) continue;
                }
                visibleItems.add(new CreatedItem(c));
            }
        }
        if (currentTab == TAB_ALL || currentTab == TAB_TOPICS) {
            for (CreatedItem ti : allCreatedTopics) {
                if (!TextUtils.isEmpty(q)) {
                    String tt = ti.topic.title != null ? ti.topic.title.toLowerCase(Locale.ROOT) : "";
                    String ft = ti.parentForum.title != null ? ti.parentForum.title.toLowerCase(Locale.ROOT) : "";
                    if (!tt.contains(q) && !ft.contains(q)) continue;
                }
                visibleItems.add(ti);
            }
        }

        if (adapter != null) adapter.notifyDataSetChanged();
        if (emptyView != null) {
            boolean fa = SaragramStrings.isPersian();
            if (visibleItems.isEmpty()) {
                emptyView.setVisibility(View.VISIBLE);
                if (!TextUtils.isEmpty(q)) {
                    emptyView.setText(fa ? "هیچ موردی با این عبارت پیدا نشد." : "No matching items found.");
                } else if (currentTab == TAB_TOPICS) {
                    emptyView.setText(fa ? "هنوز تاپیکی در گروه‌های انجمنی نساخته‌اید." : "You haven't created any forum topics yet.");
                } else if (currentTab == TAB_GROUPS) {
                    emptyView.setText(fa ? "هیچ گروهی که خودتان ساخته باشید پیدا نشد." : "No created groups found.");
                } else if (currentTab == TAB_CHANNELS) {
                    emptyView.setText(fa ? "هیچ کانالی که خودتان ساخته باشید پیدا نشد." : "No created channels found.");
                } else {
                    emptyView.setText(fa ? "هیچ کانال، گروه یا تاپیکی که خودتان ساخته باشید پیدا نشد." : "No created channels, groups, or topics found.");
                }
            } else {
                emptyView.setVisibility(View.GONE);
            }
        }
    }

    private class ListAdapter extends RecyclerListView.SelectionAdapter {
        private final Context mContext;

        ListAdapter(Context context) {
            mContext = context;
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            return true;
        }

        @Override
        public int getItemViewType(int position) {
            return visibleItems.get(position).isTopic() ? VIEW_TYPE_TOPIC : VIEW_TYPE_CHAT;
        }

        @Override
        public int getItemCount() {
            return visibleItems.size();
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            if (viewType == VIEW_TYPE_TOPIC) {
                TextCell cell = new TextCell(mContext);
                cell.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
                return new RecyclerListView.Holder(cell);
            }
            ProfileSearchCell cell = new ProfileSearchCell(mContext);
            cell.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            return new RecyclerListView.Holder(cell);
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            CreatedItem item = visibleItems.get(position);
            boolean fa = SaragramStrings.isPersian();
            if (item.isTopic() && holder.itemView instanceof TextCell) {
                TextCell cell = (TextCell) holder.itemView;
                String title = item.topic.title != null ? item.topic.title : (fa ? "تاپیک" : "Topic");
                String forumName = item.parentForum.title != null ? item.parentForum.title : "";
                cell.setTextAndValueAndIcon(title, forumName, R.drawable.msg_topics, position < visibleItems.size() - 1);
                cell.setContentDescription((fa ? "تاپیک من: " : "My Topic: ") + title + (forumName.isEmpty() ? "" : (fa ? " در گروه " : " in ") + forumName));
                return;
            }
            ProfileSearchCell cell = (ProfileSearchCell) holder.itemView;
            TLGen_Chat chat = item.chat;
            boolean isChannel = ChatObject.isChannelAndNotMegaGroup(chat);
            String typeLabel = isChannel ? (fa ? "کانال من" : "My Channel") : (fa ? "گروه من" : "My Group");
            String subtitle = typeLabel;
            if (!TextUtils.isEmpty(chat.username)) {
                subtitle += " · @" + chat.username;
            }
            if (chat.participants_count > 0) {
                subtitle += " · " + chat.participants_count + (fa ? " عضو" : " members");
            }
            cell.setData(chat, null, chat.title, subtitle, false, false);
            cell.useSeparator = position < visibleItems.size() - 1;
            cell.setContentDescription((chat.title != null ? chat.title : "") + "، " + subtitle);
        }
    }
}

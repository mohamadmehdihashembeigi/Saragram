package org.telegram.saragram;

import org.telegram.tlgen.*;

import android.content.Context;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;

import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Unread Digest & Keyword Highlight viewer (Feature #42):
 * Lists all unread conversations in one clean accessible screen and prioritizes chats whose latest
 * message matches the user's configured highlight keywords.
 */
public class SaragramUnreadDigestActivity extends UniversalFragment {

    private final List<Long> rowDialogIds = new ArrayList<>();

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
        return SaragramStrings.get("v2_unread_digest");
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        rowDialogIds.clear();
        MessagesController mc = getMessagesController();
        boolean fa = SaragramStrings.isPersian();
        String kwRaw = SaragramConfig.getHighlightKeywords();
        List<String> keywords = new ArrayList<>();
        if (!TextUtils.isEmpty(kwRaw)) {
            for (String part : kwRaw.split("[,،\\n]+")) {
                String t = part.trim().toLowerCase(Locale.ROOT);
                if (!t.isEmpty()) keywords.add(t);
            }
        }

        List<TLGen_Dialog> priority = new ArrayList<>();
        List<TLGen_Dialog> regular = new ArrayList<>();
        ArrayList<TLGen_Dialog> allDlgs = mc != null ? mc.getAllDialogs() : null;
        if (allDlgs != null) {
            for (int i = 0; i < allDlgs.size(); i++) {
                TLGen_Dialog d = allDlgs.get(i);
                if (d == null || d.unread_count <= 0 || d.folder_id != 0) continue;
                ArrayList<MessageObject> dlgMsgs = mc.dialogMessage.get(d.id);
                MessageObject lastMsg = (dlgMsgs != null && !dlgMsgs.isEmpty()) ? dlgMsgs.get(0) : null;
                String preview = lastMsg != null && lastMsg.messageText != null ? lastMsg.messageText.toString().toLowerCase(Locale.ROOT) : "";
                boolean matched = false;
                for (String kw : keywords) {
                    if (preview.contains(kw)) {
                        matched = true;
                        break;
                    }
                }
                if (matched) priority.add(d); else regular.add(d);
            }
        }

        if (priority.isEmpty() && regular.isEmpty()) {
            items.add(UItem.asShadow(fa ? "همه گفتگوها خوانده شده‌اند و پیام خوانده‌نشده‌ای باقی نمانده است." : "All caught up! No unread dialogs."));
            return;
        }

        if (!priority.isEmpty()) {
            items.add(UItem.asHeader(fa ? "دارای کلمات کلیدی مهم" : "Keyword Matches"));
            for (TLGen_Dialog d : priority) {
                addDialogRow(items, mc, d, true);
            }
        }
        if (!regular.isEmpty()) {
            items.add(UItem.asHeader(fa ? "سایر گفتگوهای خوانده‌نشده" : "Other Unread Chats"));
            for (TLGen_Dialog d : regular) {
                addDialogRow(items, mc, d, false);
            }
        }
    }

    private void addDialogRow(ArrayList<UItem> items, MessagesController mc, TLGen_Dialog d, boolean important) {
        String title = resolveDialogTitle(mc, d.id);
        if (important) title = "★ " + title;
        int idx = rowDialogIds.size();
        rowDialogIds.add(d.id);
        items.add(UItem.asButton(1000 + idx, title, String.valueOf(d.unread_count)));
    }

    private String resolveDialogTitle(MessagesController mc, long did) {
        if (did > 0) {
            TLGen_User u = mc.getUser(did);
            if (u != null) return UserObject.getUserName(u);
        } else {
            TLGen_Chat c = mc.getChat(-did);
            if (c != null && !TextUtils.isEmpty(c.title)) return c.title;
        }
        return String.valueOf(did);
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        int idx = item.id - 1000;
        if (idx >= 0 && idx < rowDialogIds.size()) {
            long did = rowDialogIds.get(idx);
            Bundle args = new Bundle();
            if (did > 0) args.putLong("user_id", did); else args.putLong("chat_id", -did);
            presentFragment(new ChatActivity(args));
        }
    }
}

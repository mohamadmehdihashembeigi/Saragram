package org.telegram.saragram;

import android.content.Context;
import android.os.Bundle;
import android.view.View;

import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;
import java.util.List;

public class SaragramBookmarksActivity extends UniversalFragment {

    private List<SaragramBookmarksManager.Bookmark> currentItems = new ArrayList<>();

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
        return SaragramStrings.get("bookmarks_title");
    }

    @Override
    public void onResume() {
        super.onResume();
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(false);
        }
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        currentItems = SaragramBookmarksManager.getAll();
        if (currentItems.isEmpty()) {
            items.add(UItem.asShadow(SaragramStrings.get("bookmarks_empty")));
            return;
        }
        items.add(UItem.asHeader(SaragramStrings.format("bookmarks_count_fmt", currentItems.size())));
        for (int i = 0; i < currentItems.size(); i++) {
            SaragramBookmarksManager.Bookmark b = currentItems.get(i);
            String title = b.chatTitle.isEmpty() ? ("#" + b.msgId) : b.chatTitle;
            items.add(UItem.asButton(1000 + i, title, b.snippet));
        }
        items.add(UItem.asShadow(SaragramStrings.get("bookmarks_hint")));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        int idx = item.id - 1000;
        if (idx < 0 || idx >= currentItems.size()) {
            return;
        }
        SaragramBookmarksManager.Bookmark b = currentItems.get(idx);
        Bundle args = new Bundle();
        if (b.dialogId > 0) {
            args.putLong("user_id", b.dialogId);
        } else {
            args.putLong("chat_id", -b.dialogId);
        }
        args.putInt("message_id", b.msgId);
        presentFragment(new ChatActivity(args));
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        int idx = item.id - 1000;
        if (idx < 0 || idx >= currentItems.size() || getParentActivity() == null) {
            return false;
        }
        SaragramBookmarksManager.Bookmark b = currentItems.get(idx);
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(SaragramStrings.get("bookmark_remove_title"));
        builder.setMessage(b.snippet);
        builder.setPositiveButton(SaragramStrings.get("clear"), (d, w) -> {
            SaragramBookmarksManager.remove(b.dialogId, b.msgId);
            if (listView != null && listView.adapter != null) {
                listView.adapter.update(true);
            }
        });
        builder.setNegativeButton(SaragramStrings.get("cancel"), null);
        showDialog(builder.create());
        return true;
    }
}

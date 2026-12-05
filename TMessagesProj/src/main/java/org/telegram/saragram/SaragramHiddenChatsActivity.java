package org.telegram.saragram;

import android.content.Context;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;

import org.telegram.messenger.MessagesController;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;
import java.util.List;

/**
 * Hidden Chats Vault screen (supports Decoy mode showing an empty list cleanly).
 */
public class SaragramHiddenChatsActivity extends UniversalFragment {

    private final boolean decoyMode;
    private List<Long> hiddenIds = new ArrayList<>();

    public SaragramHiddenChatsActivity() {
        this(false);
    }

    public SaragramHiddenChatsActivity(boolean decoyMode) {
        this.decoyMode = decoyMode;
    }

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
        return SaragramStrings.get("hidden_chats_title");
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
        if (decoyMode) {
            hiddenIds = new ArrayList<>();
            items.add(UItem.asShadow(SaragramStrings.get("hidden_chats_empty")));
            return;
        }
        hiddenIds = SaragramHiddenChatsManager.getAllHiddenIds();
        if (hiddenIds.isEmpty()) {
            items.add(UItem.asShadow(SaragramStrings.get("hidden_chats_empty")));
            return;
        }
        MessagesController mc = getMessagesController();
        for (int i = 0; i < hiddenIds.size(); i++) {
            long did = hiddenIds.get(i);
            String name = SaragramMultiSendHelper.resolveDialogName(mc, did);
            if (TextUtils.isEmpty(name)) {
                name = "ID: " + did;
            }
            items.add(UItem.asButton(2000 + i, name));
        }
        items.add(UItem.asShadow(SaragramStrings.get("hidden_chats_hint")));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        int idx = item.id - 2000;
        if (idx < 0 || idx >= hiddenIds.size()) {
            return;
        }
        long did = hiddenIds.get(idx);
        Bundle args = new Bundle();
        if (did > 0) {
            args.putLong("user_id", did);
        } else {
            args.putLong("chat_id", -did);
        }
        presentFragment(new ChatActivity(args));
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        int idx = item.id - 2000;
        if (idx < 0 || idx >= hiddenIds.size() || getParentActivity() == null) {
            return false;
        }
        long did = hiddenIds.get(idx);
        AlertDialog.Builder b = new AlertDialog.Builder(getParentActivity());
        b.setTitle(SaragramStrings.get("hidden_chat_unhide_action"));
        b.setPositiveButton(SaragramStrings.get("ok"), (d, w) -> {
            SaragramHiddenChatsManager.setHidden(did, false);
            BulletinFactory.of(this).createSimpleBulletin(org.telegram.messenger.R.raw.contact_check, SaragramStrings.get("hidden_chat_unhidden_done")).show();
            if (listView != null && listView.adapter != null) {
                listView.adapter.update(true);
            }
        });
        b.setNegativeButton(SaragramStrings.get("cancel"), null);
        showDialog(b.create());
        return true;
    }
}

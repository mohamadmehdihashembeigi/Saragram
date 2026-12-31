package org.telegram.saragram;

import org.telegram.tlgen.*;

import android.content.Context;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.DialogCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;

import java.util.ArrayList;
import java.util.List;

/**
 * Hidden Chats Vault rendering real Telegram DialogCell rows (full user/group/channel avatar,
 * name, online status, last message preview, timestamp, and unread count) identical to the main list.
 * Supports Decoy PIN mode showing an empty list cleanly.
 */
public class SaragramHiddenChatsActivity extends BaseFragment {

    private final boolean decoyMode;
    private List<Long> hiddenIds = new ArrayList<>();
    private RecyclerListView listView;
    private HiddenAdapter adapter;
    private TextView emptyView;

    public SaragramHiddenChatsActivity() {
        this(false);
    }

    public SaragramHiddenChatsActivity(boolean decoyMode) {
        this.decoyMode = decoyMode;
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle(SaragramStrings.get("hidden_chats_title"));
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        FrameLayout root = new FrameLayout(context);
        root.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));

        listView = new RecyclerListView(context);
        listView.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false));
        listView.setVerticalScrollBarEnabled(true);
        adapter = new HiddenAdapter(context);
        listView.setAdapter(adapter);

        listView.setOnItemClickListener((view, position) -> {
            if (position < 0 || position >= hiddenIds.size()) return;
            long did = hiddenIds.get(position);
            Bundle args = new Bundle();
            if (did > 0) {
                args.putLong("user_id", did);
            } else {
                args.putLong("chat_id", -did);
            }
            presentFragment(new ChatActivity(args));
        });

        listView.setOnItemLongClickListener((view, position) -> {
            if (position < 0 || position >= hiddenIds.size() || getParentActivity() == null) {
                return false;
            }
            long did = hiddenIds.get(position);
            AlertDialog.Builder b = new AlertDialog.Builder(getParentActivity());
            b.setTitle(SaragramStrings.get("hidden_chat_unhide_action"));
            b.setPositiveButton(SaragramStrings.get("ok"), (d, w) -> {
                SaragramHiddenChatsManager.setHidden(did, false);
                getNotificationCenter().postNotificationName(NotificationCenter.dialogsNeedReload);
                BulletinFactory.of(SaragramHiddenChatsActivity.this)
                        .createSimpleBulletin(R.raw.contact_check, SaragramStrings.get("hidden_chat_unhidden_done"))
                        .show();
                reloadData();
            });
            b.setNegativeButton(SaragramStrings.get("cancel"), null);
            showDialog(b.create());
            return true;
        });

        root.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        emptyView = new TextView(context);
        emptyView.setText(SaragramStrings.get("hidden_chats_empty"));
        emptyView.setTextSize(15);
        emptyView.setGravity(Gravity.CENTER);
        emptyView.setTextColor(Theme.getColor(Theme.key_emptyListPlaceholder));
        emptyView.setPadding(AndroidUtilities.dp(24), AndroidUtilities.dp(24), AndroidUtilities.dp(24), AndroidUtilities.dp(24));
        root.addView(emptyView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER));

        reloadData();
        fragmentView = root;
        return fragmentView;
    }

    @Override
    public void onResume() {
        super.onResume();
        reloadData();
    }

    private void reloadData() {
        hiddenIds = decoyMode ? new ArrayList<>() : SaragramHiddenChatsManager.getAllHiddenIds();
        if (emptyView != null) {
            emptyView.setVisibility(hiddenIds.isEmpty() ? View.VISIBLE : View.GONE);
        }
        if (listView != null) {
            listView.setVisibility(hiddenIds.isEmpty() ? View.GONE : View.VISIBLE);
        }
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    private class HiddenAdapter extends RecyclerListView.SelectionAdapter {

        private final Context context;

        HiddenAdapter(Context context) {
            this.context = context;
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            return true;
        }

        @Override
        public int getItemCount() {
            return hiddenIds.size();
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            DialogCell cell = new DialogCell(null, context, false, false, currentAccount, null);
            cell.setLayoutParams(new RecyclerView.LayoutParams(
                    RecyclerView.LayoutParams.MATCH_PARENT, RecyclerView.LayoutParams.WRAP_CONTENT));
            return new RecyclerListView.Holder(cell);
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            if (!(holder.itemView instanceof DialogCell) || position < 0 || position >= hiddenIds.size()) {
                return;
            }
            DialogCell cell = (DialogCell) holder.itemView;
            long did = hiddenIds.get(position);
            cell.useSeparator = position < hiddenIds.size() - 1;
            MessagesController mc = getMessagesController();
            TLGen_Dialog dlg = mc != null ? mc.dialogs_dict.get(did) : null;
            if (dlg != null) {
                cell.setDialog(dlg, 0, 0);
            } else {
                ArrayList<MessageObject> msgs = mc != null ? mc.dialogMessage.get(did) : null;
                MessageObject lastMsg = (msgs != null && !msgs.isEmpty()) ? msgs.get(0) : null;
                int date = lastMsg != null && lastMsg.messageOwner != null ? lastMsg.messageOwner.date : 0;
                cell.setDialog(did, lastMsg, date, false, false);
            }
        }
    }
}

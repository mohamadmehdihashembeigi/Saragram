package org.telegram.saragram;

import org.telegram.tlgen.*;

import android.content.Context;
import android.os.Bundle;
import android.view.View;

import org.telegram.messenger.AccountInstance;
import org.telegram.messenger.MessagesController;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;
import org.telegram.ui.Components.voip.VoIPHelper;

import java.util.ArrayList;
import java.util.List;

public class SaragramScheduledCallsActivity extends UniversalFragment {

    private List<SaragramCallScheduler.ScheduledCall> current = new ArrayList<>();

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
        return SaragramStrings.get("call_schedule_manager_title");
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
        current = SaragramCallScheduler.getAllActive();
        if (current.isEmpty()) {
            items.add(UItem.asShadow(SaragramStrings.get("call_schedule_empty")));
            return;
        }
        for (int i = 0; i < current.size(); i++) {
            SaragramCallScheduler.ScheduledCall c = current.get(i);
            String typeLabel = SaragramStrings.get(c.video ? "call_schedule_video" : "call_schedule_voice");
            String title = (c.userName.isEmpty() ? ("#" + c.userId) : c.userName) + " • " + typeLabel;
            items.add(UItem.asButton(4000 + i, title, SaragramCallScheduler.formatCallTime(c.triggerAtMs)));
        }
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        int idx = item.id - 4000;
        if (idx < 0 || idx >= current.size() || getParentActivity() == null) {
            return;
        }
        SaragramCallScheduler.ScheduledCall c = current.get(idx);
        CharSequence[] options = new CharSequence[]{
                SaragramStrings.get("call_schedule_start_now"),
                SaragramStrings.get("call_schedule_open_chat"),
                SaragramStrings.get("clear")
        };
        AlertDialog.Builder b = new AlertDialog.Builder(getParentActivity());
        b.setTitle(c.userName.isEmpty() ? SaragramStrings.get("call_schedule_manager_title") : c.userName);
        b.setItems(options, (d, which) -> {
            if (which == 0) {
                TLGen_User user = MessagesController.getInstance(c.account).getUser(c.userId);
                if (user != null && getParentActivity() != null) {
                    TLGen_UserFull full = MessagesController.getInstance(c.account).getUserFull(c.userId);
                    VoIPHelper.startCall(user, c.video, full != null ? full.video_calls_available : c.video,
                            getParentActivity(), full, AccountInstance.getInstance(c.account));
                }
            } else if (which == 1) {
                Bundle args = new Bundle();
                args.putLong("user_id", c.userId);
                presentFragment(new ChatActivity(args));
            } else if (which == 2) {
                SaragramCallScheduler.cancelCall(getParentActivity(), c.id);
                BulletinFactory.of(this).createSimpleBulletin(
                        org.telegram.messenger.R.raw.contact_check,
                        SaragramStrings.get("call_schedule_cancelled")
                ).show();
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
            }
        });
        b.setNegativeButton(SaragramStrings.get("cancel"), null);
        showDialog(b.create());
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        onClick(item, view, position, x, y);
        return true;
    }
}

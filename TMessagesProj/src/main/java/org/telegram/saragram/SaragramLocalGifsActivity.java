package org.telegram.saragram;

import android.content.Context;
import android.view.View;

import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;
import java.util.List;

/**
 * Local Unlimited Favorite GIFs Vault screen. When opened from a chat (targetDialogId != 0),
 * tapping any GIF immediately sends it into that chat.
 */
public class SaragramLocalGifsActivity extends UniversalFragment {

    private final long targetDialogId;
    private List<SaragramLocalGifsManager.LocalGif> current = new ArrayList<>();

    public SaragramLocalGifsActivity() {
        this(0L);
    }

    public SaragramLocalGifsActivity(long targetDialogId) {
        this.targetDialogId = targetDialogId;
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
        return SaragramStrings.get("local_gifs_title");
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
        current = SaragramLocalGifsManager.getAll();
        if (current.isEmpty()) {
            items.add(UItem.asShadow(SaragramStrings.get("local_gifs_empty")));
            return;
        }
        items.add(UItem.asHeader(SaragramStrings.format("local_gifs_count_fmt", current.size())));
        for (int i = 0; i < current.size(); i++) {
            SaragramLocalGifsManager.LocalGif g = current.get(i);
            String date = SaragramConfig.isJalaliEnabled() ? JalaliCalendar.formatDayMonth(g.savedAt) : "";
            items.add(UItem.asButton(4000 + i, g.label, date));
        }
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        int idx = item.id - 4000;
        if (idx < 0 || idx >= current.size()) {
            return;
        }
        SaragramLocalGifsManager.LocalGif g = current.get(idx);
        if (targetDialogId != 0) {
            SaragramLocalGifsManager.sendToDialog(currentAccount, targetDialogId, g);
            BulletinFactory.of(this).createSimpleBulletin(org.telegram.messenger.R.raw.contact_check, SaragramStrings.get("local_gifs_sent")).show();
            finishFragment();
        } else {
            confirmDelete(g);
        }
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        int idx = item.id - 4000;
        if (idx < 0 || idx >= current.size()) {
            return false;
        }
        confirmDelete(current.get(idx));
        return true;
    }

    private void confirmDelete(SaragramLocalGifsManager.LocalGif g) {
        if (getParentActivity() == null) {
            return;
        }
        AlertDialog.Builder b = new AlertDialog.Builder(getParentActivity());
        b.setTitle(SaragramStrings.get("local_gifs_remove_title"));
        b.setMessage(g.label);
        b.setPositiveButton(SaragramStrings.get("clear"), (d, w) -> {
            SaragramLocalGifsManager.remove(g.id);
            if (listView != null && listView.adapter != null) {
                listView.adapter.update(true);
            }
        });
        b.setNegativeButton(SaragramStrings.get("cancel"), null);
        showDialog(b.create());
    }
}

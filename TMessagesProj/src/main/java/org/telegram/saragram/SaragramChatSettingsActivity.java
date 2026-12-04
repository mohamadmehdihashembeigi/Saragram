package org.telegram.saragram;

import android.content.Context;
import android.view.View;

import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;

public class SaragramChatSettingsActivity extends UniversalFragment {

    private static final int ID_SHOW_FWD_NO_QUOTE = 1;
    private static final int ID_FWD_NO_QUOTE_DEFAULT = 2;
    private static final int ID_FWD_HIDE_CAPTION_DEFAULT = 3;

    private static final int ID_VOICE_SKIP_STEP = 10;
    private static final int ID_EXTENDED_VOICE_SPEEDS = 11;
    private static final int ID_DISABLE_PROXIMITY = 12;

    private static final int ID_CONFIRM_CALL = 20;
    private static final int ID_CONFIRM_STICKER_GIF = 21;
    private static final int ID_DISABLE_NEXT_CHANNEL = 22;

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
        return SaragramStrings.get("cat_chat");
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asHeader(SaragramStrings.get("sec_forward")));
        items.add(UItem.asCheck(ID_SHOW_FWD_NO_QUOTE, SaragramStrings.get("show_fwd_no_quote"))
                .setChecked(SaragramConfig.showForwardNoQuoteInMenu()));
        items.add(UItem.asCheck(ID_FWD_NO_QUOTE_DEFAULT, SaragramStrings.get("fwd_no_quote_default"))
                .setChecked(SaragramConfig.isForwardNoQuoteDefault()));
        items.add(UItem.asCheck(ID_FWD_HIDE_CAPTION_DEFAULT, SaragramStrings.get("fwd_hide_caption_default"))
                .setChecked(SaragramConfig.isForwardHideCaptionDefault()));

        items.add(UItem.asHeader(SaragramStrings.get("sec_voice_media")));
        items.add(UItem.asButton(
                ID_VOICE_SKIP_STEP,
                SaragramStrings.get("voice_skip_step"),
                SaragramStrings.format("voice_skip_seconds_fmt", SaragramConfig.getVoiceSkipSeconds())
        ));
        items.add(UItem.asCheck(ID_EXTENDED_VOICE_SPEEDS, SaragramStrings.get("extended_voice_speeds"))
                .setChecked(SaragramConfig.isExtendedVoiceSpeedsEnabled()));
        items.add(UItem.asCheck(ID_DISABLE_PROXIMITY, SaragramStrings.get("disable_proximity"))
                .setChecked(SaragramConfig.isDisableProximitySensor()));

        items.add(UItem.asHeader(SaragramStrings.get("sec_chat_safety")));
        items.add(UItem.asCheck(ID_CONFIRM_CALL, SaragramStrings.get("confirm_call"))
                .setChecked(SaragramConfig.isConfirmBeforeCall()));
        items.add(UItem.asCheck(ID_CONFIRM_STICKER_GIF, SaragramStrings.get("confirm_sticker_gif"))
                .setChecked(SaragramConfig.isConfirmBeforeStickerGif()));
        items.add(UItem.asCheck(ID_DISABLE_NEXT_CHANNEL, SaragramStrings.get("disable_next_channel"))
                .setChecked(SaragramConfig.isDisableNextChannelSwipe()));
        items.add(UItem.asShadow(SaragramStrings.get("sec_forward_voice_info")));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        switch (item.id) {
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
            case ID_DISABLE_PROXIMITY:
                SaragramConfig.setDisableProximitySensor(!SaragramConfig.isDisableProximitySensor());
                break;
            case ID_CONFIRM_CALL:
                SaragramConfig.setConfirmBeforeCall(!SaragramConfig.isConfirmBeforeCall());
                break;
            case ID_CONFIRM_STICKER_GIF:
                SaragramConfig.setConfirmBeforeStickerGif(!SaragramConfig.isConfirmBeforeStickerGif());
                break;
            case ID_DISABLE_NEXT_CHANNEL:
                SaragramConfig.setDisableNextChannelSwipe(!SaragramConfig.isDisableNextChannelSwipe());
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

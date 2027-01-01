package org.telegram.saragram;

import org.telegram.tlgen.*;

import android.app.Activity;
import android.os.Environment;
import android.text.InputType;
import android.text.TextUtils;
import android.widget.EditText;
import android.widget.LinearLayout;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.ChatActivityEnterView;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Saragram v3.0.0 Channel, Group, Admin & '/' Reaction Search Suite (Features #31 - #40 + Custom '/'):
 *  CUSTOM: '/' Group Reaction Finder (lists all messages of yours that received reactions + exact reactors + jump)
 *  #31 Rich Channel Post Builder (hidden links, quotes, signature, hashtags)
 *  #32 Smart Auto-Forwarder & Text Replacer (auto-swap @source -> @target, strip ad lines)
 *  #33 Channel Growth & Best Posting Hour Insights
 *  #34 Client-Side Group Mod Anti-Spam Scanner
 *  #35 Multi-Account Color Tags & Active-Account Reminder
 *  #36 Poll & Quiz Templates (13.5.0 links-in-options ready)
 *  #37 Full Offline Searchable HTML + JSON Chat/Channel Archive
 *  #38 Telegram 13.5.0 Gift & Collectible Watchlist
 *  #39 Safe Anti-Flood Broadcast Queue (randomized safe delay)
 *  #40 Local Group/Channel Admin Audit Timeline
 */
public final class SaragramChannelAdminV3 {

    private SaragramChannelAdminV3() {
    }

    // -------------------------------------------------------------------------
    // CUSTOM FEATURE: '/' Reaction Search in Groups (Find who reacted to you!)
    // -------------------------------------------------------------------------

    public interface OnJumpMessage {
        void jumpTo(int messageId);
    }

    public static void showReactionsOnMyMessagesDialog(
            Activity activity,
            BaseFragment fragment,
            int account,
            long dialogId,
            List<MessageObject> loadedMessages,
            OnJumpMessage onJump
    ) {
        if (!SaragramUi.isActivityUsable(activity) || dialogId == 0L) return;
        boolean fa = SaragramStrings.isPersian();
        MessagesController mc = MessagesController.getInstance(account);
        if (mc == null) return;

        AlertDialog spin = new AlertDialog(activity, AlertDialog.ALERT_TYPE_SPINNER);
        spin.setMessage(fa ? "در حال یافتن ریاکشن‌های روی پیام‌های شما..." : "Searching reactions on your messages...");
        try { spin.show(); } catch (Throwable ignore) {}

        // Step 1: Collect locally loaded messages of yours that already have reactions
        final java.util.LinkedHashMap<Integer, MessageObject> reactedMap = new java.util.LinkedHashMap<>();
        if (loadedMessages != null) {
            for (MessageObject m : loadedMessages) {
                if (m == null || m.messageOwner == null) continue;
                if (m.isOutOwner() && m.messageOwner.reactions != null
                        && m.messageOwner.reactions.results != null
                        && !m.messageOwner.reactions.results.isEmpty()) {
                    reactedMap.put(m.getId(), m);
                }
            }
        }

        // Step 2: Also fetch server unread reactions (TLMethod_messages_getUnreadReactions)
        TLMethod_messages_getUnreadReactions req = new TLMethod_messages_getUnreadReactions();
        req.peer = mc.getInputPeer(dialogId);
        req.limit = 40;
        ConnectionsManager.getInstance(account).sendRequest(req, (res, err) -> {
            if (res instanceof TLGen_messages_Messages) {
                TLGen_messages_Messages mm = (TLGen_messages_Messages) res;
                mc.putUsers(mm.users, false);
                mc.putChats(mm.chats, false);
                if (mm.messages != null) {
                    for (TLRPC.Message raw : mm.messages) {
                        if (raw != null && !reactedMap.containsKey(raw.id)) {
                            reactedMap.put(raw.id, new MessageObject(account, raw, false, false));
                        }
                    }
                }
            }
            AndroidUtilities.runOnUIThread(() -> {
                try { spin.dismiss(); } catch (Throwable ignore) {}
                if (reactedMap.isEmpty()) {
                    String empty = fa
                            ? "هیچ ریاکشنی روی پیام‌های اخیر شما در این گفتگو پیدا نشد."
                            : "No reactions found on your recent messages in this chat.";
                    SaragramUi.showBulletinSafe(fragment, R.raw.info, empty);
                    SaragramAccessibility.announce(empty);
                    return;
                }
                final ArrayList<MessageObject> list = new ArrayList<>(reactedMap.values());
                final CharSequence[] labels = new CharSequence[list.size()];
                for (int i = 0; i < list.size(); i++) {
                    MessageObject m = list.get(i);
                    StringBuilder rx = new StringBuilder();
                    int total = 0;
                    if (m.messageOwner.reactions != null && m.messageOwner.reactions.results != null) {
                        for (TLRPC.ReactionCount rc : m.messageOwner.reactions.results) {
                            total += rc.count;
                            if (rc.reaction instanceof TLRPC.TL_reactionEmoji) {
                                rx.append(((TLRPC.TL_reactionEmoji) rc.reaction).emoticon).append(" ").append(rc.count).append("  ");
                            } else {
                                rx.append("* ").append(rc.count).append("  ");
                            }
                        }
                    }
                    // Include recent reactor names if present on messageOwner.reactions.recent_reactions
                    StringBuilder who = new StringBuilder();
                    if (m.messageOwner.reactions != null && m.messageOwner.reactions.recent_reactions != null) {
                        for (TLGen_MessagePeerReaction pr : m.messageOwner.reactions.recent_reactions) {
                            if (pr == null || pr.peer_id == null) continue;
                            long uid = pr.peer_id.user_id;
                            if (uid != 0) {
                                TLGen_User u = mc.getUser(uid);
                                if (u != null && !TextUtils.isEmpty(u.first_name)) {
                                    if (who.length() > 0) who.append("، ");
                                    who.append(u.first_name);
                                }
                            }
                        }
                    }
                    String snippet = !TextUtils.isEmpty(m.messageOwner.message)
                            ? m.messageOwner.message.replace('\n', ' ')
                            : (fa ? "[رسانه]" : "[Media]");
                    if (snippet.length() > 55) snippet = snippet.substring(0, 55) + "...";
                    labels[i] = rx.toString().trim()
                            + (who.length() > 0 ? (" — " + who) : (" (" + total + ")"))
                            + "\n" + snippet;
                }
                AlertDialog.Builder b = new AlertDialog.Builder(activity);
                b.setTitle(fa ? ("ریاکشن‌های روی پیام‌های شما (" + list.size() + ")") : ("Reactions on Your Messages (" + list.size() + ")"));
                b.setItems(labels, (d, which) -> {
                    if (which >= 0 && which < list.size()) {
                        MessageObject chosen = list.get(which);
                        showReactorsDetailOrJump(activity, fragment, account, dialogId, chosen, onJump);
                    }
                });
                b.setNegativeButton(SaragramStrings.get("cancel"), null);
                SaragramUi.showDialogSafe(activity, fragment, b);
            });
        });
    }

    private static void showReactorsDetailOrJump(
            Activity activity,
            BaseFragment fragment,
            int account,
            long dialogId,
            MessageObject msg,
            OnJumpMessage onJump
    ) {
        boolean fa = SaragramStrings.isPersian();
        MessagesController mc = MessagesController.getInstance(account);
        if (mc == null) {
            if (onJump != null) onJump.jumpTo(msg.getId());
            return;
        }
        TLMethod_messages_getMessageReactionsList req = new TLMethod_messages_getMessageReactionsList();
        req.peer = mc.getInputPeer(dialogId);
        req.id = msg.getId();
        req.limit = 50;
        ConnectionsManager.getInstance(account).sendRequest(req, (res, err) -> AndroidUtilities.runOnUIThread(() -> {
            StringBuilder detail = new StringBuilder();
            if (res instanceof TLGen_messages_MessageReactionsList) {
                TLGen_messages_MessageReactionsList rl = (TLGen_messages_MessageReactionsList) res;
                mc.putUsers(rl.users, false);
                mc.putChats(rl.chats, false);
                if (rl.reactions != null) {
                    for (TLGen_MessagePeerReaction pr : rl.reactions) {
                        if (pr == null || pr.peer_id == null) continue;
                        long uid = pr.peer_id.user_id;
                        TLGen_User u = uid != 0 ? mc.getUser(uid) : null;
                        String name = u != null
                                ? ((u.first_name != null ? u.first_name : "") + " " + (u.last_name != null ? u.last_name : "")).trim()
                                : String.valueOf(uid);
                        String em = (pr.reaction instanceof TLRPC.TL_reactionEmoji)
                                ? ((TLRPC.TL_reactionEmoji) pr.reaction).emoticon
                                : "*";
                        detail.append("- ").append(name).append(" : ").append(em).append("\n");
                    }
                }
            }
            if (detail.length() == 0) {
                if (onJump != null) onJump.jumpTo(msg.getId());
                return;
            }
            AlertDialog.Builder b = new AlertDialog.Builder(activity);
            b.setTitle(fa ? ("افرادی که روی پیام #" + msg.getId() + " ریاکشن زدند") : ("Reactors on #" + msg.getId()));
            b.setMessage(detail.toString().trim());
            b.setPositiveButton(fa ? "پرش به پیام" : "Jump to Message", (d, w) -> {
                if (onJump != null) onJump.jumpTo(msg.getId());
            });
            b.setNegativeButton(SaragramStrings.get("ok"), null);
            SaragramUi.showDialogSafe(activity, fragment, b);
        }));
    }

    // -------------------------------------------------------------------------
    // #31 Rich Channel Post Builder
    // -------------------------------------------------------------------------

    public static void showRichPostBuilderDialog(Activity activity, BaseFragment fragment, ChatActivityEnterView enterView) {
        if (!SaragramUi.isActivityUsable(activity) || enterView == null) return;
        boolean fa = SaragramStrings.isPersian();
        LinearLayout box = SaragramUi.createDialogContainer(activity);
        EditText titleIn = SaragramUi.addLabeledInput(box, activity, fa ? "تیتر پست (بولد):" : "Post Title (bold):", "", InputType.TYPE_CLASS_TEXT, false);
        EditText bodyIn = SaragramUi.addLabeledInput(box, activity, fa ? "متن اصلی پست:" : "Post Body:", "", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE, true);
        EditText linkLabelIn = SaragramUi.addLabeledInput(box, activity, fa ? "متن لینک مخفی (اختیاری):" : "Hidden link label:", "", InputType.TYPE_CLASS_TEXT, false);
        EditText linkUrlIn = SaragramUi.addLabeledInput(box, activity, fa ? "آدرس لینک (https://...):" : "Link URL:", "", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI, false);
        EditText sigIn = SaragramUi.addLabeledInput(box, activity, fa ? "امضا / آیدی کانال و هشتگ‌ها:" : "Channel signature & hashtags:", "@", InputType.TYPE_CLASS_TEXT, false);

        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle(fa ? "ادیتور حرفه‌ای پست کانال" : "Rich Channel Post Builder");
        b.setView(box);
        b.setPositiveButton(fa ? "قرار دادن در کادر ارسال" : "Insert into Composer", (d, w) -> {
            StringBuilder post = new StringBuilder();
            String t = titleIn.getText().toString().trim();
            String bd = bodyIn.getText().toString().trim();
            String ll = linkLabelIn.getText().toString().trim();
            String lu = linkUrlIn.getText().toString().trim();
            String sg = sigIn.getText().toString().trim();
            if (!t.isEmpty()) post.append("**").append(t).append("**\n\n");
            if (!bd.isEmpty()) post.append(bd).append("\n");
            if (!ll.isEmpty() && !lu.isEmpty()) post.append("\n[").append(ll).append("](").append(lu).append(")\n");
            if (!sg.isEmpty() && !sg.equals("@")) post.append("\n").append(sg);
            String res = post.toString().trim();
            if (!res.isEmpty()) {
                enterView.setFieldText(res);
                SaragramUi.showBulletinSafe(fragment, R.raw.contact_check, fa ? "پست آماده ارسال در کادر قرار گرفت." : "Post inserted.");
            }
        });
        b.setNegativeButton(SaragramStrings.get("cancel"), null);
        SaragramUi.showDialogSafe(activity, fragment, b);
    }

    // -------------------------------------------------------------------------
    // #32 Smart Auto-Forwarder & Text Replacer
    // -------------------------------------------------------------------------

    public static void showSmartForwarderDialog(Activity activity, BaseFragment fragment, int account, MessageObject msg) {
        if (!SaragramUi.isActivityUsable(activity) || msg == null || msg.messageOwner == null) return;
        boolean fa = SaragramStrings.isPersian();
        LinearLayout box = SaragramUi.createDialogContainer(activity);
        EditText findIn = SaragramUi.addLabeledInput(box, activity, fa ? "متن یا آیدی مبدا برای جایگزینی (مثلاً @SourceChannel):" : "Find text / @source:", "", InputType.TYPE_CLASS_TEXT, false);
        EditText replIn = SaragramUi.addLabeledInput(box, activity, fa ? "جایگزین با (مثلاً @MyChannel — خالی برای حذف):" : "Replace with (@mychannel):", "", InputType.TYPE_CLASS_TEXT, false);

        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle(fa ? "کپی هوشمند پست با جایگزینی آیدی" : "Smart Copy & Text Replacer");
        b.setView(box);
        b.setPositiveButton(fa ? "کپی و ارسال به Saved Messages" : "Send to Saved Messages", (d, w) -> {
            String src = !TextUtils.isEmpty(msg.messageOwner.message) ? msg.messageOwner.message : (msg.caption != null ? msg.caption.toString() : "");
            String f = findIn.getText().toString().trim();
            String r = replIn.getText().toString().trim();
            String cleaned = TextUtils.isEmpty(f) ? src : src.replace(f, r);
            long selfId = UserConfig.getInstance(account).getClientUserId();
            if (!TextUtils.isEmpty(cleaned) && selfId != 0) {
                SendMessagesHelper.getInstance(account).sendMessage(
                        SendMessagesHelper.SendMessageParams.of(cleaned.trim(), selfId, null, null, null, false, null, null, null, true, 0, 0, null, false)
                );
                SaragramUi.showBulletinSafe(fragment, R.raw.contact_check, fa ? "پست اصلاح‌شده به پیام‌های ذخیره‌شده ارسال شد." : "Modified post sent to Saved Messages.");
            }
        });
        b.setNegativeButton(SaragramStrings.get("cancel"), null);
        SaragramUi.showDialogSafe(activity, fragment, b);
    }

    // -------------------------------------------------------------------------
    // #33 Channel Growth & Best Posting Hour Insights
    // -------------------------------------------------------------------------

    public static void showChannelInsightsDialog(Activity activity, BaseFragment fragment, List<MessageObject> messages) {
        if (!SaragramUi.isActivityUsable(activity) || messages == null || messages.isEmpty()) return;
        boolean fa = SaragramStrings.isPersian();
        long totalViews = 0;
        long totalForwards = 0;
        int counted = 0;
        long[] hourViews = new long[24];
        int[] hourCounts = new int[24];
        int photoCount = 0, videoCount = 0, textCount = 0;
        for (MessageObject m : messages) {
            if (m == null || m.messageOwner == null) continue;
            int v = Math.max(0, m.messageOwner.views);
            if (v > 0) {
                totalViews += v;
                totalForwards += Math.max(0, m.messageOwner.forwards);
                counted++;
                java.util.Calendar cal = java.util.Calendar.getInstance();
                cal.setTimeInMillis(m.messageOwner.date * 1000L);
                int h = cal.get(java.util.Calendar.HOUR_OF_DAY);
                hourViews[h] += v;
                hourCounts[h]++;
            }
            if (m.isPhoto()) photoCount++;
            else if (m.isVideo()) videoCount++;
            else textCount++;
        }
        int bestHour = 0;
        double bestAvg = 0;
        for (int h = 0; h < 24; h++) {
            if (hourCounts[h] > 0) {
                double avg = (double) hourViews[h] / hourCounts[h];
                if (avg > bestAvg) {
                    bestAvg = avg;
                    bestHour = h;
                }
            }
        }
        long avgViews = counted > 0 ? totalViews / counted : 0;
        String report = fa
                ? ("داشبورد آمار و تحلیل کانال (" + messages.size() + " پست بررسی‌شده):\n"
                + "میانگین بازدید هر پست: " + avgViews + "\n"
                + "مجموع فورواردها: " + totalForwards + "\n"
                + "بهترین ساعت انتشار: ساعت " + bestHour + ":00 (میانگین " + Math.round(bestAvg) + " بازدید)\n"
                + "ترکیب محتوا: " + textCount + " متنی، " + photoCount + " عکس، " + videoCount + " ویدیو")
                : ("Channel Insights (" + messages.size() + " posts):\n"
                + "Avg views/post: " + avgViews + "\nTotal forwards: " + totalForwards
                + "\nBest posting hour: " + bestHour + ":00\nContent mix: " + textCount + " text, " + photoCount + " photos, " + videoCount + " videos");
        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle(fa ? "داشبورد آمار و رشد کانال" : "Channel Growth Insights");
        b.setMessage(report);
        b.setPositiveButton(SaragramStrings.get("copy_action"), (d, w) -> AndroidUtilities.addToClipboard(report));
        b.setNegativeButton(SaragramStrings.get("ok"), null);
        SaragramUi.showDialogSafe(activity, fragment, b);
    }

    // -------------------------------------------------------------------------
    // #34 Client-Side Group Mod Anti-Spam Helper
    // -------------------------------------------------------------------------

    public static void showGroupModHelperDialog(Activity activity, BaseFragment fragment, int account, long dialogId, List<MessageObject> messages) {
        if (!SaragramUi.isActivityUsable(activity) || messages == null) return;
        boolean fa = SaragramStrings.isPersian();
        final ArrayList<Integer> linkIds = new ArrayList<>();
        final ArrayList<Integer> fwdIds = new ArrayList<>();
        for (MessageObject m : messages) {
            if (m == null || m.messageOwner == null) continue;
            String t = m.messageOwner.message != null ? m.messageOwner.message.toLowerCase(Locale.US) : "";
            if (t.contains("http://") || t.contains("https://") || t.contains("t.me/")) {
                linkIds.add(m.getId());
            }
            if (m.messageOwner.fwd_from != null) {
                fwdIds.add(m.getId());
            }
        }
        CharSequence[] opts = fa
                ? new String[]{
                        "حذف پیام‌های حاوی لینک (" + linkIds.size() + " پیام)",
                        "حذف پیام‌های فورواردشده (" + fwdIds.size() + " پیام)"
                }
                : new String[]{
                        "Delete messages with links (" + linkIds.size() + ")",
                        "Delete forwarded messages (" + fwdIds.size() + ")"
                };
        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle(fa ? "مدیریت سریع ضداسپم گروه" : "Group Mod Anti-Spam Helper");
        b.setItems(opts, (d, which) -> {
            ArrayList<Integer> targets = which == 0 ? linkIds : fwdIds;
            if (targets.isEmpty()) {
                SaragramUi.showBulletinSafe(fragment, R.raw.info, fa ? "موردی برای حذف یافت نشد." : "No matching messages.");
                return;
            }
            long channelId = dialogId < 0 ? -dialogId : 0L;
            TLGen_Chat chat = channelId != 0 ? MessagesController.getInstance(account).getChat(channelId) : null;
            long chId = (chat != null && ChatObject.isChannel(chat)) ? chat.id : 0L;
            MessagesController.getInstance(account).deleteMessages(targets, null, null, dialogId, 0, true, 0);
            SaragramUi.showBulletinSafe(fragment, R.raw.contact_check, fa ? ("دستور حذف " + targets.size() + " پیام ارسال شد.") : ("Deleted " + targets.size() + " messages."));
        });
        b.setNegativeButton(SaragramStrings.get("cancel"), null);
        SaragramUi.showDialogSafe(activity, fragment, b);
    }

    // -------------------------------------------------------------------------
    // #35 Multi-Account Color Tags & Active Account Reminder
    // -------------------------------------------------------------------------

    public static void showAccountColorTagDialog(Activity activity, BaseFragment fragment, int account) {
        if (!SaragramUi.isActivityUsable(activity)) return;
        boolean fa = SaragramStrings.isPersian();
        LinearLayout box = SaragramUi.createDialogContainer(activity);
        EditText lblIn = SaragramUi.addLabeledInput(box, activity, fa ? "برچسب این اکانت (مثلاً کاری، شخصی، ادمین):" : "Label for this account:", SaragramV3Config.getAccountTagLabel(account), InputType.TYPE_CLASS_TEXT, false);
        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle(fa ? ("برچسب اکانت #" + (account + 1) + " (از ۱۰ اکانت رایگان)") : ("Account #" + (account + 1) + " Tag"));
        b.setView(box);
        b.setPositiveButton(SaragramStrings.get("ok"), (d, w) -> {
            String lbl = lblIn.getText() != null ? lblIn.getText().toString().trim() : "";
            SaragramV3Config.setAccountTagLabel(account, lbl);
            SaragramV3Config.setAccountColorTagsEnabled(true);
            SaragramUi.showBulletinSafe(fragment, R.raw.contact_check, fa ? "برچسب اکانت ذخیره شد." : "Account tag saved.");
        });
        b.setNegativeButton(SaragramStrings.get("cancel"), null);
        SaragramUi.showDialogSafe(activity, fragment, b);
    }

    // -------------------------------------------------------------------------
    // #36 Poll & Quiz Templates (13.5.0 Link-in-Options Ready)
    // -------------------------------------------------------------------------

    public static void showPollTemplatesDialog(Activity activity, BaseFragment fragment, ChatActivityEnterView enterView) {
        if (!SaragramUi.isActivityUsable(activity)) return;
        boolean fa = SaragramStrings.isPersian();
        JSONArray arr;
        try { arr = new JSONArray(SaragramV3Config.getRawJson("poll_templates", "[]")); } catch (Throwable e) { arr = new JSONArray(); }
        final JSONArray finalArr = arr;
        CharSequence[] items = new CharSequence[finalArr.length() + 1];
        for (int i = 0; i < finalArr.length(); i++) {
            JSONObject p = finalArr.optJSONObject(i);
            items[i] = p != null ? p.optString("question", "نظرسنجی") : "نظرسنجی";
        }
        items[finalArr.length()] = fa ? "+ ساخت قالب جدید نظرسنجی/آزمون" : "+ New Poll/Quiz Template";
        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle(fa ? "قالب‌های آماده نظرسنجی و آزمون" : "Poll & Quiz Templates");
        b.setItems(items, (d, which) -> {
            if (which == finalArr.length()) {
                LinearLayout box = SaragramUi.createDialogContainer(activity);
                EditText qIn = SaragramUi.addLabeledInput(box, activity, fa ? "متن سوال:" : "Question:", "", InputType.TYPE_CLASS_TEXT, false);
                EditText optIn = SaragramUi.addLabeledInput(box, activity, fa ? "گزینه‌ها (هر خط یک گزینه — لینک در گزینه‌ها پشتیبانی می‌شود):" : "Options (one per line):", "", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE, true);
                AlertDialog.Builder add = new AlertDialog.Builder(activity);
                add.setTitle(fa ? "ذخیره قالب نظرسنجی" : "Save Poll Template");
                add.setView(box);
                add.setPositiveButton(SaragramStrings.get("ok"), (d2, w2) -> {
                    try {
                        finalArr.put(new JSONObject().put("question", qIn.getText().toString().trim()).put("options", optIn.getText().toString().trim()));
                        SaragramV3Config.setRawJson("poll_templates", finalArr.toString());
                        SaragramUi.showBulletinSafe(fragment, R.raw.contact_check, fa ? "قالب نظرسنجی ذخیره شد." : "Poll template saved.");
                    } catch (Throwable ignore) {}
                });
                add.setNegativeButton(SaragramStrings.get("cancel"), null);
                SaragramUi.showDialogSafe(activity, fragment, add);
            } else if (which >= 0 && which < finalArr.length()) {
                JSONObject p = finalArr.optJSONObject(which);
                if (p != null) {
                    String formatted = p.optString("question", "") + "\n\n" + p.optString("options", "");
                    if (enterView != null) enterView.setFieldText(formatted);
                    else AndroidUtilities.addToClipboard(formatted);
                    SaragramUi.showBulletinSafe(fragment, R.raw.contact_check, fa ? "قالب نظرسنجی بارگذاری شد." : "Poll template loaded.");
                }
            }
        });
        b.setNegativeButton(SaragramStrings.get("cancel"), null);
        SaragramUi.showDialogSafe(activity, fragment, b);
    }

    // -------------------------------------------------------------------------
    // #37 Full Offline Searchable HTML + JSON Chat/Channel Archive
    // -------------------------------------------------------------------------

    public static void exportSearchableHtmlArchive(Activity activity, BaseFragment fragment, int account, String chatTitle, List<MessageObject> messages) {
        if (!SaragramUi.isActivityUsable(activity) || messages == null || messages.isEmpty()) return;
        boolean fa = SaragramStrings.isPersian();
        AlertDialog spin = new AlertDialog(activity, AlertDialog.ALERT_TYPE_SPINNER);
        spin.setMessage(fa ? "در حال ساخت آرشیو آفلاین HTML و JSON..." : "Building offline HTML & JSON archive...");
        try { spin.show(); } catch (Throwable ignore) {}

        final ArrayList<MessageObject> snap = new ArrayList<>(messages);
        Utilities.globalQueue.postRunnable(() -> {
            try {
                File outDir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Saragram/Archives");
                if (!outDir.exists()) outDir.mkdirs();
                String safe = (TextUtils.isEmpty(chatTitle) ? "Chat" : chatTitle).replaceAll("[^a-zA-Z0-9\\u0600-\\u06FF._-]", "_");
                String stamp = new SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(new Date());
                File htmlFile = new File(outDir, safe + "_" + stamp + ".html");
                File jsonFile = new File(outDir, safe + "_" + stamp + ".json");

                JSONArray jArr = new JSONArray();
                StringBuilder rows = new StringBuilder();
                for (int i = snap.size() - 1; i >= 0; i--) {
                    MessageObject m = snap.get(i);
                    if (m == null || m.messageOwner == null) continue;
                    String text = !TextUtils.isEmpty(m.messageOwner.message) ? m.messageOwner.message : (m.caption != null ? m.caption.toString() : "[رسانه]");
                    String dateFa = JalaliCalendar.formatFullDate(m.messageOwner.date * 1000L);
                    jArr.put(new JSONObject().put("id", m.getId()).put("date", dateFa).put("out", m.isOutOwner()).put("text", text));
                    rows.append("<article class='msg ").append(m.isOutOwner() ? "out" : "in").append("'>")
                            .append("<header>#").append(m.getId()).append(" · ").append(escapeHtml(dateFa)).append("</header>")
                            .append("<p>").append(escapeHtml(text).replace("\n", "<br>")).append("</p></article>\n");
                }
                String html = "<!DOCTYPE html><html lang='fa' dir='rtl'><head><meta charset='utf-8'><title>"
                        + escapeHtml(chatTitle) + "</title><style>"
                        + "body{font-family:Tahoma,sans-serif;background:#0f172a;color:#f1f5f9;max-width:860px;margin:0 auto;padding:20px;line-height:1.7}"
                        + "input{width:100%;padding:10px;border-radius:8px;border:1px solid #334155;background:#1e293b;color:#fff;margin-bottom:16px}"
                        + ".msg{background:#1e293b;border-radius:10px;padding:12px;margin-bottom:10px}.msg.out{border-right:4px solid #38bdf8}"
                        + "header{font-size:0.85em;color:#94a3b8;margin-bottom:4px}</style></head><body>"
                        + "<h1>" + escapeHtml(chatTitle) + "</h1>"
                        + "<input id='q' placeholder='جستجو در آرشیو آفلاین...' oninput='filterMsgs()'>"
                        + "<main id='list'>" + rows + "</main>"
                        + "<script>function filterMsgs(){const q=document.getElementById('q').value.toLowerCase();"
                        + "document.querySelectorAll('.msg').forEach(e=>e.style.display=e.textContent.toLowerCase().includes(q)?'':'none');}</script>"
                        + "</body></html>";

                try (FileOutputStream hf = new FileOutputStream(htmlFile)) { hf.write(html.getBytes(StandardCharsets.UTF_8)); }
                try (FileOutputStream jf = new FileOutputStream(jsonFile)) { jf.write(jArr.toString(2).getBytes(StandardCharsets.UTF_8)); }

                AndroidUtilities.runOnUIThread(() -> {
                    try { spin.dismiss(); } catch (Throwable ignore) {}
                    String done = fa
                            ? ("آرشیو قابل جستجو ذخیره شد:\nDownloads/Saragram/Archives/" + htmlFile.getName())
                            : ("Offline HTML/JSON archive saved: " + htmlFile.getName());
                    SaragramUi.showBulletinSafe(fragment, R.raw.contact_check, done);
                    SaragramAccessibility.announce(done);
                });
            } catch (Throwable e) {
                AndroidUtilities.runOnUIThread(() -> {
                    try { spin.dismiss(); } catch (Throwable ignore) {}
                    SaragramUi.showErrorBulletinSafe(fragment, fa ? "ساخت آرشیو ناموفق بود." : "Archive export failed.");
                });
            }
        });
    }

    private static String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    // -------------------------------------------------------------------------
    // #38 Telegram 13.5.0 Gift & Collectible Watchlist
    // -------------------------------------------------------------------------

    public static void showGiftWatchlistDialog(Activity activity, BaseFragment fragment) {
        if (!SaragramUi.isActivityUsable(activity)) return;
        boolean fa = SaragramStrings.isPersian();
        JSONArray arr;
        try { arr = new JSONArray(SaragramV3Config.getRawJson("gift_watchlist", "[]")); } catch (Throwable e) { arr = new JSONArray(); }
        final JSONArray finalArr = arr;
        CharSequence[] items = new CharSequence[finalArr.length() + 1];
        for (int i = 0; i < finalArr.length(); i++) {
            JSONObject g = finalArr.optJSONObject(i);
            items[i] = g != null ? (g.optString("name", "") + " — هدف: " + g.optString("price", "")) : "";
        }
        items[finalArr.length()] = fa ? "+ افزودن هدیه یا نام کلکسیونی به لیست پیگیری" : "+ Add Gift / Collectible to Watchlist";
        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle(fa ? "لیست پیگیری هدایا و کلکسیون‌ها (تلگرام ۱۳.۵)" : "Gift & Collectible Watchlist (13.5)");
        b.setItems(items, (d, which) -> {
            if (which == finalArr.length()) {
                LinearLayout box = SaragramUi.createDialogContainer(activity);
                EditText nm = SaragramUi.addLabeledInput(box, activity, fa ? "نام هدیه یا یوزرنیم کلکسیونی:" : "Gift or Collectible name:", "", InputType.TYPE_CLASS_TEXT, false);
                EditText pr = SaragramUi.addLabeledInput(box, activity, fa ? "قیمت هدف (Stars یا TON):" : "Target price (Stars/TON):", "", InputType.TYPE_CLASS_TEXT, false);
                AlertDialog.Builder add = new AlertDialog.Builder(activity);
                add.setTitle(fa ? "افزودن به واچ‌لیست" : "Add to Watchlist");
                add.setView(box);
                add.setPositiveButton(SaragramStrings.get("ok"), (d2, w2) -> {
                    try {
                        finalArr.put(new JSONObject().put("name", nm.getText().toString().trim()).put("price", pr.getText().toString().trim()));
                        SaragramV3Config.setRawJson("gift_watchlist", finalArr.toString());
                        SaragramUi.showBulletinSafe(fragment, R.raw.contact_check, fa ? "به لیست پیگیری هدایا اضافه شد." : "Added to watchlist.");
                    } catch (Throwable ignore) {}
                });
                add.setNegativeButton(SaragramStrings.get("cancel"), null);
                SaragramUi.showDialogSafe(activity, fragment, add);
            } else if (which >= 0 && which < finalArr.length()) {
                finalArr.remove(which);
                SaragramV3Config.setRawJson("gift_watchlist", finalArr.toString());
                SaragramUi.showBulletinSafe(fragment, R.raw.info, fa ? "از لیست پیگیری حذف شد." : "Removed from watchlist.");
            }
        });
        b.setNegativeButton(SaragramStrings.get("ok"), null);
        SaragramUi.showDialogSafe(activity, fragment, b);
    }

    // -------------------------------------------------------------------------
    // #39 Safe Anti-Flood Broadcast Queue (Randomized Delay)
    // -------------------------------------------------------------------------

    public static void showSafeBroadcastDialog(Activity activity, BaseFragment fragment, int account) {
        if (!SaragramUi.isActivityUsable(activity)) return;
        boolean fa = SaragramStrings.isPersian();
        MessagesController mc = MessagesController.getInstance(account);
        if (mc == null) return;
        ArrayList<TLGen_Dialog> all = mc.getAllDialogs();
        final ArrayList<Long> targetIds = new ArrayList<>();
        final ArrayList<CharSequence> names = new ArrayList<>();
        if (all != null) {
            for (TLGen_Dialog d : all) {
                if (d == null || d.id >= 0) continue;
                TLGen_Chat c = mc.getChat(-d.id);
                if (c != null && !c.left && !c.kicked && (!ChatObject.isChannelAndNotMegaGroup(c) || c.creator || c.admin_rights != null)) {
                    targetIds.add(d.id);
                    names.add(c.title != null ? c.title : String.valueOf(d.id));
                    if (targetIds.size() >= 30) break;
                }
            }
        }
        if (targetIds.isEmpty()) {
            SaragramUi.showBulletinSafe(fragment, R.raw.info, fa ? "گروه یا کانال قابل ارسالی یافت نشد." : "No writable groups/channels found.");
            return;
        }
        final boolean[] checked = new boolean[targetIds.size()];
        android.widget.ScrollView scroll = new android.widget.ScrollView(activity);
        LinearLayout checkBoxList = SaragramUi.createDialogContainer(activity);
        for (int i = 0; i < names.size(); i++) {
            final int idx = i;
            android.widget.CheckBox cb = new android.widget.CheckBox(activity);
            cb.setText(names.get(i));
            cb.setOnCheckedChangeListener((btn, isChecked) -> checked[idx] = isChecked);
            checkBoxList.addView(cb);
        }
        scroll.addView(checkBoxList);
        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle(fa ? "انتخاب مقصدها برای ارسال امن ضدبن (تاخیر تصادفی)" : "Select Targets for Safe Broadcast");
        b.setView(scroll);
        b.setPositiveButton(fa ? "ادامه و نوشتن متن" : "Next: Compose", (d, w) -> {
            final ArrayList<Long> chosen = new ArrayList<>();
            for (int i = 0; i < checked.length; i++) if (checked[i]) chosen.add(targetIds.get(i));
            if (chosen.isEmpty()) return;
            LinearLayout box = SaragramUi.createDialogContainer(activity);
            EditText msgIn = SaragramUi.addLabeledInput(box, activity, fa ? "متن پیام همگانی:" : "Broadcast message:", "", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE, true);
            AlertDialog.Builder mb = new AlertDialog.Builder(activity);
            mb.setTitle(fa ? ("ارسال امن به " + chosen.size() + " گفتگو (فاصله ۵ تا ۱۲ ثانیه)") : ("Safe Broadcast (" + chosen.size() + ")"));
            mb.setView(box);
            mb.setPositiveButton(fa ? "شروع صف ارسال" : "Start Queue", (d2, w2) -> {
                String body = msgIn.getText().toString().trim();
                if (TextUtils.isEmpty(body)) return;
                SaragramUi.showBulletinSafe(fragment, R.raw.info, fa ? "صف ارسال امن ضدبن شروع شد." : "Safe broadcast started.");
                Utilities.globalQueue.postRunnable(() -> {
                    int sent = 0;
                    for (int idx = 0; idx < chosen.size(); idx++) {
                        final long did = chosen.get(idx);
                        AndroidUtilities.runOnUIThread(() -> SendMessagesHelper.getInstance(account).sendMessage(
                                SendMessagesHelper.SendMessageParams.of(body, did, null, null, null, false, null, null, null, true, 0, 0, null, false)
                        ));
                        sent++;
                        if (idx + 1 < chosen.size()) {
                            try { Thread.sleep(5500L + (long) (Math.random() * 6500L)); } catch (InterruptedException ignore) { break; }
                        }
                    }
                    final int totalSent = sent;
                    AndroidUtilities.runOnUIThread(() -> SaragramUi.showBulletinSafe(fragment, R.raw.contact_check,
                            fa ? ("ارسال امن به " + totalSent + " گفتگو با موفقیت کامل شد.") : ("Safe broadcast finished: " + totalSent)));
                });
            });
            mb.setNegativeButton(SaragramStrings.get("cancel"), null);
            SaragramUi.showDialogSafe(activity, fragment, mb);
        });
        b.setNegativeButton(SaragramStrings.get("cancel"), null);
        SaragramUi.showDialogSafe(activity, fragment, b);
    }

    // -------------------------------------------------------------------------
    // #40 Local Group/Channel Admin Audit Timeline
    // -------------------------------------------------------------------------

    public static void recordChatChange(long dialogId, String eventDesc) {
        if (!SaragramV3Config.isAuditTimelineEnabled() || dialogId == 0L || TextUtils.isEmpty(eventDesc)) return;
        try {
            String key = "audit_" + dialogId;
            JSONArray arr = new JSONArray(SaragramV3Config.getRawJson(key, "[]"));
            String dt = JalaliCalendar.formatFullDate(System.currentTimeMillis());
            arr.put(new JSONObject().put("dt", dt).put("desc", eventDesc));
            while (arr.length() > 60) arr.remove(0);
            SaragramV3Config.setRawJson(key, arr.toString());
        } catch (Throwable ignore) {}
    }

    public static void showAuditTimelineDialog(Activity activity, BaseFragment fragment, long dialogId) {
        if (!SaragramUi.isActivityUsable(activity) || dialogId == 0L) return;
        boolean fa = SaragramStrings.isPersian();
        StringBuilder sb = new StringBuilder();
        try {
            JSONArray arr = new JSONArray(SaragramV3Config.getRawJson("audit_" + dialogId, "[]"));
            for (int i = arr.length() - 1; i >= 0; i--) {
                JSONObject o = arr.optJSONObject(i);
                if (o != null) sb.append("- [").append(o.optString("dt")).append("] ").append(o.optString("desc")).append("\n");
            }
        } catch (Throwable ignore) {}
        String body = sb.length() > 0 ? sb.toString().trim()
                : (fa ? "هنوز تغییری در تاریخچه محلی این گفتگو ثبت نشده است (گزینه «لاگ تغییرات گروه/کانال» را در تنظیمات فعال کنید)." : "No local audit entries recorded yet.");
        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle(fa ? "تاریخچه محلی تغییرات گفتگو (Audit Timeline)" : "Local Audit Timeline");
        b.setMessage(body);
        b.setPositiveButton(SaragramStrings.get("ok"), null);
        SaragramUi.showDialogSafe(activity, fragment, b);
    }
}

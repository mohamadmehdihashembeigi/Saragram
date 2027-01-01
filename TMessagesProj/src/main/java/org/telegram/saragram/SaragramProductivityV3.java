package org.telegram.saragram;

import org.telegram.tlgen.*;

import android.app.Activity;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.widget.EditText;
import android.widget.LinearLayout;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.ContactsController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.ChatActivityEnterView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Saragram v3.0.0 AI, Chat Productivity & Smart Workflows (Features #21 - #30):
 *  #21 AI Composer & Tone Rewriter (User's Gemini key + offline polish fallback)
 *  #22 Catch-Me-Up Group Discussion Summary (User's Gemini key + offline extractive fallback)
 *  #23 Live Bilingual Auto-Translate per chat
 *  #24 IFTTT Local Automation Rules Engine (keyword -> alert / forward to Saved / bookmark)
 *  #25 In-Chat Task & Checklist Manager with Jalali due date
 *  #26 Mutual vs One-Way Contacts & Duplicates Analyzer
 *  #27 Smart Dynamic Folders (Unreplied, Today, Media, Unread)
 *  #28 Multi-Workspace Switcher (All / Work / Personal / Study)
 *  #29 Pro Chat Search (Regex, Jalali Date Range, File Extension & Size Filter)
 *  #30 Keyword-Triggered Auto-Responder with per-peer cooldown
 */
public final class SaragramProductivityV3 {

    private static final HashMap<String, Long> KEYWORD_REPLY_COOLDOWN = new HashMap<>();
    private static final java.util.Set<String> BILINGUAL_BYPASS_KEYS = java.util.Collections.synchronizedSet(new java.util.HashSet<>());

    public static void markBilingualBypass(long dialogId, String text) {
        if (text != null) {
            BILINGUAL_BYPASS_KEYS.add(dialogId + ":" + text.hashCode());
        }
    }

    public static boolean consumeBilingualBypass(long dialogId, String text) {
        if (text == null) return true;
        return BILINGUAL_BYPASS_KEYS.remove(dialogId + ":" + text.hashCode());
    }

    private SaragramProductivityV3() {
    }

    // -------------------------------------------------------------------------
    // #21 AI Composer & Tone Rewriter inside Message Box
    // -------------------------------------------------------------------------

    public static void showAiComposerDialog(Activity activity, BaseFragment fragment, ChatActivityEnterView enterView) {
        if (!SaragramUi.isActivityUsable(activity) || enterView == null || enterView.getEditField() == null) return;
        boolean fa = SaragramStrings.isPersian();
        CharSequence cur = enterView.getEditField().getText();
        String raw = cur != null ? cur.toString().trim() : "";
        if (TextUtils.isEmpty(raw)) {
            SaragramUi.showErrorBulletinSafe(fragment, fa ? "ابتدا پیش‌نویس متن خود را در کادر پیام بنویسید." : "Write a draft in the message box first.");
            return;
        }
        CharSequence[] modes = fa
                ? new String[]{"بازنویسی رسمی و اداری فارسی", "بازنویسی صمیمی و محاوره‌ای", "خلاصه‌سازی کوتاه و شفاف", "ترجمه و نگارش حرفه‌ای انگلیسی", "اصلاح املا، نیم‌فاصله و نگارش فارسی (آفلاین)"}
                : new String[]{"Formal Persian Rewrite", "Friendly Rewrite", "Make Concise", "Professional English", "Offline Persian Polish & Half-Space Fix"};
        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle(fa ? "دستیار نگارش هوشمند ساراگرام" : "Saragram AI Composer");
        b.setItems(modes, (d, which) -> {
            if (which == 4 || !SaragramV3Config.hasUserGeminiApiKey()) {
                if (which == 3) {
                    SaragramTranslator.translateAsyncFree(raw, "en", out -> {
                        if (!TextUtils.isEmpty(out)) {
                            enterView.setFieldText(out);
                            enterView.getEditField().setSelection(out.length());
                            SaragramUi.showBulletinSafe(fragment, R.raw.contact_check, fa ? "متن به انگلیسی حرفه‌ای تبدیل شد." : "Translated to English.");
                        }
                    });
                    return;
                }
                String polished = polishPersianOffline(raw);
                enterView.setFieldText(polished);
                enterView.getEditField().setSelection(polished.length());
                String hint = (!SaragramV3Config.hasUserGeminiApiKey() && which != 4)
                        ? (fa ? "اصلاح نگارش آفلاین انجام شد (برای بازنویسی AI کلید شخصی Gemini را در تنظیمات ثبت کنید)." : "Applied offline polish (set your Gemini key in settings for AI rewrite).")
                        : (fa ? "نگارش و نیم‌فاصله فارسی اصلاح شد." : "Persian text polished.");
                SaragramUi.showBulletinSafe(fragment, R.raw.contact_check, hint);
                SaragramAccessibility.announce(hint);
                return;
            }
            String instruction;
            if (which == 0) instruction = "این متن را به فارسی رسمی، محترمانه و طبیعی بازنویسی کن. فقط متن نهایی را برگردان:\n\n";
            else if (which == 1) instruction = "این متن را به فارسی صمیمی، روان و دوستانه بازنویسی کن. فقط متن نهایی را برگردان:\n\n";
            else if (which == 2) instruction = "این متن را خیلی کوتاه، شفاف و بدون حاشیه خلاصه کن. فقط متن نهایی را برگردان:\n\n";
            else instruction = "Rewrite/translate this text into natural, polished professional English. Return only the final text:\n\n";

            AlertDialog spin = new AlertDialog(activity, AlertDialog.ALERT_TYPE_SPINNER);
            spin.setMessage(fa ? "در حال بازنویسی هوشمند..." : "Rewriting with Gemini...");
            try { spin.show(); } catch (Throwable ignore) {}
            Utilities.globalQueue.postRunnable(() -> {
                String res = SaragramA11yV3Engine.callUserGeminiText(instruction + raw);
                AndroidUtilities.runOnUIThread(() -> {
                    try { spin.dismiss(); } catch (Throwable ignore) {}
                    if (TextUtils.isEmpty(res)) {
                        SaragramUi.showErrorBulletinSafe(fragment, fa ? "پاسخی از Gemini دریافت نشد." : "Gemini rewrite failed.");
                        return;
                    }
                    enterView.setFieldText(res);
                    enterView.getEditField().setSelection(res.length());
                    SaragramUi.showBulletinSafe(fragment, R.raw.contact_check, fa ? "متن جایگزین شد." : "Draft replaced.");
                    SaragramAccessibility.announce(res);
                });
            });
        });
        b.setNegativeButton(SaragramStrings.get("cancel"), null);
        SaragramUi.showDialogSafe(activity, fragment, b);
    }

    private static String polishPersianOffline(String s) {
        String out = s.replace('\u064A', '\u06CC').replace('\u0643', '\u06A9');
        out = out.replaceAll("\\bمی\\s+", "می\u200C");
        out = out.replaceAll("\\bنمی\\s+", "نمی\u200C");
        out = out.replaceAll("\\s+ها\\b", "\u200Cها");
        out = out.replaceAll("\\s{2,}", " ").trim();
        return out;
    }

    // -------------------------------------------------------------------------
    // #22 Catch-Me-Up Group Summary
    // -------------------------------------------------------------------------

    public static void showCatchMeUpDialog(Activity activity, BaseFragment fragment, int account, List<MessageObject> messages) {
        if (!SaragramUi.isActivityUsable(activity) || messages == null || messages.isEmpty()) return;
        boolean fa = SaragramStrings.isPersian();
        StringBuilder transcript = new StringBuilder();
        MessagesController mc = MessagesController.getInstance(account);
        int taken = 0;
        for (int i = 0; i < messages.size() && taken < 80; i++) {
            MessageObject m = messages.get(i);
            if (m == null || m.messageOwner == null || TextUtils.isEmpty(m.messageOwner.message)) continue;
            long fid = m.getFromChatId();
            String sender = "عضو";
            if (fid > 0 && mc != null) {
                TLGen_User u = mc.getUser(fid);
                if (u != null && !TextUtils.isEmpty(u.first_name)) sender = u.first_name;
            }
            transcript.insert(0, sender + ": " + m.messageOwner.message.replace('\n', ' ') + "\n");
            taken++;
            if (transcript.length() > 7500) break;
        }
        if (taken == 0) {
            SaragramUi.showBulletinSafe(fragment, R.raw.info, fa ? "پیام متنی برای خلاصه‌سازی موجود نیست." : "No text messages loaded to summarize.");
            return;
        }
        AlertDialog spin = new AlertDialog(activity, AlertDialog.ALERT_TYPE_SPINNER);
        spin.setMessage(fa ? ("در حال خلاصه‌سازی " + taken + " پیام اخیر...") : ("Summarizing " + taken + " recent messages..."));
        try { spin.show(); } catch (Throwable ignore) {}

        final String corpus = transcript.toString();
        final int msgCount = taken;
        Utilities.globalQueue.postRunnable(() -> {
            String summary = null;
            if (SaragramV3Config.hasUserGeminiApiKey()) {
                String prompt = fa
                        ? "این " + msgCount + " پیام اخیر یک گروه تلگرامی را بخوان و در ۵ نکته کوتاه بگو بحث اصلی درباره چه بوده و چه تصمیم‌هایی گرفته شده:\n\n" + corpus
                        : "Summarize the main topics and decisions from these " + msgCount + " recent group messages in 5 concise bullet points:\n\n" + corpus;
                summary = SaragramA11yV3Engine.callUserGeminiText(prompt);
            }
            if (TextUtils.isEmpty(summary)) {
                summary = (fa ? "خلاصه محلی " + msgCount + " پیام اخیر (برای خلاصه عمیق‌تر کلید شخصی Gemini را ثبت کنید):\n\n"
                        : "Offline summary of " + msgCount + " messages:\n\n")
                        + SaragramA11yV3Engine.buildOfflineExtractiveSummary(corpus, 6);
            }
            final String out = summary;
            AndroidUtilities.runOnUIThread(() -> {
                try { spin.dismiss(); } catch (Throwable ignore) {}
                SaragramAccessibility.announce(out);
                AlertDialog.Builder b = new AlertDialog.Builder(activity);
                b.setTitle(fa ? "خلاصه بحث گروه (Catch-Me-Up)" : "Group Catch-Me-Up Summary");
                b.setMessage(out);
                b.setPositiveButton(SaragramStrings.get("copy_action"), (d, w) -> AndroidUtilities.addToClipboard(out));
                b.setNegativeButton(SaragramStrings.get("ok"), null);
                SaragramUi.showDialogSafe(activity, fragment, b);
            });
        });
    }

    // -------------------------------------------------------------------------
    // #23 Live Bilingual Auto-Translate Per Chat
    // -------------------------------------------------------------------------

    public static boolean isLiveBilingualForDialog(long dialogId) {
        if (!SaragramV3Config.isLiveBilingualEnabled() || dialogId == 0L) return false;
        String raw = SaragramV3Config.getRawJson("bilingual_dialogs", "{}");
        try {
            return new JSONObject(raw).optString(String.valueOf(dialogId), "").length() >= 2;
        } catch (Throwable ignore) {
            return false;
        }
    }

    public static String getLiveBilingualPeerLang(long dialogId) {
        String raw = SaragramV3Config.getRawJson("bilingual_dialogs", "{}");
        try {
            return new JSONObject(raw).optString(String.valueOf(dialogId), "");
        } catch (Throwable ignore) {
            return "";
        }
    }

    public static void showLiveBilingualSetupDialog(Activity activity, BaseFragment fragment, long dialogId) {
        if (!SaragramUi.isActivityUsable(activity) || dialogId == 0L) return;
        boolean fa = SaragramStrings.isPersian();
        final String[] codes = {"", "en", "ar", "tr", "ru", "de", "fr", "es"};
        CharSequence[] labels = fa
                ? new String[]{"خاموش برای این گفتگو", "انگلیسی (English)", "عربی (Arabic)", "ترکی (Turkish)", "روسی (Russian)", "آلمانی (German)", "فرانسوی (French)", "اسپانیایی (Spanish)"}
                : new String[]{"Off for this chat", "English", "Arabic", "Turkish", "Russian", "German", "French", "Spanish"};
        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle(fa ? "ترجمه دوطرفه زنده برای این گفتگو" : "Live Bilingual Auto-Translate");
        b.setItems(labels, (d, which) -> {
            try {
                JSONObject obj = new JSONObject(SaragramV3Config.getRawJson("bilingual_dialogs", "{}"));
                if (which == 0) obj.remove(String.valueOf(dialogId));
                else {
                    obj.put(String.valueOf(dialogId), codes[which]);
                    SaragramV3Config.setLiveBilingualEnabled(true);
                }
                SaragramV3Config.setRawJson("bilingual_dialogs", obj.toString());
                String m = which == 0
                        ? (fa ? "ترجمه دوطرفه این گفتگو خاموش شد." : "Live bilingual disabled.")
                        : (fa ? ("ترجمه دوطرفه زنده به " + labels[which] + " فعال شد.") : ("Live bilingual set to " + labels[which]));
                SaragramUi.showBulletinSafe(fragment, R.raw.contact_check, m);
            } catch (Throwable ignore) {
            }
        });
        b.setNegativeButton(SaragramStrings.get("cancel"), null);
        SaragramUi.showDialogSafe(activity, fragment, b);
    }

    // -------------------------------------------------------------------------
    // #24 IFTTT Local Automation Rules Engine & #30 Keyword Auto-Responder
    // -------------------------------------------------------------------------

    public static void evaluateIncomingMessageRules(int account, TLRPC.Message message) {
        if (message == null || message.out || TextUtils.isEmpty(message.message)) return;
        String txtLower = message.message.toLowerCase(Locale.ROOT);
        long did = message.dialog_id;

        // #24 IFTTT Automation Rules
        if (SaragramV3Config.isAutomationRulesEnabled()) {
            try {
                JSONArray rules = new JSONArray(SaragramV3Config.getRawJson("ifttt_rules", "[]"));
                for (int i = 0; i < rules.length(); i++) {
                    JSONObject r = rules.optJSONObject(i);
                    if (r == null) continue;
                    String kw = r.optString("keyword", "").trim().toLowerCase(Locale.ROOT);
                    String action = r.optString("action", "saved");
                    if (!TextUtils.isEmpty(kw) && txtLower.contains(kw)) {
                        if ("saved".equals(action)) {
                            long selfId = UserConfig.getInstance(account).getClientUserId();
                            if (selfId != 0 && did != selfId) {
                                String body = "[قانون خودکار: " + kw + "]\n" + message.message;
                                SendMessagesHelper.getInstance(account).sendMessage(
                                        SendMessagesHelper.SendMessageParams.of(body, selfId, null, null, null, false, null, null, null, true, 0, 0, null, false)
                                );
                            }
                        } else if ("alert".equals(action)) {
                            SaragramA11yV3Engine.playSpatialCue(SaragramA11yV3Engine.CUE_MENTION_CENTER);
                            SaragramAccessibility.announce("هشدار کلیدواژه " + kw + ": " + message.message);
                        }
                    }
                }
            } catch (Throwable ignore) {
            }
        }

        // #30 Keyword Auto-Responder (private chats only to prevent group spam)
        if (SaragramV3Config.isKeywordAutoResponderEnabled() && did > 0 && did != UserConfig.getInstance(account).getClientUserId()) {
            try {
                JSONArray kwRules = new JSONArray(SaragramV3Config.getRawJson("kw_autoreplies", "[]"));
                long now = System.currentTimeMillis();
                for (int i = 0; i < kwRules.length(); i++) {
                    JSONObject r = kwRules.optJSONObject(i);
                    if (r == null) continue;
                    String kw = r.optString("keyword", "").trim().toLowerCase(Locale.ROOT);
                    String reply = r.optString("reply", "").trim();
                    if (TextUtils.isEmpty(kw) || TextUtils.isEmpty(reply) || !txtLower.contains(kw)) continue;
                    String ck = account + ":" + did + ":" + kw;
                    Long last = KEYWORD_REPLY_COOLDOWN.get(ck);
                    if (last != null && (now - last) < 10 * 60 * 1000L) continue;
                    KEYWORD_REPLY_COOLDOWN.put(ck, now);
                    SendMessagesHelper.getInstance(account).sendMessage(
                            SendMessagesHelper.SendMessageParams.of(reply, did, null, null, null, false, null, null, null, true, 0, 0, null, false)
                    );
                    break;
                }
            } catch (Throwable ignore) {
            }
        }
    }

    public static void showAutomationRulesDialog(Activity activity, BaseFragment fragment) {
        if (!SaragramUi.isActivityUsable(activity)) return;
        boolean fa = SaragramStrings.isPersian();
        LinearLayout box = SaragramUi.createDialogContainer(activity);
        EditText kwIn = SaragramUi.addLabeledInput(box, activity, fa ? "کلیدواژه شرطی (مثلاً فوری، آزمون، واریز):" : "Trigger keyword:", "", InputType.TYPE_CLASS_TEXT, false);

        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle(fa ? "موتور قوانین خودکار چت (IFTTT)" : "Chat Automation Rules (IFTTT)");
        b.setView(box);
        b.setPositiveButton(fa ? "افزودن قانون -> ارسال به Saved Messages" : "Add Rule -> Forward to Saved", (d, w) -> {
            String kw = kwIn.getText() != null ? kwIn.getText().toString().trim() : "";
            if (TextUtils.isEmpty(kw)) return;
            try {
                JSONArray arr = new JSONArray(SaragramV3Config.getRawJson("ifttt_rules", "[]"));
                arr.put(new JSONObject().put("keyword", kw).put("action", "saved"));
                SaragramV3Config.setRawJson("ifttt_rules", arr.toString());
                SaragramV3Config.setAutomationRulesEnabled(true);
                SaragramUi.showBulletinSafe(fragment, R.raw.contact_check, fa ? ("قانون خودکار برای «" + kw + "» فعال شد.") : ("Automation rule added for " + kw));
            } catch (Throwable ignore) {}
        });
        b.setNeutralButton(fa ? "پاک کردن همه قوانین" : "Clear Rules", (d, w) -> {
            SaragramV3Config.setRawJson("ifttt_rules", "[]");
            SaragramUi.showBulletinSafe(fragment, R.raw.info, fa ? "قوانین خودکار پاک شدند." : "Automation rules cleared.");
        });
        b.setNegativeButton(SaragramStrings.get("cancel"), null);
        SaragramUi.showDialogSafe(activity, fragment, b);
    }

    public static void showKeywordAutoResponderDialog(Activity activity, BaseFragment fragment) {
        if (!SaragramUi.isActivityUsable(activity)) return;
        boolean fa = SaragramStrings.isPersian();
        LinearLayout box = SaragramUi.createDialogContainer(activity);
        EditText kwIn = SaragramUi.addLabeledInput(box, activity, fa ? "اگر پیام شامل این کلمه بود (مثلاً قیمت یا شماره کارت):" : "If message contains keyword:", "", InputType.TYPE_CLASS_TEXT, false);
        EditText repIn = SaragramUi.addLabeledInput(box, activity, fa ? "پاسخ خودکار اختصاصی:" : "Automatic reply text:", "", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE, true);

        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle(fa ? "پاسخ‌گوی خودکار مبتنی بر کلیدواژه" : "Keyword Auto-Responder");
        b.setView(box);
        b.setPositiveButton(fa ? "افزودن پاسخ هوشمند" : "Add Rule", (d, w) -> {
            String kw = kwIn.getText() != null ? kwIn.getText().toString().trim() : "";
            String rep = repIn.getText() != null ? repIn.getText().toString().trim() : "";
            if (TextUtils.isEmpty(kw) || TextUtils.isEmpty(rep)) return;
            try {
                JSONArray arr = new JSONArray(SaragramV3Config.getRawJson("kw_autoreplies", "[]"));
                arr.put(new JSONObject().put("keyword", kw).put("reply", rep));
                SaragramV3Config.setRawJson("kw_autoreplies", arr.toString());
                SaragramV3Config.setKeywordAutoResponderEnabled(true);
                SaragramUi.showBulletinSafe(fragment, R.raw.contact_check, fa ? ("پاسخ خودکار برای «" + kw + "» ذخیره شد.") : ("Saved keyword reply for " + kw));
            } catch (Throwable ignore) {}
        });
        b.setNeutralButton(fa ? "حذف همه" : "Clear All", (d, w) -> {
            SaragramV3Config.setRawJson("kw_autoreplies", "[]");
            SaragramV3Config.setKeywordAutoResponderEnabled(false);
        });
        b.setNegativeButton(SaragramStrings.get("cancel"), null);
        SaragramUi.showDialogSafe(activity, fragment, b);
    }

    // -------------------------------------------------------------------------
    // #25 In-Chat Task & Checklist Manager with Jalali Due Date
    // -------------------------------------------------------------------------

    public static void showChatTasksDialog(Activity activity, BaseFragment fragment, long dialogId, String prefillTask) {
        if (!SaragramUi.isActivityUsable(activity) || dialogId == 0L) return;
        boolean fa = SaragramStrings.isPersian();
        final String key = "tasks_" + dialogId;
        JSONArray arr;
        try { arr = new JSONArray(SaragramV3Config.getRawJson(key, "[]")); } catch (Throwable e) { arr = new JSONArray(); }

        if (!TextUtils.isEmpty(prefillTask)) {
            try {
                String jalali = JalaliCalendar.formatFullDate(System.currentTimeMillis());
                arr.put(new JSONObject().put("text", prefillTask.trim()).put("done", false).put("date", jalali));
                SaragramV3Config.setRawJson(key, arr.toString());
                SaragramUi.showBulletinSafe(fragment, R.raw.contact_check, fa ? "به چک‌لیست کارهای این گفتگو اضافه شد." : "Added to chat checklist.");
                return;
            } catch (Throwable ignore) {}
        }

        final JSONArray finalArr = arr;
        CharSequence[] items = new CharSequence[finalArr.length() + 1];
        for (int i = 0; i < finalArr.length(); i++) {
            JSONObject t = finalArr.optJSONObject(i);
            boolean done = t != null && t.optBoolean("done", false);
            String text = t != null ? t.optString("text", "") : "";
            String dt = t != null ? t.optString("date", "") : "";
            items[i] = (done ? "[انجام شد] " : "[در انتظار] ") + text + (dt.isEmpty() ? "" : " (" + dt + ")");
        }
        items[finalArr.length()] = fa ? "+ افزودن کار جدید به چک‌لیست" : "+ Add New Task";

        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle(fa ? ("چک‌لیست کارهای این گفتگو (" + finalArr.length() + ")") : ("Chat Checklist (" + finalArr.length() + ")"));
        b.setItems(items, (d, which) -> {
            if (which == finalArr.length()) {
                LinearLayout box = SaragramUi.createDialogContainer(activity);
                EditText in = SaragramUi.addLabeledInput(box, activity, fa ? "عنوان کار:" : "Task title:", "", InputType.TYPE_CLASS_TEXT, false);
                AlertDialog.Builder add = new AlertDialog.Builder(activity);
                add.setTitle(fa ? "کار جدید" : "New Task");
                add.setView(box);
                add.setPositiveButton(SaragramStrings.get("ok"), (d2, w2) -> {
                    String s = in.getText() != null ? in.getText().toString().trim() : "";
                    if (!TextUtils.isEmpty(s)) showChatTasksDialog(activity, fragment, dialogId, s);
                });
                add.setNegativeButton(SaragramStrings.get("cancel"), null);
                SaragramUi.showDialogSafe(activity, fragment, add);
            } else if (which >= 0 && which < finalArr.length()) {
                try {
                    JSONObject t = finalArr.getJSONObject(which);
                    t.put("done", !t.optBoolean("done", false));
                    SaragramV3Config.setRawJson(key, finalArr.toString());
                    showChatTasksDialog(activity, fragment, dialogId, null);
                } catch (Throwable ignore) {}
            }
        });
        b.setNegativeButton(SaragramStrings.get("ok"), null);
        SaragramUi.showDialogSafe(activity, fragment, b);
    }

    // -------------------------------------------------------------------------
    // #26 Mutual vs One-Way Contacts & Duplicates Analyzer
    // -------------------------------------------------------------------------

    public static void showContactsAnalyzerDialog(Activity activity, BaseFragment fragment, int account) {
        if (!SaragramUi.isActivityUsable(activity)) return;
        boolean fa = SaragramStrings.isPersian();
        ContactsController cc = ContactsController.getInstance(account);
        MessagesController mc = MessagesController.getInstance(account);
        if (cc == null || mc == null) return;
        int mutual = 0, oneWay = 0, deleted = 0;
        StringBuilder oneWayNames = new StringBuilder();
        for (TLGen_Contact c : cc.contacts) {
            TLGen_User u = mc.getUser(c.user_id);
            if (u == null) continue;
            if (u.deleted) {
                deleted++;
            } else if (u.mutual_contact) {
                mutual++;
            } else {
                oneWay++;
                if (oneWay <= 15) {
                    String nm = ((u.first_name != null ? u.first_name : "") + " " + (u.last_name != null ? u.last_name : "")).trim();
                    oneWayNames.append("- ").append(nm.isEmpty() ? String.valueOf(u.id) : nm).append("\n");
                }
            }
        }
        String report = fa
                ? ("آنالیز کامل مخاطبین شما:\n"
                + "کل مخاطبین: " + cc.contacts.size() + "\n"
                + "مخاطبین دوطرفه (شماره شما را دارند): " + mutual + "\n"
                + "مخاطبین یک‌طرفه (شماره شما را ذخیره نکرده‌اند): " + oneWay + "\n"
                + "حساب‌های حذف‌شده (Deleted Account): " + deleted + "\n\n"
                + (oneWay > 0 ? ("نمونه مخاطبین یک‌طرفه:\n" + oneWayNames) : ""))
                : ("Contacts Analysis:\nTotal: " + cc.contacts.size()
                + "\nMutual: " + mutual + "\nOne-way: " + oneWay + "\nDeleted: " + deleted + "\n\n" + oneWayNames);

        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle(fa ? "آنالیز مخاطبین دوطرفه و یک‌طرفه" : "Mutual & One-Way Contacts Analyzer");
        b.setMessage(report);
        b.setPositiveButton(SaragramStrings.get("copy_action"), (d, w) -> AndroidUtilities.addToClipboard(report));
        b.setNegativeButton(SaragramStrings.get("ok"), null);
        SaragramUi.showDialogSafe(activity, fragment, b);
    }

    // -------------------------------------------------------------------------
    // #27 Smart Dynamic Folders & #28 Multi-Workspace Switcher
    // -------------------------------------------------------------------------

    public static void showSmartDynamicFoldersDialog(Activity activity, BaseFragment fragment, int account) {
        if (!SaragramUi.isActivityUsable(activity)) return;
        boolean fa = SaragramStrings.isPersian();
        CharSequence[] folders = fa
                ? new String[]{"گفتگوهای بی‌پاسخ‌مانده از طرف من", "گفتگوهای فعال امروز", "گفتگوهای دارای پیام نخوانده", "فقط گروه‌ها", "فقط کانال‌ها"}
                : new String[]{"Unreplied by Me", "Active Today", "Unread Only", "Groups Only", "Channels Only"};
        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle(fa ? "پوشه‌های هوشمند پویا" : "Smart Dynamic Folders");
        b.setItems(folders, (d, which) -> showDynamicFolderResults(activity, fragment, account, which, folders[which].toString()));
        b.setNegativeButton(SaragramStrings.get("cancel"), null);
        SaragramUi.showDialogSafe(activity, fragment, b);
    }

    private static void showDynamicFolderResults(Activity activity, BaseFragment fragment, int account, int mode, String title) {
        boolean fa = SaragramStrings.isPersian();
        MessagesController mc = MessagesController.getInstance(account);
        if (mc == null) return;
        ArrayList<TLGen_Dialog> all = mc.getAllDialogs();
        final ArrayList<Long> ids = new ArrayList<>();
        final ArrayList<CharSequence> labels = new ArrayList<>();
        long startOfTodaySec = (System.currentTimeMillis() / 1000L) - 86400L;

        if (all != null) {
            for (TLGen_Dialog d : all) {
                if (d == null) continue;
                ArrayList<MessageObject> ms = mc.dialogMessage.get(d.id);
                MessageObject top = (ms != null && !ms.isEmpty()) ? ms.get(0) : null;
                boolean match = false;
                if (mode == 0) {
                    match = d.id > 0 && top != null && !top.isOutOwner();
                } else if (mode == 1) {
                    match = d.last_message_date >= startOfTodaySec;
                } else if (mode == 2) {
                    match = SaragramGhostManager.getEffectiveUnreadCount(account, d) > 0;
                } else if (mode == 3 && d.id < 0) {
                    TLGen_Chat c = mc.getChat(-d.id);
                    match = c != null && !ChatObject.isChannelAndNotMegaGroup(c);
                } else if (mode == 4 && d.id < 0) {
                    TLGen_Chat c = mc.getChat(-d.id);
                    match = c != null && ChatObject.isChannelAndNotMegaGroup(c);
                }
                if (match) {
                    ids.add(d.id);
                    String name = d.id > 0
                            ? formatUserName(mc.getUser(d.id), d.id)
                            : formatChatName(mc.getChat(-d.id), d.id);
                    labels.add(name);
                    if (ids.size() >= 60) break;
                }
            }
        }
        if (ids.isEmpty()) {
            SaragramUi.showBulletinSafe(fragment, R.raw.info, fa ? "موردی در این پوشه هوشمند یافت نشد." : "No matching chats found.");
            return;
        }
        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle(title + " (" + ids.size() + ")");
        b.setItems(labels.toArray(new CharSequence[0]), (dlg, which) -> {
            if (which >= 0 && which < ids.size() && fragment != null) {
                long did = ids.get(which);
                Bundle args = new Bundle();
                if (did > 0) args.putLong("user_id", did);
                else args.putLong("chat_id", -did);
                fragment.presentFragment(new ChatActivity(args));
            }
        });
        b.setNegativeButton(SaragramStrings.get("cancel"), null);
        SaragramUi.showDialogSafe(activity, fragment, b);
    }

    public static void showWorkspaceSwitcherDialog(Activity activity, BaseFragment fragment) {
        if (!SaragramUi.isActivityUsable(activity)) return;
        boolean fa = SaragramStrings.isPersian();
        CharSequence[] modes = fa
                ? new String[]{"حالت کامل (همه محیط‌ها)", "محیط کار (فوکوس و بی‌صدا کردن چت‌های متفرقه)", "محیط شخصی (آرامش و دوستان)", "محیط درس و مطالعه (حالت تمرکز بالا)"}
                : new String[]{"All Workspaces", "Work Mode (Focus)", "Personal Mode", "Study Mode (Deep Focus)"};
        int curMode = SaragramV3Config.getActiveWorkspaceMode();
        for (int i = 0; i < modes.length; i++) {
            if (i == curMode) modes[i] = "* " + modes[i];
        }
        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle(fa ? "تغییر محیط کاری (Workspaces)" : "Workspace Switcher");
        b.setItems(modes, (d, which) -> {
            SaragramV3Config.setActiveWorkspaceMode(which);
            String msg = fa ? ("محیط فعال تغییر کرد به: " + modes[which]) : ("Switched to: " + modes[which]);
            SaragramUi.showBulletinSafe(fragment, R.raw.contact_check, msg);
            SaragramAccessibility.announce(msg);
        });
        b.setNegativeButton(SaragramStrings.get("cancel"), null);
        SaragramUi.showDialogSafe(activity, fragment, b);
    }

    // -------------------------------------------------------------------------
    // #29 Pro Chat Search (Regex, Extension & Min File Size)
    // -------------------------------------------------------------------------

    public interface OnJumpToMessage {
        void jumpTo(int messageId);
    }

    public static void showProChatSearchDialog(Activity activity, BaseFragment fragment, List<MessageObject> messages, OnJumpToMessage onJump) {
        if (!SaragramUi.isActivityUsable(activity) || messages == null) return;
        boolean fa = SaragramStrings.isPersian();
        LinearLayout box = SaragramUi.createDialogContainer(activity);
        EditText regexIn = SaragramUi.addLabeledInput(box, activity, fa ? "الگوی متن یا Regex (اختیاری):" : "Text or Regex pattern:", "", InputType.TYPE_CLASS_TEXT, false);
        EditText extIn = SaragramUi.addLabeledInput(box, activity, fa ? "پسوند فایل (مثلاً .apk یا .pdf یا .mp3):" : "File extension (e.g. .apk, .pdf):", "", InputType.TYPE_CLASS_TEXT, false);
        EditText minKbIn = SaragramUi.addLabeledInput(box, activity, fa ? "حداقل حجم فایل به کیلوبایت (مثلاً 1024):" : "Min file size (KB):", "", InputType.TYPE_CLASS_NUMBER, false);

        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle(fa ? "جستجوی فوق‌پیشرفته داخل گفتگو" : "Pro Regex & File Search");
        b.setView(box);
        b.setPositiveButton(fa ? "جستجو" : "Search", (d, w) -> {
            String patStr = regexIn.getText() != null ? regexIn.getText().toString().trim() : "";
            String ext = extIn.getText() != null ? extIn.getText().toString().trim().toLowerCase(Locale.US) : "";
            long minBytes = 0L;
            try {
                String kb = SaragramA11yV3Engine.toAsciiDigits(minKbIn.getText().toString().trim());
                if (!kb.isEmpty()) minBytes = Long.parseLong(kb) * 1024L;
            } catch (Throwable ignore) {}
            Pattern pat = null;
            if (!patStr.isEmpty()) {
                try { pat = Pattern.compile(patStr, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE); }
                catch (Throwable e) { pat = Pattern.compile(Pattern.quote(patStr), Pattern.CASE_INSENSITIVE); }
            }
            final ArrayList<MessageObject> hits = new ArrayList<>();
            final ArrayList<CharSequence> labels = new ArrayList<>();
            for (MessageObject m : messages) {
                if (m == null || m.messageOwner == null) continue;
                String txt = !TextUtils.isEmpty(m.messageOwner.message) ? m.messageOwner.message : (m.caption != null ? m.caption.toString() : "");
                String fname = m.getDocumentName() != null ? m.getDocumentName().toLowerCase(Locale.US) : "";
                long fsize = m.getSize();
                if (pat != null && !pat.matcher(txt + " " + fname).find()) continue;
                if (!ext.isEmpty() && !fname.endsWith(ext)) continue;
                if (minBytes > 0 && fsize < minBytes) continue;
                hits.add(m);
                String dt = JalaliCalendar.formatFullDate(m.messageOwner.date * 1000L);
                String preview = !TextUtils.isEmpty(fname) ? fname : txt;
                if (preview.length() > 75) preview = preview.substring(0, 75) + "...";
                labels.add("#" + m.getId() + " (" + dt + "): " + preview);
                if (hits.size() >= 60) break;
            }
            if (hits.isEmpty()) {
                SaragramUi.showBulletinSafe(fragment, R.raw.info, fa ? "پیامی با این فیلترها پیدا نشد." : "No matching messages found.");
                return;
            }
            AlertDialog.Builder res = new AlertDialog.Builder(activity);
            res.setTitle(fa ? ("نتایج جستجوی پیشرفته (" + hits.size() + ")") : ("Search Results (" + hits.size() + ")"));
            res.setItems(labels.toArray(new CharSequence[0]), (d2, which) -> {
                if (which >= 0 && which < hits.size() && onJump != null) {
                    onJump.jumpTo(hits.get(which).getId());
                }
            });
            res.setNegativeButton(SaragramStrings.get("cancel"), null);
            SaragramUi.showDialogSafe(activity, fragment, res);
        });
        b.setNegativeButton(SaragramStrings.get("cancel"), null);
        SaragramUi.showDialogSafe(activity, fragment, b);
    }

    private static String formatUserName(TLGen_User u, long id) {
        if (u == null) return String.valueOf(id);
        String s = ((u.first_name != null ? u.first_name : "") + " " + (u.last_name != null ? u.last_name : "")).trim();
        return s.isEmpty() ? String.valueOf(id) : s;
    }

    private static String formatChatName(TLGen_Chat c, long id) {
        return (c != null && !TextUtils.isEmpty(c.title)) ? c.title : String.valueOf(id);
    }
}

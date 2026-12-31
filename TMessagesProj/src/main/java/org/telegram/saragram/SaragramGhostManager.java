package org.telegram.saragram;

import org.telegram.tlgen.*;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLObject;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Privacy & Ghost Mode request filter with persistent local-read masking (no read receipt sent
 * to Telegram servers, while the user's own unread badge and "1 new message" bar stay cleanly
 * cleared across chat exits and reloads until a genuinely newer message arrives) and optional
 * per-chat Ghost Mode whitelist/blacklist.
 */
public final class SaragramGhostManager {

    private static final String PREFS_LOCAL_READ = "saragram_ghost_local_reads";
    private static final String PREFS_PER_CHAT = "saragram_ghost_per_chat";

    public static final int GHOST_SCOPE_ALL = 0;
    public static final int GHOST_SCOPE_ONLY_LIST = 1;
    public static final int GHOST_SCOPE_EXCEPT_LIST = 2;

    private static volatile long explicitReadUntilMs = 0L;
    private static volatile int explicitReadAccount = -1;
    private static volatile long explicitReadDialogId = 0L;
    private static final ConcurrentHashMap<String, Integer> LOCAL_READ_CACHE = new ConcurrentHashMap<>();

    private SaragramGhostManager() {
    }

    public static void allowExplicitReadBriefly() {
        explicitReadAccount = -1;
        explicitReadDialogId = 0L;
        explicitReadUntilMs = SystemClock.elapsedRealtime() + 3000L;
    }

    public static void allowExplicitReadBriefly(int account, long dialogId) {
        explicitReadAccount = account;
        explicitReadDialogId = dialogId;
        explicitReadUntilMs = SystemClock.elapsedRealtime() + 3000L;
    }

    public static boolean isExplicitReadAllowed() {
        return SystemClock.elapsedRealtime() < explicitReadUntilMs && explicitReadDialogId == 0L;
    }

    public static boolean isExplicitReadAllowedFor(int account, long dialogId) {
        if (SystemClock.elapsedRealtime() >= explicitReadUntilMs) {
            return false;
        }
        if (explicitReadDialogId == 0L) {
            return true;
        }
        return explicitReadAccount == account && explicitReadDialogId == dialogId;
    }

    private static SharedPreferences getReadPrefs() {
        Context ctx = ApplicationLoader.applicationContext;
        return ctx == null ? null : ctx.getSharedPreferences(PREFS_LOCAL_READ, Context.MODE_PRIVATE);
    }

    private static SharedPreferences getPerChatPrefs() {
        Context ctx = ApplicationLoader.applicationContext;
        return ctx == null ? null : ctx.getSharedPreferences(PREFS_PER_CHAT, Context.MODE_PRIVATE);
    }

    private static String localReadKey(int account, long dialogId) {
        return account + "_" + dialogId;
    }

    public static void recordLocalRead(int account, long dialogId, int maxMsgId) {
        if (dialogId == 0 || maxMsgId <= 0 || maxMsgId == Integer.MAX_VALUE) {
            return;
        }
        String k = localReadKey(account, dialogId);
        int prev = getLocalReadMaxId(account, dialogId);
        int next = Math.max(prev, maxMsgId);
        LOCAL_READ_CACHE.put(k, next);
        SharedPreferences p = getReadPrefs();
        if (p != null) {
            p.edit().putInt(k, next).apply();
        }
    }

    public static int getLocalReadMaxId(int account, long dialogId) {
        if (dialogId == 0) return 0;
        String k = localReadKey(account, dialogId);
        Integer cached = LOCAL_READ_CACHE.get(k);
        if (cached != null) return cached;
        SharedPreferences p = getReadPrefs();
        int val = p != null ? p.getInt(k, 0) : 0;
        LOCAL_READ_CACHE.put(k, val);
        return val;
    }

    /**
     * Returns the user-visible local unread count for a dialog. When Ghost Don't Read is active for this
     * dialog and the user already opened and locally read up to top_message, returns 0 cleanly; the moment
     * a brand-new message arrives (top_message > localReadMaxId), returns only the newly arrived count.
     */
    public static int getEffectiveUnreadCount(int account, TLGen_Dialog dialog) {
        if (dialog == null) return 0;
        int raw = dialog.unread_count;
        if (raw <= 0) return 0;
        if (!shouldBlockReadForDialog(account, dialog.id)) {
            return raw;
        }
        int localMax = getLocalReadMaxId(account, dialog.id);
        if (localMax <= 0) {
            return raw;
        }
        if (dialog.top_message > 0 && dialog.top_message <= localMax) {
            return 0;
        }
        if (dialog.top_message > localMax) {
            return Math.min(raw, dialog.top_message - localMax);
        }
        return raw;
    }

    /**
     * Applies the persisted local-read state to a loaded or synced dialog in memory so leaving and
     * re-entering a chat (or refreshing the dialog list) never restores old "1 new message" badges
     * while Ghost Mode keeps read receipts blocked on Telegram's server.
     */
    public static void applyLocalReadMask(int account, TLGen_Dialog dialog) {
        if (dialog == null || dialog.id == 0) {
            return;
        }
        if (!shouldBlockReadForDialog(account, dialog.id)) {
            return;
        }
        int localMax = getLocalReadMaxId(account, dialog.id);
        if (localMax <= 0) {
            return;
        }
        int clampedMax = dialog.top_message > 0 ? Math.min(localMax, dialog.top_message) : localMax;
        if (dialog.read_inbox_max_id < clampedMax) {
            dialog.read_inbox_max_id = clampedMax;
        }
        dialog.unread_count = getEffectiveUnreadCount(account, dialog);
        if (dialog.unread_count == 0 && dialog.top_message > 0 && dialog.top_message <= localMax) {
            dialog.unread_mark = false;
        }
    }

    // --- Per-chat Ghost Mode whitelist/blacklist ---

    public static int getPerChatScopeMode() {
        SharedPreferences p = getPerChatPrefs();
        return p != null ? p.getInt("scope_mode", GHOST_SCOPE_ALL) : GHOST_SCOPE_ALL;
    }

    public static void setPerChatScopeMode(int mode) {
        SharedPreferences p = getPerChatPrefs();
        if (p != null) p.edit().putInt("scope_mode", mode).apply();
    }

    public static boolean isDialogInGhostList(int account, long dialogId) {
        SharedPreferences p = getPerChatPrefs();
        if (p == null) return false;
        Set<String> set = p.getStringSet("dialogs_" + account, null);
        return set != null && set.contains(String.valueOf(dialogId));
    }

    public static boolean toggleDialogInGhostList(int account, long dialogId) {
        SharedPreferences p = getPerChatPrefs();
        if (p == null) return false;
        String key = "dialogs_" + account;
        Set<String> cur = p.getStringSet(key, null);
        Set<String> next = cur != null ? new HashSet<>(cur) : new HashSet<>();
        String idStr = String.valueOf(dialogId);
        boolean added;
        if (next.contains(idStr)) {
            next.remove(idStr);
            added = false;
        } else {
            next.add(idStr);
            added = true;
        }
        p.edit().putStringSet(key, next).apply();
        return added;
    }

    public static boolean isGhostActiveForDialog(int account, long dialogId) {
        if (!SaragramConfig.isPerChatGhostEnabled()) {
            return true;
        }
        int scope = getPerChatScopeMode();
        if (scope == GHOST_SCOPE_ALL || dialogId == 0) {
            return true;
        }
        boolean inList = isDialogInGhostList(account, dialogId);
        return scope == GHOST_SCOPE_ONLY_LIST ? inList : !inList;
    }

    public static boolean shouldBlockReadForDialog(int account, long dialogId) {
        if (!SaragramConfig.isGhostDontRead() || isExplicitReadAllowedFor(account, dialogId)) {
            return false;
        }
        return isGhostActiveForDialog(account, dialogId);
    }

    private static long extractDialogIdFromPeer(TLGen_InputPeer peer) {
        if (peer instanceof TLGen_InputPeer_inputPeerUser) {
            return ((TLGen_InputPeer_inputPeerUser) peer).user_id;
        }
        if (peer instanceof TLGen_InputPeer_inputPeerChat) {
            return -((TLGen_InputPeer_inputPeerChat) peer).chat_id;
        }
        if (peer instanceof TLGen_InputPeer_inputPeerChannel) {
            return -((TLGen_InputPeer_inputPeerChannel) peer).channel_id;
        }
        return 0L;
    }

    private static long extractDialogIdFromChannel(TLGen_InputChannel channel) {
        if (channel instanceof TLGen_InputChannel_inputChannel) {
            long cid = ((TLGen_InputChannel_inputChannel) channel).channel_id;
            return cid != 0 ? -cid : 0L;
        }
        if (channel != null && channel.channel_id != 0) {
            return -channel.channel_id;
        }
        return 0L;
    }

    public static boolean shouldBlockRequest(TLObject object) {
        return shouldBlockRequest(UserConfig.selectedAccount, object);
    }

    public static boolean shouldBlockRequest(int account, TLObject object) {
        if (object == null) {
            return false;
        }
        if (SaragramConfig.isGhostStayOffline() && object instanceof TLMethod_account_updateStatus) {
            ((TLMethod_account_updateStatus) object).offline = true;
            return false;
        }
        if (SaragramConfig.isGhostDontType() && object instanceof TLMethod_messages_setTyping) {
            long did = extractDialogIdFromPeer(((TLMethod_messages_setTyping) object).peer);
            return isGhostActiveForDialog(account, did);
        }
        if (SaragramConfig.isGhostDontRead()) {
            if (object instanceof TLMethod_messages_readHistory) {
                long did = extractDialogIdFromPeer(((TLMethod_messages_readHistory) object).peer);
                return !isExplicitReadAllowedFor(account, did) && isGhostActiveForDialog(account, did);
            }
            if (object instanceof TLMethod_channels_readHistory) {
                long did = extractDialogIdFromChannel(((TLMethod_channels_readHistory) object).channel);
                return !isExplicitReadAllowedFor(account, did) && isGhostActiveForDialog(account, did);
            }
            if (object instanceof TLMethod_channels_readMessageContents) {
                long did = extractDialogIdFromChannel(((TLMethod_channels_readMessageContents) object).channel);
                return !isExplicitReadAllowedFor(account, did) && isGhostActiveForDialog(account, did);
            }
            if (object instanceof TLMethod_messages_readDiscussion) {
                long did = extractDialogIdFromPeer(((TLMethod_messages_readDiscussion) object).peer);
                return !isExplicitReadAllowedFor(account, did) && isGhostActiveForDialog(account, did);
            }
            if (object instanceof TLMethod_messages_readSavedHistory) {
                long did = extractDialogIdFromPeer(((TLMethod_messages_readSavedHistory) object).peer);
                return !isExplicitReadAllowedFor(account, did) && isGhostActiveForDialog(account, did);
            }
            if (object instanceof TLMethod_messages_readMentions) {
                long did = extractDialogIdFromPeer(((TLMethod_messages_readMentions) object).peer);
                return !isExplicitReadAllowedFor(account, did) && isGhostActiveForDialog(account, did);
            }
            if (object instanceof TLMethod_messages_readReactions) {
                long did = extractDialogIdFromPeer(((TLMethod_messages_readReactions) object).peer);
                return !isExplicitReadAllowedFor(account, did) && isGhostActiveForDialog(account, did);
            }
            if (object instanceof TLMethod_messages_readPollVotes) {
                long did = extractDialogIdFromPeer(((TLMethod_messages_readPollVotes) object).peer);
                return !isExplicitReadAllowedFor(account, did) && isGhostActiveForDialog(account, did);
            }
            if (object instanceof TLMethod_stories_readStories) {
                long did = extractDialogIdFromPeer(((TLMethod_stories_readStories) object).peer);
                return !isExplicitReadAllowedFor(account, did) && isGhostActiveForDialog(account, did);
            }
            if (object instanceof TLMethod_messages_readMessageContents
                    || object instanceof TLMethod_messages_readEncryptedHistory) {
                return !isExplicitReadAllowed();
            }
        }
        if (SaragramConfig.isDisableAds() && object instanceof TLMethod_messages_getSponsoredMessages) {
            return true;
        }
        if (SaragramConfig.isDisableCloudDrafts() && object instanceof TLMethod_messages_saveDraft) {
            return true;
        }
        return false;
    }
}

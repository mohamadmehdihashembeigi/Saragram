package org.telegram.saragram;

import org.telegram.tlgen.*;

import android.text.TextUtils;

import org.telegram.messenger.MessagesController;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;

import java.util.HashMap;
import java.util.Map;

/**
 * Automatic away responder for incoming private messages with per-peer cooldown protection
 * so it never loops, replies to bots, or triggers on groups/channels (Feature #4).
 */
public final class SaragramAutoReplyManager {

    private static final Map<Long, Long> lastReplyAt = new HashMap<>();

    private SaragramAutoReplyManager() {
    }

    public static synchronized void onIncomingMessage(int account, TLRPC.Message msg) {
        if (!SaragramConfig.isAutoReplyEnabled() || msg == null || msg.out) {
            return;
        }
        if (msg.peer_id == null || !(msg.peer_id instanceof TLGen_Peer_peerUser)) {
            return;
        }
        long userId = msg.peer_id.user_id;
        if (userId <= 0 || userId == UserConfig.getInstance(account).getClientUserId()) {
            return;
        }
        MessagesController mc = MessagesController.getInstance(account);
        if (mc == null) return;
        TLGen_User user = mc.getUser(userId);
        if (user == null || user.bot || user.self || user.support || user.deleted) {
            return;
        }
        if (mc.isDialogMuted(userId, 0)) {
            return;
        }
        // Only reply to fresh messages arriving now (within last 60s), never historical sync
        int nowSec = (int) (System.currentTimeMillis() / 1000L);
        if (msg.date <= 0 || Math.abs(nowSec - msg.date) > 90) {
            return;
        }
        String replyText = SaragramConfig.getAutoReplyText();
        if (TextUtils.isEmpty(replyText)) {
            return;
        }
        long nowMs = System.currentTimeMillis();
        long cooldownMs = SaragramConfig.getAutoReplyCooldownMinutes() * 60_000L;
        Long prev = lastReplyAt.get(userId);
        if (prev != null && (nowMs - prev) < cooldownMs) {
            return;
        }
        lastReplyAt.put(userId, nowMs);

        try {
            SendMessagesHelper.SendMessageParams params = SendMessagesHelper.SendMessageParams.of(
                    replyText, userId, null, null, null, false, null, null, null, true, 0, 0, null, false
            );
            SendMessagesHelper.getInstance(account).sendMessage(params);
        } catch (Throwable ignore) {
        }
    }
}

package org.telegram.saragram;

import android.os.SystemClock;

import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_account;

/**
 * Privacy & Ghost Mode request filter. All modes default strictly OFF.
 */
public final class SaragramGhostManager {

    private static volatile long explicitReadUntilMs = 0L;

    private SaragramGhostManager() {
    }

    public static void allowExplicitReadBriefly() {
        explicitReadUntilMs = SystemClock.elapsedRealtime() + 3000L;
    }

    public static boolean isExplicitReadAllowed() {
        return SystemClock.elapsedRealtime() < explicitReadUntilMs;
    }

    public static boolean shouldBlockRequest(TLObject object) {
        if (object == null) {
            return false;
        }
        if (SaragramConfig.isGhostStayOffline() && object instanceof TL_account.updateStatus) {
            ((TL_account.updateStatus) object).offline = true;
            return false;
        }
        if (SaragramConfig.isGhostDontType() && object instanceof TLRPC.TL_messages_setTyping) {
            return true;
        }
        if (SaragramConfig.isGhostDontRead() && !isExplicitReadAllowed()) {
            if (object instanceof TLRPC.TL_messages_readHistory
                    || object instanceof TLRPC.TL_channels_readHistory
                    || object instanceof TLRPC.TL_messages_readMessageContents
                    || object instanceof TLRPC.TL_messages_readEncryptedHistory) {
                return true;
            }
        }
        if (SaragramConfig.isDisableAds() && object instanceof TLRPC.TL_messages_getSponsoredMessages) {
            return true;
        }
        if (SaragramConfig.isDisableCloudDrafts() && object instanceof TLRPC.TL_messages_saveDraft) {
            return true;
        }
        return false;
    }
}

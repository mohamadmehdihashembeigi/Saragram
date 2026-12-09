package org.telegram.saragram;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import org.telegram.messenger.ApplicationLoader;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Unlimited local pinned chats manager (Feature #1) stored purely on-device per account.
 */
public final class SaragramLocalPinManager {

    private static final String PREFS_NAME = "saragram_local_pins";

    private SaragramLocalPinManager() {
    }

    private static SharedPreferences prefs() {
        Context ctx = ApplicationLoader.applicationContext;
        return ctx == null ? null : ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    private static String key(int account) {
        return "pins_" + account;
    }

    public static synchronized Set<Long> getPinnedIds(int account) {
        Set<Long> result = new LinkedHashSet<>();
        SharedPreferences p = prefs();
        if (p == null) return result;
        String raw = p.getString(key(account), "");
        if (TextUtils.isEmpty(raw)) return result;
        for (String part : raw.split(",")) {
            try {
                if (!part.trim().isEmpty()) {
                    result.add(Long.parseLong(part.trim()));
                }
            } catch (Throwable ignore) {
            }
        }
        return result;
    }

    public static synchronized boolean isPinned(int account, long dialogId) {
        return SaragramConfig.isLocalPinEnabled() && getPinnedIds(account).contains(dialogId);
    }

    public static synchronized boolean togglePin(int account, long dialogId) {
        Set<Long> pins = getPinnedIds(account);
        boolean added;
        if (pins.contains(dialogId)) {
            pins.remove(dialogId);
            added = false;
        } else {
            pins.add(dialogId);
            added = true;
        }
        save(account, pins);
        return added;
    }

    private static void save(int account, Set<Long> pins) {
        SharedPreferences p = prefs();
        if (p == null) return;
        StringBuilder sb = new StringBuilder();
        for (Long id : pins) {
            if (sb.length() > 0) sb.append(',');
            sb.append(id);
        }
        p.edit().putString(key(account), sb.toString()).apply();
    }
}

package org.telegram.saragram;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.InputType;
import android.text.TextUtils;
import android.widget.EditText;
import android.widget.FrameLayout;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.LayoutHelper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Local per-chat PIN lock manager. Strictly opt-in (default OFF).
 */
public final class SaragramChatLockManager {

    private static final String PREFS_NAME = "saragram_chat_lock";
    private static final String KEY_PIN_HASH = "pin_hash";
    private static final String KEY_LOCKED_IDS = "locked_dialog_ids";

    private static volatile SharedPreferences prefs;
    private static final Set<Long> unlockedSessionDialogs = Collections.synchronizedSet(new HashSet<>());

    private SaragramChatLockManager() {
    }

    private static SharedPreferences getPrefs() {
        if (prefs == null && ApplicationLoader.applicationContext != null) {
            synchronized (SaragramChatLockManager.class) {
                if (prefs == null) {
                    prefs = ApplicationLoader.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                }
            }
        }
        return prefs;
    }

    public static boolean hasPin() {
        SharedPreferences p = getPrefs();
        return p != null && !TextUtils.isEmpty(p.getString(KEY_PIN_HASH, ""));
    }

    public static void setPin(String pin) {
        SharedPreferences p = getPrefs();
        if (p != null && !TextUtils.isEmpty(pin)) {
            p.edit().putString(KEY_PIN_HASH, sha256(pin)).apply();
        }
    }

    public static boolean verifyPin(String pin) {
        if (TextUtils.isEmpty(pin)) {
            return false;
        }
        SharedPreferences p = getPrefs();
        if (p == null) {
            return false;
        }
        String saved = p.getString(KEY_PIN_HASH, "");
        return !saved.isEmpty() && saved.equals(sha256(pin));
    }

    public static boolean isDialogLocked(long dialogId) {
        if (!SaragramConfig.isLocalChatLockEnabled() || dialogId == 0 || !hasPin()) {
            return false;
        }
        SharedPreferences p = getPrefs();
        if (p == null) {
            return false;
        }
        Set<String> ids = p.getStringSet(KEY_LOCKED_IDS, null);
        return ids != null && ids.contains(String.valueOf(dialogId));
    }

    public static boolean needsUnlockPrompt(long dialogId) {
        return isDialogLocked(dialogId) && !unlockedSessionDialogs.contains(dialogId);
    }

    public static void lockAllSessions() {
        unlockedSessionDialogs.clear();
    }

    public static void setDialogLocked(long dialogId, boolean locked) {
        SharedPreferences p = getPrefs();
        if (p == null || dialogId == 0) {
            return;
        }
        Set<String> prev = p.getStringSet(KEY_LOCKED_IDS, null);
        Set<String> next = prev == null ? new HashSet<>() : new HashSet<>(prev);
        if (locked) {
            next.add(String.valueOf(dialogId));
            unlockedSessionDialogs.remove(dialogId);
        } else {
            next.remove(String.valueOf(dialogId));
            unlockedSessionDialogs.remove(dialogId);
        }
        p.edit().putStringSet(KEY_LOCKED_IDS, next).apply();
    }

    public static void toggleLockForChat(Context context, BaseFragment fragment, long dialogId) {
        if (context == null || dialogId == 0) {
            return;
        }
        if (isDialogLocked(dialogId)) {
            promptUnlock(context, fragment, dialogId, () -> {
                setDialogLocked(dialogId, false);
                if (fragment != null) {
                    BulletinFactory.of(fragment).createSimpleBulletin(org.telegram.messenger.R.raw.contact_check, SaragramStrings.get("chat_lock_unlocked_done")).show();
                }
            }, null);
            return;
        }
        if (!hasPin()) {
            promptCreatePin(context, fragment, () -> {
                setDialogLocked(dialogId, true);
                unlockedSessionDialogs.add(dialogId);
                if (fragment != null) {
                    BulletinFactory.of(fragment).createSimpleBulletin(org.telegram.messenger.R.raw.contact_check, SaragramStrings.get("chat_lock_locked_done")).show();
                }
            });
        } else {
            setDialogLocked(dialogId, true);
            unlockedSessionDialogs.add(dialogId);
            if (fragment != null) {
                BulletinFactory.of(fragment).createSimpleBulletin(org.telegram.messenger.R.raw.contact_check, SaragramStrings.get("chat_lock_locked_done")).show();
            }
        }
    }

    public static void promptCreatePin(Context context, BaseFragment fragment, Runnable onCreated) {
        if (context == null) {
            return;
        }
        FrameLayout container = new FrameLayout(context);
        EditText input = new EditText(context);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        input.setHint(SaragramStrings.get("chat_lock_set_pin_hint"));
        input.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        input.setHintTextColor(Theme.getColor(Theme.key_dialogTextHint));
        container.addView(input, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 24, 8, 24, 0));

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle(SaragramStrings.get("chat_lock_set_pin_title"));
        builder.setView(container);
        builder.setPositiveButton(SaragramStrings.get("save"), (d, w) -> {
            String pin = input.getText() != null ? input.getText().toString().trim() : "";
            if (pin.length() < 4) {
                if (fragment != null) {
                    BulletinFactory.of(fragment).createErrorBulletin(SaragramStrings.get("chat_lock_pin_short")).show();
                }
                return;
            }
            setPin(pin);
            if (onCreated != null) {
                onCreated.run();
            }
        });
        builder.setNegativeButton(SaragramStrings.get("cancel"), null);
        if (fragment != null) {
            fragment.showDialog(builder.create());
        } else {
            builder.show();
        }
    }

    public static void promptUnlock(Context context, BaseFragment fragment, long dialogId, Runnable onSuccess, Runnable onCancel) {
        if (context == null) {
            if (onCancel != null) onCancel.run();
            return;
        }
        FrameLayout container = new FrameLayout(context);
        EditText input = new EditText(context);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        input.setHint(SaragramStrings.get("chat_lock_enter_pin_hint"));
        input.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        input.setHintTextColor(Theme.getColor(Theme.key_dialogTextHint));
        container.addView(input, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 24, 8, 24, 0));

        final boolean[] unlocked = new boolean[]{false};
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle(SaragramStrings.get("chat_lock_enter_pin_title"));
        builder.setView(container);
        builder.setPositiveButton(SaragramStrings.get("ok"), (d, w) -> {
            String pin = input.getText() != null ? input.getText().toString().trim() : "";
            if (verifyPin(pin)) {
                unlocked[0] = true;
                unlockedSessionDialogs.add(dialogId);
                if (onSuccess != null) {
                    onSuccess.run();
                }
            } else {
                if (fragment != null) {
                    BulletinFactory.of(fragment).createErrorBulletin(SaragramStrings.get("chat_lock_wrong_pin")).show();
                }
                if (onCancel != null) {
                    onCancel.run();
                }
            }
        });
        builder.setNegativeButton(SaragramStrings.get("cancel"), (d, w) -> {
            if (onCancel != null) {
                onCancel.run();
            }
        });
        AlertDialog dlg = builder.create();
        dlg.setCanceledOnTouchOutside(false);
        dlg.setOnDismissListener(d -> {
            if (!unlocked[0] && onCancel != null) {
                onCancel.run();
            }
        });
        if (fragment != null) {
            fragment.showDialog(dlg);
        } else {
            dlg.show();
        }
    }

    private static String sha256(String raw) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(("saragram_pin:" + raw).getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                sb.append(String.format("%02x", b & 0xff));
            }
            return sb.toString();
        } catch (Exception e) {
            return String.valueOf(raw.hashCode());
        }
    }
}

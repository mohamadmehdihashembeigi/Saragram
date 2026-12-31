package org.telegram.saragram;

import org.telegram.tlgen.*;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.util.Base64;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.zxing.EncodeHintType;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BuildVars;
import org.telegram.messenger.TelegramQRCodeWriter;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

import java.util.HashMap;

public final class SaragramQrLoginHelper {

    public interface AuthCallback {
        void onAuthorized(TLGen_auth_Authorization_authorization auth);
    }

    private SaragramQrLoginHelper() {
    }

    public static void showQrLoginDialog(BaseFragment fragment, int currentAccount, AuthCallback callback) {
        if (fragment == null || fragment.getParentActivity() == null) {
            return;
        }
        Context context = fragment.getParentActivity();
        LinearLayout container = new LinearLayout(context);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setGravity(Gravity.CENTER_HORIZONTAL);
        container.setPadding(AndroidUtilities.dp(20), AndroidUtilities.dp(12), AndroidUtilities.dp(20), AndroidUtilities.dp(8));

        ImageView qrImage = new ImageView(context);
        qrImage.setScaleType(ImageView.ScaleType.FIT_CENTER);
        qrImage.setBackgroundColor(Color.WHITE);
        qrImage.setContentDescription(SaragramStrings.get("qr_login_title"));
        int qrPx = AndroidUtilities.dp(240);
        container.addView(qrImage, LayoutHelper.createLinear(240, 240, Gravity.CENTER_HORIZONTAL, 0, 8, 0, 12));

        TextView statusView = new TextView(context);
        statusView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        statusView.setGravity(Gravity.CENTER);
        statusView.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        statusView.setText(SaragramStrings.get("qr_login_loading"));
        container.addView(statusView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL, 4, 0, 4, 4));

        final boolean[] dismissed = new boolean[]{false};
        final int[] activeReqId = new int[]{0};
        final Runnable[] pollTask = new Runnable[1];

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle(SaragramStrings.get("qr_login_title"));
        builder.setView(container);
        builder.setNegativeButton(SaragramStrings.get("cancel"), null);
        AlertDialog dialog = builder.create();
        dialog.setOnDismissListener(d -> {
            dismissed[0] = true;
            if (pollTask[0] != null) {
                AndroidUtilities.cancelRunOnUIThread(pollTask[0]);
            }
            if (activeReqId[0] != 0) {
                ConnectionsManager.getInstance(currentAccount).cancelRequest(activeReqId[0], true);
            }
        });
        fragment.showDialog(dialog);

        pollTask[0] = () -> {
            if (dismissed[0]) {
                return;
            }
            requestToken(currentAccount, qrImage, qrPx, statusView, dismissed, activeReqId, pollTask, dialog, callback);
        };
        pollTask[0].run();
    }

    private static void requestToken(
            int account,
            ImageView qrImage,
            int qrPx,
            TextView statusView,
            boolean[] dismissed,
            int[] activeReqId,
            Runnable[] pollTask,
            AlertDialog dialog,
            AuthCallback callback
    ) {
        if (dismissed[0]) {
            return;
        }
        TLMethod_auth_exportLoginToken req = new TLMethod_auth_exportLoginToken();
        req.api_id = BuildVars.APP_ID;
        req.api_hash = BuildVars.APP_HASH;
        for (int i = 0; i < UserConfig.MAX_ACCOUNT_COUNT; i++) {
            UserConfig uc = UserConfig.getInstance(i);
            if (uc.isClientActivated() && uc.getClientUserId() != 0) {
                req.except_ids.add(uc.getClientUserId());
            }
        }
        activeReqId[0] = ConnectionsManager.getInstance(account).sendRequest(req, (response, error) -> AndroidUtilities.runOnUIThread(() -> {
            if (dismissed[0]) {
                return;
            }
            if (error != null) {
                if ("SESSION_PASSWORD_NEEDED".equals(error.text)) {
                    statusView.setText(SaragramStrings.get("qr_login_2fa_note"));
                } else {
                    statusView.setText(SaragramStrings.get("qr_login_failed"));
                }
                return;
            }
            if (response instanceof TLGen_auth_LoginToken_loginToken) {
                TLGen_auth_LoginToken_loginToken tokenRes = (TLGen_auth_LoginToken_loginToken) response;
                String b64 = Base64.encodeToString(tokenRes.token, Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);
                String qrUrl = "tg://login?token=" + b64;
                Bitmap bmp = renderQr(qrUrl, qrPx);
                if (bmp != null) {
                    qrImage.setImageBitmap(bmp);
                }
                statusView.setText(SaragramStrings.get("qr_login_hint"));
                AndroidUtilities.runOnUIThread(pollTask[0], 3000L);
            } else if (response instanceof TLGen_auth_LoginToken_loginTokenMigrateTo) {
                TLGen_auth_LoginToken_loginTokenMigrateTo migrate = (TLGen_auth_LoginToken_loginTokenMigrateTo) response;
                TLMethod_auth_importLoginToken imp = new TLMethod_auth_importLoginToken();
                imp.token = migrate.token;
                ConnectionsManager.getInstance(account).sendRequest(imp, (r2, e2) -> AndroidUtilities.runOnUIThread(() -> {
                    if (dismissed[0]) {
                        return;
                    }
                    if (r2 instanceof TLGen_auth_LoginToken_loginTokenSuccess) {
                        handleSuccess((TLGen_auth_LoginToken_loginTokenSuccess) r2, dismissed, dialog, callback);
                    } else if (e2 != null && "SESSION_PASSWORD_NEEDED".equals(e2.text)) {
                        statusView.setText(SaragramStrings.get("qr_login_2fa_note"));
                    } else {
                        AndroidUtilities.runOnUIThread(pollTask[0], 2500L);
                    }
                }), null, null, ConnectionsManager.RequestFlagWithoutLogin, migrate.dc_id, ConnectionsManager.ConnectionTypeGeneric, true);
            } else if (response instanceof TLGen_auth_LoginToken_loginTokenSuccess) {
                handleSuccess((TLGen_auth_LoginToken_loginTokenSuccess) response, dismissed, dialog, callback);
            }
        }), ConnectionsManager.RequestFlagWithoutLogin);
    }

    private static void handleSuccess(
            TLGen_auth_LoginToken_loginTokenSuccess success,
            boolean[] dismissed,
            AlertDialog dialog,
            AuthCallback callback
    ) {
        if (success.authorization instanceof TLGen_auth_Authorization_authorization) {
            dismissed[0] = true;
            try {
                dialog.dismiss();
            } catch (Exception ignore) {
            }
            if (callback != null) {
                callback.onAuthorized((TLGen_auth_Authorization_authorization) success.authorization);
            }
        }
    }

    private static Bitmap renderQr(String contents, int size) {
        try {
            HashMap<EncodeHintType, Object> hints = new HashMap<>();
            hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
            hints.put(EncodeHintType.MARGIN, 1);
            TelegramQRCodeWriter writer = new TelegramQRCodeWriter();
            return writer.encode(contents, size, size, hints, null);
        } catch (Throwable e) {
            return null;
        }
    }
}

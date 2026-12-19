package org.telegram.saragram;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class SaragramSocialDownloadReceiver extends BroadcastReceiver {

    public static final String ACTION_CANCEL = "org.telegram.saragram.ACTION_CANCEL_SOCIAL_DOWNLOAD";
    public static final String EXTRA_DOWNLOAD_ID = "download_id";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) {
            return;
        }
        if (ACTION_CANCEL.equals(intent.getAction())) {
            int downloadId = intent.getIntExtra(EXTRA_DOWNLOAD_ID, -1);
            if (downloadId > 0) {
                SaragramSocialDownloader.cancelDownload(context, downloadId);
            }
        }
    }
}

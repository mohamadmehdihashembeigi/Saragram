package org.telegram.saragram;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.widget.RemoteViews;

import org.telegram.messenger.R;
import org.telegram.ui.LaunchActivity;

/**
 * Feature #49: Smart Home Screen Widget showing live Saragram proxy summary
 * with 1-tap quick launch into Saragram.
 */
public class SaragramHomeWidgetProvider extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        if (context == null || appWidgetManager == null || appWidgetIds == null) return;
        for (int widgetId : appWidgetIds) {
            RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.saragram_home_widget);
            boolean fa = SaragramStrings.isPersian();
            String title = fa ? "ساراگرام نسخه ۳" : "Saragram v3";
            String sub = SaragramProxyManager.getCurrentSummary();
            views.setTextViewText(R.id.sg_widget_title, title);
            views.setTextViewText(R.id.sg_widget_subtitle, sub);

            Intent launchIntent = new Intent(context, LaunchActivity.class);
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? PendingIntent.FLAG_IMMUTABLE : 0);
            PendingIntent pi = PendingIntent.getActivity(context, 4901, launchIntent, flags);
            views.setOnClickPendingIntent(R.id.sg_widget_root, pi);
            appWidgetManager.updateAppWidget(widgetId, views);
        }
    }
}

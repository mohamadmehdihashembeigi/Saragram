package org.telegram.saragram;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.BuildConfig;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;

import java.util.ArrayList;
import java.util.List;

/**
 * Displays a clean, item-by-item scrollable "What's New" dialog where every section header
 * and every single change is its own individual focusable row (ideal for both TalkBack/Jieshuo
 * single-swipe browsing and sighted scrolling), with zero raw Markdown symbols.
 */
public final class SaragramChangelogHelper {

    private static final String PREFS = "saragram_changelog";
    private static final String KEY_LAST_SEEN = "last_seen_version";
    private static boolean shownThisProcess = false;

    public static final class Entry {
        public final boolean isHeader;
        public final String title;
        public final String detail;

        public Entry(boolean isHeader, String title, String detail) {
            this.isHeader = isHeader;
            this.title = title;
            this.detail = detail;
        }
    }

    private SaragramChangelogHelper() {
    }

    public static void maybeShowAfterUpdate(Activity activity) {
        if (activity == null || activity.isFinishing() || shownThisProcess) {
            return;
        }
        Context ctx = ApplicationLoader.applicationContext;
        if (ctx == null) return;
        SharedPreferences p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String current = BuildConfig.SARAGRAM_VERSION;
        String lastSeen = p.getString(KEY_LAST_SEEN, "");
        if (TextUtils.equals(current, lastSeen)) {
            return;
        }
        shownThisProcess = true;
        AndroidUtilities.runOnUIThread(() -> {
            if (!activity.isFinishing()) {
                showChangelogDialog(activity, true);
            }
        }, 700);
    }

    public static void showChangelogDialog(Activity activity, boolean requireConfirm) {
        if (activity == null || activity.isFinishing()) return;
        String current = BuildConfig.SARAGRAM_VERSION;
        String remote = SaragramPanelClient.getRemoteChangelogForVersion(current);

        List<Entry> entries = !TextUtils.isEmpty(remote)
                ? parsePlainEntries(remote)
                : buildBuiltInEntries(SaragramStrings.isPersian());

        View content = buildStructuredListView(activity, entries);

        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle(SaragramStrings.format("whats_new_title_fmt", current));
        b.setView(content);
        b.setPositiveButton(SaragramStrings.get("whats_new_confirm"), (d, w) -> markCurrentVersionSeen());
        try {
            AlertDialog dialog = b.create();
            if (requireConfirm) {
                dialog.setCancelable(false);
                dialog.setCanceledOnTouchOutside(false);
            }
            dialog.show();
        } catch (Throwable ignore) {
        }
    }

    /**
     * Builds a clean scrollable list view from raw Markdown/plain release notes (used by both
     * the post-update changelog and the in-app updater dialog), stripping all raw Markdown markers.
     */
    public static View buildStructuredListViewFromText(Context context, String rawText) {
        return buildStructuredListView(context, parsePlainEntries(rawText));
    }

    public static String stripMarkdownNoise(String raw) {
        if (TextUtils.isEmpty(raw)) return "";
        return raw
                .replaceAll("\\*\\*(.*?)\\*\\*", "$1")
                .replaceAll("`([^`]+)`", "$1")
                .replaceAll("\\[([^\\]]+)\\]\\([^)]+\\)", "$1")
                .replaceAll("^#{1,6}\\s*", "")
                .replaceAll("^[•\\-*]+\\s*", "")
                .trim();
    }

    private static List<Entry> parsePlainEntries(String raw) {
        List<Entry> out = new ArrayList<>();
        if (TextUtils.isEmpty(raw)) return out;
        String[] lines = raw.replace("\r\n", "\n").split("\n");
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.equals("---") || trimmed.equals("***")) {
                continue;
            }
            boolean isHeading = trimmed.startsWith("#");
            String clean = stripMarkdownNoise(trimmed);
            if (clean.isEmpty()) continue;
            if (isHeading) {
                out.add(new Entry(true, clean, null));
            } else {
                int colon = clean.indexOf(':');
                if (colon > 2 && colon < 60 && colon < clean.length() - 2) {
                    String head = clean.substring(0, colon).trim();
                    String tail = clean.substring(colon + 1).trim();
                    out.add(new Entry(false, head, tail));
                } else {
                    out.add(new Entry(false, clean, null));
                }
            }
        }
        return out;
    }

    private static List<Entry> buildBuiltInEntries(boolean fa) {
        List<Entry> list = new ArrayList<>();
        if (fa) {
            list.add(new Entry(true, "ویژگی‌های جدید این نسخه", null));
            list.add(new Entry(false, "پشتیبانی تا ۱۰ اکانت همزمان رایگان", "بدون نیاز به اشتراک پرمیوم می‌توانید تا ۱۰ حساب کاربری فعال داشته باشید."));
            list.add(new Entry(false, "خواندن واقعی متن عکس (OCR) و تشخیص محتوای تصویر", "استخراج متن فارسی و انگلیسی از عکس‌ها و تشخیص خودکار محتوای تصاویر بدون متن (قابل فعال‌سازی در بخش دسترس‌پذیری)."));
            list.add(new Entry(false, "خواندن کامل آخرین پیام در لیست گفتگوها", "گزینه اختیاری در دسترس‌پذیری تا صفحه‌خوان متن کامل آخرین پیام هر گفتگو را بدون برش وسط کلمه بخواند."));
            list.add(new Entry(false, "ظاهر و پروفایل واقعی در صندوق چت‌های مخفی", "نمایش عکس پروفایل، وضعیت آنلاین، آخرین پیام و تعداد خوانده‌نشده‌ها دقیقاً مشابه لیست اصلی گفتگوها."));
            list.add(new Entry(false, "نمایش زمان نسبی آخرین بازدید مخاطبین", "انتخاب بین ساعت دقیق، زمان نسبی (مثلاً «۵ دقیقه پیش اینجا بوده») یا نمایش هر دو همزمان در تنظیمات عمومی."));

            list.add(new Entry(true, "رفع اشکال‌ها و بهبودها", null));
            list.add(new Entry(false, "ذخیره فایل‌ها در پوشه اختصاصی Saragram", "از این پس تمام فایل‌ها، عکس‌ها، ویدیوها و موزیک‌های ذخیره‌شده به جای پوشه تلگرام در Downloads/Saragram ذخیره می‌شوند."));
            list.add(new Entry(false, "خواندن کامل مقادیر تنظیمات در صفحه‌خوان", "مقادیر طولانی مثل کیفیت و بیت‌ریت ویس برای کاربران نابینا به صورت کامل خوانده می‌شوند بدون اینکه برای کاربران بینا از کادر بیرون بزنند."));
            list.add(new Entry(false, "بهبود پیمایش یک‌سوایپی و نود ریپلای", "در حالت یک‌سوایپی پیام‌های طولانی، ریپلای دیگر پنهان نمی‌شود و ادغام متن ریپلای به صورت پیش‌فرض خاموش است."));
            list.add(new Entry(false, "حذف کامل گزینه‌های تکراری تنظیمات", "تمام ۹ دسته‌بندی تنظیمات ساراگرام پاکسازی شدند تا هر گزینه فقط در جای اصلی خودش باشد."));
            list.add(new Entry(false, "صفحه تغییرات موردی و خوانا", "هر ویژگی و رفع باگ در یک ردیف جداگانه قابل سوایپ و اسکرول قرار گرفته است."));
            list.add(new Entry(false, "اصلاح نوار پوشه‌های پایین صفحه، قفل با تکان گوشی و کاستوم لنگوج", "انتقال واقعی نوار پوشه‌ها به پایین صفحه، باز شدن صفحه قفل تمام‌صفحه هنگام تکان دادن گوشی (بدون خروج از برنامه) و افزودن عنوان واضح بالای کادرهای ویرایش کاستوم لنگوج."));

            list.add(new Entry(true, "امکانات کلیدی سری ۲.۰", null));
            list.add(new Entry(false, "ارتقا به هسته تلگرام رسمی ۱۳.۴.۶", "پشتیبانی کامل از آخرین قابلیت‌های امنیتی و ارتباطی."));
            list.add(new Entry(false, "زبان اختصاصی (کاستوم لنگوج)", "ویرایش دلخواه متن دکمه‌ها و وضعیت‌های برنامه، قوانین جایگزینی کلمات و دریافت پک‌های آنلاین."));
            list.add(new Entry(false, "خواندن دقیق آرای نظرسنجی", "اعلام کل آرا، تعداد رأی و درصد هر گزینه و انتخاب شما توسط صفحه‌خوان."));
            list.add(new Entry(false, "استودیوی انکد، دیکد و رمزنگاری", "پشتیبانی از Base64، Hex، Binary، Morse، SHA-256 و رمزنگاری AES-256 در صفحه اختصاصی و منوی پیام‌ها."));
            list.add(new Entry(false, "خزانه گیف‌های محلی داخل پنل ایموجی", "افزودن گیف از حافظه گوشی و کپی یکجای گیف‌های ابری."));
            list.add(new Entry(false, "ابزارهای گفتگو، صوت و امنیت", "پین محلی نامحدود، زمان‌بند شمسی، پاسخ‌گوی خودکار، تغییر صدای حرفه‌ای، قفل اضطراری با تکان گوشی، حالت مطالعه و جعبه ابزار ادمین."));
        } else {
            list.add(new Entry(true, "New in 2.0.1", null));
            list.add(new Entry(false, "Up to 10 Simultaneous Free Accounts", "Use up to 10 active accounts side by side without requiring Premium."));
            list.add(new Entry(false, "Hybrid Persian & English Photo OCR", "Real text extraction from photos plus on-device scene description when no text is present."));
            list.add(new Entry(false, "Full Chat-List Last Message Reading", "Optional accessibility toggle so screen readers read the full last message without mid-word truncation."));
            list.add(new Entry(false, "Real Profiles in Hidden Chats Vault", "Hidden chats now render real avatars, last message previews, timestamps, and unread counts."));

            list.add(new Entry(true, "Fixes & Polish", null));
            list.add(new Entry(false, "Save Files to Downloads/Saragram", "All saved files, photos, videos, and music are stored under Saragram folders instead of Telegram."));
            list.add(new Entry(false, "Full Screen-Reader Values in Settings", "Long option values stay visually clean while TalkBack and Jieshuo read the complete text."));
            list.add(new Entry(false, "Improved Single-Swipe & Reply Handling", "Replies stay separate and accessible in single-swipe mode; reply-merge summary is off by default."));
            list.add(new Entry(false, "Zero Duplicate Settings", "All 9 settings categories were cleaned up so every option appears once in its right place."));
            list.add(new Entry(false, "Item-by-Item Changelog Screen", "Every feature and fix is now a separate swipeable and scrollable card."));
        }
        return list;
    }

    private static View buildStructuredListView(Context context, List<Entry> entries) {
        LinearLayout container = new LinearLayout(context);
        container.setOrientation(LinearLayout.VERTICAL);
        int hPad = AndroidUtilities.dp(18);
        container.setPadding(hPad, AndroidUtilities.dp(8), hPad, AndroidUtilities.dp(12));

        int primaryColor = Theme.getColor(Theme.key_dialogTextBlack);
        int secondaryColor = Theme.getColor(Theme.key_dialogTextGray3);
        int accentColor = Theme.getColor(Theme.key_windowBackgroundWhiteBlueHeader);
        int dividerColor = Theme.getColor(Theme.key_divider);

        for (int i = 0; i < entries.size(); i++) {
            Entry e = entries.get(i);
            if (e.isHeader) {
                TextView header = new TextView(context);
                header.setText(e.title);
                header.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
                header.setTypeface(AndroidUtilities.bold());
                header.setTextColor(accentColor);
                header.setFocusable(true);
                header.setPadding(0, AndroidUtilities.dp(i == 0 ? 4 : 14), 0, AndroidUtilities.dp(6));
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    header.setAccessibilityHeading(true);
                }
                container.addView(header, new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            } else {
                LinearLayout row = new LinearLayout(context);
                row.setOrientation(LinearLayout.VERTICAL);
                row.setFocusable(true);
                row.setPadding(AndroidUtilities.dp(6), AndroidUtilities.dp(8), AndroidUtilities.dp(6), AndroidUtilities.dp(8));

                TextView titleView = new TextView(context);
                titleView.setText(e.title);
                titleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f);
                titleView.setTypeface(AndroidUtilities.bold());
                titleView.setTextColor(primaryColor);
                titleView.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                row.addView(titleView);

                if (!TextUtils.isEmpty(e.detail)) {
                    TextView detailView = new TextView(context);
                    detailView.setText(e.detail);
                    detailView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
                    detailView.setTextColor(secondaryColor);
                    detailView.setLineSpacing(AndroidUtilities.dp(2), 1.0f);
                    detailView.setPadding(0, AndroidUtilities.dp(3), 0, 0);
                    detailView.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                    row.addView(detailView);
                    row.setContentDescription(e.title + ". " + e.detail);
                } else {
                    row.setContentDescription(e.title);
                }

                container.addView(row, new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

                if (i + 1 < entries.size() && !entries.get(i + 1).isHeader) {
                    View div = new View(context);
                    div.setBackgroundColor(dividerColor);
                    div.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                    LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1);
                    dlp.topMargin = AndroidUtilities.dp(2);
                    dlp.bottomMargin = AndroidUtilities.dp(2);
                    container.addView(div, dlp);
                }
            }
        }

        return container;
    }

    public static void markCurrentVersionSeen() {
        Context ctx = ApplicationLoader.applicationContext;
        if (ctx == null) return;
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LAST_SEEN, BuildConfig.SARAGRAM_VERSION)
                .apply();
    }
}

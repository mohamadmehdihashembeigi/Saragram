package org.telegram.saragram;

import android.content.Context;
import android.view.View;

import org.telegram.messenger.NotificationCenter;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;

/**
 * Unified TalkBack-accessible control center for all 50+ Saragram v3.0.0 capabilities
 * (Telegram 13.5.0 base, Free Channel Auto-Translate, '/' Reaction Search, Built-in StereoLab
 * Stereo Mic, Personal Gemini AI tools, Productivity, Channel/Admin, and Cloudflare Resilience).
 */
public class SaragramV3SettingsActivity extends UniversalFragment {

    private static final int ID_GEMINI_KEY = 100;
    private static final int ID_FREE_CH_TRANSLATE = 101;
    private static final int ID_SLASH_REACTIONS = 102;
    private static final int ID_MY_CREATED_TOPICS = 103;

    // Category 1: Next-Gen Accessibility (#1-#10)
    private static final int ID_AI_VISION = 110;
    private static final int ID_VOICE_AI_DIGEST = 111;
    private static final int ID_CONTINUOUS_READER = 112;
    private static final int ID_PER_CHAT_AUDIO = 113;
    private static final int ID_MD_CODE_A11Y = 114;
    private static final int ID_HW_KEYBOARD = 115;
    private static final int ID_RECEIPT_PARSER = 116;
    private static final int ID_SPATIAL_CUES = 117;
    private static final int ID_BOT_GRID = 118;
    private static final int ID_DAILY_BRIEFING_RUN = 119;

    // Category 2: Studio Audio, StereoLab Mic & Media (#11-#20)
    private static final int ID_STEREOLAB_MIC = 120;
    private static final int ID_STUDIO_MASTERING = 121;
    private static final int ID_AUDIO_TO_VOICE = 122;
    private static final int ID_VIDEONOTE_SHAPE = 123;
    private static final int ID_VOICE_STITCHER = 124;
    private static final int ID_VIDEO_SRT = 125;
    private static final int ID_PHOTO_CENSOR = 126;
    private static final int ID_TARGET_COMPRESS = 127;
    private static final int ID_PRO_DL_MGR = 128;
    private static final int ID_RINGTONE_STUDIO = 129;

    // Category 3: AI, Chat & Productivity (#21-#30)
    private static final int ID_AI_COMPOSER = 130;
    private static final int ID_CATCH_ME_UP = 131;
    private static final int ID_LIVE_BILINGUAL = 132;
    private static final int ID_AUTOMATION_RULES = 133;
    private static final int ID_INCHAT_TASKS = 134;
    private static final int ID_CONTACTS_ANALYZER = 135;
    private static final int ID_SMART_FOLDERS = 136;
    private static final int ID_WORKSPACE_SWITCH = 137;
    private static final int ID_PRO_SEARCH = 138;
    private static final int ID_KW_AUTORESPONDER = 139;

    // Category 4: Channel, Group & Admin (#31-#40)
    private static final int ID_RICH_POST = 140;
    private static final int ID_SMART_FWD = 141;
    private static final int ID_CH_INSIGHTS = 142;
    private static final int ID_GROUP_MOD = 143;
    private static final int ID_ACCOUNT_TAG = 144;
    private static final int ID_POLL_TEMPLATES = 145;
    private static final int ID_HTML_ARCHIVE = 146;
    private static final int ID_GIFT_WATCHLIST = 147;
    private static final int ID_SAFE_BROADCAST = 148;
    private static final int ID_AUDIT_TIMELINE = 149;

    // Category 5: Privacy, Resilient Network & Customization (#41-#50)
    private static final int ID_CF_DIAG = 150;
    private static final int ID_CARRIER_PROXY = 151;
    private static final int ID_PANIC_WIPE = 152;
    private static final int ID_LAYER2_AES = 153;
    private static final int ID_SANDBOX_BROWSER = 154;
    private static final int ID_MEDIA_FIREWALL = 155;
    private static final int ID_SGPACK = 156;
    private static final int ID_NOBLOCKS_STYLE = 157;
    private static final int ID_RESOURCE_MONITOR = 158;

    @Override
    protected boolean useSimpleActionBar() {
        return false;
    }

    @Override
    public View createView(Context context) {
        setHasOwnBackground(true);
        fragmentView = super.createView(context);
        listView.setSections();
        listView.setSectionsDrawBackground(true);
        return fragmentView;
    }

    @Override
    protected RecyclerListView getListViewForSimpleGlass() {
        return null;
    }

    @Override
    public boolean isSupportEdgeToEdge() {
        return true;
    }

    @Override
    protected CharSequence getTitle() {
        return SaragramStrings.isPersian() ? "ابزارها و قابلیت‌های نسخه ۳" : "Saragram v3.0 Pro Suite";
    }

    private void refresh() {
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        boolean fa = SaragramStrings.isPersian();

        items.add(UItem.asHeader(fa ? "ویژگی‌های کلیدی نسخه ۳.۰ (تلگرام ۱۳.۵.۰)" : "Key v3.0 Highlights (Telegram 13.5.0)"));
        items.add(UItem.asButton(ID_GEMINI_KEY,
                fa ? "کلید شخصی هوش مصنوعی (Gemini API)" : "Personal Gemini AI API Key",
                SaragramV3Config.hasUserGeminiApiKey() ? (fa ? "ثبت‌شده" : "Set") : (fa ? "آفلاین" : "Offline")));
        items.add(UItem.asCheck(ID_FREE_CH_TRANSLATE, fa ? "ترجمه خودکار رایگان کل کانال و چت با تشخیص زبان" : "Free Channel & Chat Auto-Translate")
                .setChecked(SaragramV3Config.isFreeChannelAutoTranslateEnabled()));
        items.add(UItem.asCheck(ID_SLASH_REACTIONS, fa ? "جستجوی ریاکشن‌های روی من با زدن «/» در جستجوی گروه" : "Search Reactions on Me with '/' in Groups")
                .setChecked(SaragramV3Config.isSlashReactionSearchEnabled()));
        items.add(UItem.asButton(ID_MY_CREATED_TOPICS, fa ? "کانال‌ها، گروه‌ها و تاپیک‌های من (۴ تب)" : "My Channels, Groups & Topics"));

        items.add(UItem.asHeader(fa ? "دسته ۱: دسترس‌پذیری نسل جدید و تاک‌بک" : "Category 1: Next-Gen Accessibility"));
        items.add(UItem.asCheck(ID_AI_VISION, fa ? "۱. توصیف هوشمند عکس و ویدیو (AI Vision)" : "1. AI Image & Video Captioning").setChecked(SaragramV3Config.isAiVisionEnabled()));
        items.add(UItem.asCheck(ID_VOICE_AI_DIGEST, fa ? "۲. خلاصه‌ساز هوشمند ویس‌های طولانی" : "2. Voice AI Digest").setChecked(SaragramV3Config.isVoiceAiDigestEnabled()));
        items.add(UItem.asCheck(ID_CONTINUOUS_READER, fa ? "۳. حالت مطالعه پیوسته کانال با TTS" : "3. Continuous Channel TTS Reader").setChecked(SaragramV3Config.isContinuousChannelReaderEnabled()));
        items.add(UItem.asCheck(ID_PER_CHAT_AUDIO, fa ? "۴. پروفایل سرعت و اکولایزر اختصاصی هر چت" : "4. Per-Chat Speed & EQ Profile").setChecked(SaragramV3Config.isPerChatAudioProfileEnabled()));
        items.add(UItem.asCheck(ID_MD_CODE_A11Y, fa ? "۵. خوانش ساختاری کد، جدول و Markdown (۱۳.۵)" : "5. Structural Code, Table & Markdown Reader").setChecked(SaragramV3Config.isMarkdownCodeA11yEnabled()));
        items.add(UItem.asCheck(ID_HW_KEYBOARD, fa ? "۶. کلیدهای میانبر کیبورد فیزیکی و بلوتوث (Alt+1/2/R/P)" : "6. Hardware & Bluetooth Keyboard Shortcuts").setChecked(SaragramV3Config.isHardwareKeyboardShortcutsEnabled()));
        items.add(UItem.asCheck(ID_RECEIPT_PARSER, fa ? "۷. تحلیلگر صوتی رسید بانکی فارسی (مبلغ به حروف)" : "7. Persian Bank Receipt Voice Parser").setChecked(SaragramV3Config.isReceiptParserEnabled()));
        items.add(UItem.asCheck(ID_SPATIAL_CUES, fa ? "۸. نشانه‌های صوتی استریو چپ و راست" : "8. Spatial Stereo Audio Cues").setChecked(SaragramV3Config.isSpatialAudioCuesEnabled()));
        items.add(UItem.asCheck(ID_BOT_GRID, fa ? "۹. اسکنر ردیف و ستون دکمه‌های شیشه‌ای ربات‌ها" : "9. Inline Bot Grid Scanner").setChecked(SaragramV3Config.isBotGridScannerEnabled()));
        items.add(UItem.asButton(ID_DAILY_BRIEFING_RUN, fa ? "۱۰. پخش پادکست خلاصه پیام‌های نخوانده امروز" : "10. Play Daily Audio Briefing"));

        items.add(UItem.asHeader(fa ? "دسته ۲: استودیو صوت، StereoLab و مدیا" : "Category 2: Studio Audio & Pro Media"));
        items.add(UItem.asCheck(ID_STEREOLAB_MIC, fa ? "۱۱. موتور میکروفون استریو واقعی StereoLab (Switch 5)" : "11. Built-in StereoLab Stereo Mic Engine").setChecked(SaragramV3Config.isStereoLabEngineEnabled()));
        items.add(UItem.asCheck(ID_STUDIO_MASTERING, fa ? "۱۲. حذف نویز باد و مسترینگ استودیویی ویس" : "12. Studio Voice Mastering DSP").setChecked(SaragramV3Config.isStudioVoiceMasteringEnabled()));
        items.add(UItem.asCheck(ID_AUDIO_TO_VOICE, fa ? "۱۳. تبدیل فایل صوتی به ویس تلگرامی واقعی" : "13. Audio-to-Voice Converter").setChecked(SaragramV3Config.isAudioToVoiceEnabled()));
        items.add(UItem.asButton(ID_VIDEONOTE_SHAPE, fa ? "۱۴. شکل پیام ویدیویی ۱۳.۵ و تبدیل ویدیو گالری" : "14. VideoNote Shapes (13.5) & Converter"));
        items.add(UItem.asCheck(ID_VOICE_STITCHER, fa ? "۱۵. چسباندن چند ویس به یک فایل پادکست واحد" : "15. Multi-Voice Podcast Stitcher").setChecked(SaragramV3Config.isVoiceStitcherEnabled()));
        items.add(UItem.asCheck(ID_VIDEO_SRT, fa ? "۱۶. ترجمه خودکار زیرنویس SRT/VTT به فارسی" : "16. Video SRT/VTT Persian Translator").setChecked(SaragramV3Config.isVideoSrtSubtitlesEnabled()));
        items.add(UItem.asCheck(ID_PHOTO_CENSOR, fa ? "۱۷. سانسور و شطرنجی سریع بخش‌های حساس عکس" : "17. Quick Photo Censor & Pixelate").setChecked(SaragramV3Config.isPhotoCensorEditorEnabled()));
        items.add(UItem.asCheck(ID_TARGET_COMPRESS, fa ? "۱۸. فشرده‌ساز هوشمند با حجم هدف دقیق" : "18. Target-Size Smart Compressor").setChecked(SaragramV3Config.isTargetSizeCompressorEnabled()));
        items.add(UItem.asButton(ID_PRO_DL_MGR, fa ? "۱۹. مدیریت دانلود حرفه‌ای شبیه IDM" : "19. Pro Download Manager & Speed Cap"));
        items.add(UItem.asCheck(ID_RINGTONE_STUDIO, fa ? "۲۰. استودیوی برش موزیک کانال و ساخت زنگ گوشی" : "20. Ringtone Studio & Cutter").setChecked(SaragramV3Config.isRingtoneStudioEnabled()));

        items.add(UItem.asHeader(fa ? "دسته ۳: هوش مصنوعی، چت و بهره‌وری" : "Category 3: AI, Chat & Productivity"));
        items.add(UItem.asCheck(ID_AI_COMPOSER, fa ? "۲۱. دستیار نگارش و ویراستاری هوشمند در کادر چت" : "21. AI Composer & Persian Polish").setChecked(SaragramV3Config.isAiComposerEnabled()));
        items.add(UItem.asCheck(ID_CATCH_ME_UP, fa ? "۲۲. خلاصه‌ساز بحث‌های شلوغ گروه (Catch-Me-Up)" : "22. Group Catch-Me-Up Summary").setChecked(SaragramV3Config.isCatchMeUpEnabled()));
        items.add(UItem.asCheck(ID_LIVE_BILINGUAL, fa ? "۲۳. ترجمه دوطرفه زنده و خودکار در چت" : "23. Live Bilingual Auto-Translate").setChecked(SaragramV3Config.isLiveBilingualEnabled()));
        items.add(UItem.asButton(ID_AUTOMATION_RULES, fa ? "۲۴. موتور قوانین خودکار چت (IFTTT)" : "24. Automation Rules (IFTTT)"));
        items.add(UItem.asCheck(ID_INCHAT_TASKS, fa ? "۲۵. چک‌لیست و مدیریت کارهای درون‌چتی با تاریخ شمسی" : "25. In-Chat Checklist & Tasks").setChecked(SaragramV3Config.isInChatTasksEnabled()));
        items.add(UItem.asButton(ID_CONTACTS_ANALYZER, fa ? "۲۶. آنالیز مخاطبین دوطرفه و یک‌طرفه" : "26. Mutual vs One-Way Contacts Analyzer"));
        items.add(UItem.asButton(ID_SMART_FOLDERS, fa ? "۲۷. پوشه‌های هوشمند پویا (بی‌پاسخ، امروز، نخوانده)" : "27. Smart Dynamic Folders"));
        items.add(UItem.asButton(ID_WORKSPACE_SWITCH, fa ? "۲۸. تغییر محیط کاری (کار / شخصی / درس)" : "28. Workspace Switcher (Work/Personal/Study)"));
        items.add(UItem.asCheck(ID_PRO_SEARCH, fa ? "۲۹. جستجوی فوق‌پیشرفته با Regex و پسوند/حجم فایل" : "29. Pro Regex & File Size Search").setChecked(SaragramV3Config.isProChatSearchEnabled()));
        items.add(UItem.asButton(ID_KW_AUTORESPONDER, fa ? "۳۰. پاسخ‌گوی خودکار مبتنی بر کلیدواژه" : "30. Keyword Auto-Responder"));

        items.add(UItem.asHeader(fa ? "دسته ۴: مدیریت کانال، گروه و ابزار ادمین‌ها" : "Category 4: Channels, Groups & Admins"));
        items.add(UItem.asCheck(ID_RICH_POST, fa ? "۳۱. ادیتور حرفه‌ای پست کانال (لینک مخفی و امضا)" : "31. Rich Channel Post Builder").setChecked(SaragramV3Config.isRichPostBuilderEnabled()));
        items.add(UItem.asCheck(ID_SMART_FWD, fa ? "۳۲. کپی و فوروارد هوشمند با جایگزینی آیدی" : "32. Smart Auto-Forwarder & Replacer").setChecked(SaragramV3Config.isSmartAutoForwarderEnabled()));
        items.add(UItem.asCheck(ID_CH_INSIGHTS, fa ? "۳۳. داشبورد آمار رشد و بهترین ساعت انتشار کانال" : "33. Channel Growth Insights").setChecked(SaragramV3Config.isChannelInsightsEnabled()));
        items.add(UItem.asCheck(ID_GROUP_MOD, fa ? "۳۴. ابزار سریع ضدلینک و ضداسپم ادمین گروه" : "34. Group Mod Anti-Spam Helper").setChecked(SaragramV3Config.isGroupModHelperEnabled()));
        items.add(UItem.asButton(ID_ACCOUNT_TAG, fa ? "۳۵. برچسب اکانت فعال (پشتیبانی تا ۱۰ اکانت رایگان)" : "35. Active Account Tag (10 Free Accounts)"));
        items.add(UItem.asButton(ID_POLL_TEMPLATES, fa ? "۳۶. قالب‌های آماده نظرسنجی و آزمون (۱۳.۵)" : "36. Poll & Quiz Templates (13.5)"));
        items.add(UItem.asCheck(ID_HTML_ARCHIVE, fa ? "۳۷. آرشیو آفلاین قابل جستجوی HTML و JSON" : "37. Offline Searchable HTML/JSON Archive").setChecked(SaragramV3Config.isOfflineHtmlArchiveEnabled()));
        items.add(UItem.asButton(ID_GIFT_WATCHLIST, fa ? "۳۸. لیست پیگیری قیمت هدایا و کلکسیون‌ها (۱۳.۵)" : "38. Gift & Collectible Watchlist (13.5)"));
        items.add(UItem.asButton(ID_SAFE_BROADCAST, fa ? "۳۹. صف ارسال امن همگانی با تاخیر ضدبن" : "39. Safe Anti-Flood Broadcast Queue"));
        items.add(UItem.asCheck(ID_AUDIT_TIMELINE, fa ? "۴۰. ثبت تاریخچه محلی تغییرات گروه و کانال" : "40. Local Group/Channel Audit Timeline").setChecked(SaragramV3Config.isAuditTimelineEnabled()));

        items.add(UItem.asHeader(fa ? "دسته ۵: حریم خصوصی، کلادفلر ضدقطعی و شخصی‌سازی" : "Category 5: Privacy, Cloudflare & Styling"));
        items.add(UItem.asButton(ID_CF_DIAG, fa ? "۴۱. تست اتصال چنددامنه‌ای کلادفلر و DoH" : "41. Cloudflare Multi-Endpoint & DoH Test"));
        items.add(UItem.asButton(ID_CARRIER_PROXY, fa ? "۴۲. فیلتر پروکسی بر اساس اپراتور (همراه اول/ایرانسل/مخابرات)" : "42. Carrier-Specific Proxy Filter", SaragramV3Config.getPreferredCarrier()));
        items.add(UItem.asCheck(ID_PANIC_WIPE, fa ? "۴۳. قفل و پاک‌سازی اضطراری با ۳ بار فشار ولوم پایین" : "43. Panic Wipe Trigger (3x Volume Down)").setChecked(SaragramV3Config.isPanicWipeTriggerEnabled()));
        items.add(UItem.asCheck(ID_LAYER2_AES, fa ? "۴۴. رمزگذاری لایه دوم AES-256 بین کاربران ساراگرام" : "44. Layer-2 AES-256 Chat Encryption").setChecked(SaragramV3Config.isLayer2AesChatEnabled()));
        items.add(UItem.asCheck(ID_SANDBOX_BROWSER, fa ? "۴۵. مرورگر ایزوله ضدکوکی و ضدردیابی" : "45. Privacy Sandbox Zero-Cookie Browser").setChecked(SaragramV3Config.isPrivacySandboxBrowserEnabled()));
        items.add(UItem.asCheck(ID_MEDIA_FIREWALL, fa ? "۴۶. فایروال رسانه‌ای دیتای همراه (فقط چت‌های VIP)" : "46. Mobile Data VIP Media Firewall").setChecked(SaragramV3Config.isMediaFirewallEnabled()));
        items.add(UItem.asButton(ID_SGPACK, fa ? "۴۷. خروجی و بازیابی پکیج کامل ظاهر (.sgpack)" : "47. Export / Import Appearance Bundle (.sgpack)"));
        items.add(UItem.asButton(ID_NOBLOCKS_STYLE, fa ? "۴۸. شخصی‌سازی حالت «بدون حباب» تلگرام ۱۳.۵" : "48. No-Blocks Bubble-Free Styling (13.5)"));
        items.add(UItem.asButton(ID_RESOURCE_MONITOR, fa ? "۴۹ و ۵۰. مانیتور زنده رم/باتری + راهنمای ویجت هوم‌اسکرین" : "49 & 50. Live Resource Monitor & Widget"));

        items.add(UItem.asShadow(fa
                ? "تمامی قابلیت‌های نسخه ۳.۰ درون منوی هر گفتگو (سه نقطه بالا -> ابزارهای نسخه ۳) و منوی لمس روی پیام‌ها نیز در دسترس هستند."
                : "All v3.0 tools are also accessible directly inside every chat menu and message context menu."));
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        switch (item.id) {
            case ID_GEMINI_KEY: SaragramA11yV3Engine.showUserGeminiKeyDialog(getParentActivity(), this); return;
            case ID_FREE_CH_TRANSLATE: SaragramV3Config.setFreeChannelAutoTranslateEnabled(!SaragramV3Config.isFreeChannelAutoTranslateEnabled()); break;
            case ID_SLASH_REACTIONS: SaragramV3Config.setSlashReactionSearchEnabled(!SaragramV3Config.isSlashReactionSearchEnabled()); break;
            case ID_MY_CREATED_TOPICS: presentFragment(new SaragramMyCreatedChatsActivity()); return;

            case ID_AI_VISION: SaragramV3Config.setAiVisionEnabled(!SaragramV3Config.isAiVisionEnabled()); break;
            case ID_VOICE_AI_DIGEST: SaragramV3Config.setVoiceAiDigestEnabled(!SaragramV3Config.isVoiceAiDigestEnabled()); break;
            case ID_CONTINUOUS_READER: SaragramV3Config.setContinuousChannelReaderEnabled(!SaragramV3Config.isContinuousChannelReaderEnabled()); break;
            case ID_PER_CHAT_AUDIO: SaragramV3Config.setPerChatAudioProfileEnabled(!SaragramV3Config.isPerChatAudioProfileEnabled()); break;
            case ID_MD_CODE_A11Y: SaragramV3Config.setMarkdownCodeA11yEnabled(!SaragramV3Config.isMarkdownCodeA11yEnabled()); break;
            case ID_HW_KEYBOARD: SaragramV3Config.setHardwareKeyboardShortcutsEnabled(!SaragramV3Config.isHardwareKeyboardShortcutsEnabled()); break;
            case ID_RECEIPT_PARSER: SaragramV3Config.setReceiptParserEnabled(!SaragramV3Config.isReceiptParserEnabled()); break;
            case ID_SPATIAL_CUES: SaragramV3Config.setSpatialAudioCuesEnabled(!SaragramV3Config.isSpatialAudioCuesEnabled()); break;
            case ID_BOT_GRID: SaragramV3Config.setBotGridScannerEnabled(!SaragramV3Config.isBotGridScannerEnabled()); break;
            case ID_DAILY_BRIEFING_RUN: SaragramA11yV3Engine.playDailyAudioBriefing(getParentActivity(), this, currentAccount); return;

            case ID_STEREOLAB_MIC: SaragramV3Config.setStereoLabEngineEnabled(!SaragramV3Config.isStereoLabEngineEnabled()); break;
            case ID_STUDIO_MASTERING: SaragramV3Config.setStudioVoiceMasteringEnabled(!SaragramV3Config.isStudioVoiceMasteringEnabled()); break;
            case ID_AUDIO_TO_VOICE: SaragramV3Config.setAudioToVoiceEnabled(!SaragramV3Config.isAudioToVoiceEnabled()); break;
            case ID_VIDEONOTE_SHAPE: SaragramStudioAudioV3.showVideoNoteShapeAndConvertDialog(getParentActivity(), this, currentAccount, 0L, null); return;
            case ID_VOICE_STITCHER: SaragramV3Config.setVoiceStitcherEnabled(!SaragramV3Config.isVoiceStitcherEnabled()); break;
            case ID_VIDEO_SRT: SaragramV3Config.setVideoSrtSubtitlesEnabled(!SaragramV3Config.isVideoSrtSubtitlesEnabled()); break;
            case ID_PHOTO_CENSOR: SaragramV3Config.setPhotoCensorEditorEnabled(!SaragramV3Config.isPhotoCensorEditorEnabled()); break;
            case ID_TARGET_COMPRESS: SaragramV3Config.setTargetSizeCompressorEnabled(!SaragramV3Config.isTargetSizeCompressorEnabled()); break;
            case ID_PRO_DL_MGR: SaragramStudioAudioV3.showProDownloadManagerDialog(getParentActivity(), this); return;
            case ID_RINGTONE_STUDIO: SaragramV3Config.setRingtoneStudioEnabled(!SaragramV3Config.isRingtoneStudioEnabled()); break;

            case ID_AI_COMPOSER: SaragramV3Config.setAiComposerEnabled(!SaragramV3Config.isAiComposerEnabled()); break;
            case ID_CATCH_ME_UP: SaragramV3Config.setCatchMeUpEnabled(!SaragramV3Config.isCatchMeUpEnabled()); break;
            case ID_LIVE_BILINGUAL: SaragramV3Config.setLiveBilingualEnabled(!SaragramV3Config.isLiveBilingualEnabled()); break;
            case ID_AUTOMATION_RULES: SaragramProductivityV3.showAutomationRulesDialog(getParentActivity(), this); return;
            case ID_INCHAT_TASKS: SaragramV3Config.setInChatTasksEnabled(!SaragramV3Config.isInChatTasksEnabled()); break;
            case ID_CONTACTS_ANALYZER: SaragramProductivityV3.showContactsAnalyzerDialog(getParentActivity(), this, currentAccount); return;
            case ID_SMART_FOLDERS: SaragramProductivityV3.showSmartDynamicFoldersDialog(getParentActivity(), this, currentAccount); return;
            case ID_WORKSPACE_SWITCH: SaragramProductivityV3.showWorkspaceSwitcherDialog(getParentActivity(), this); return;
            case ID_PRO_SEARCH: SaragramV3Config.setProChatSearchEnabled(!SaragramV3Config.isProChatSearchEnabled()); break;
            case ID_KW_AUTORESPONDER: SaragramProductivityV3.showKeywordAutoResponderDialog(getParentActivity(), this); return;

            case ID_RICH_POST: SaragramV3Config.setRichPostBuilderEnabled(!SaragramV3Config.isRichPostBuilderEnabled()); break;
            case ID_SMART_FWD: SaragramV3Config.setSmartAutoForwarderEnabled(!SaragramV3Config.isSmartAutoForwarderEnabled()); break;
            case ID_CH_INSIGHTS: SaragramV3Config.setChannelInsightsEnabled(!SaragramV3Config.isChannelInsightsEnabled()); break;
            case ID_GROUP_MOD: SaragramV3Config.setGroupModHelperEnabled(!SaragramV3Config.isGroupModHelperEnabled()); break;
            case ID_ACCOUNT_TAG: SaragramChannelAdminV3.showAccountColorTagDialog(getParentActivity(), this, currentAccount); return;
            case ID_POLL_TEMPLATES: SaragramChannelAdminV3.showPollTemplatesDialog(getParentActivity(), this, null); return;
            case ID_HTML_ARCHIVE: SaragramV3Config.setOfflineHtmlArchiveEnabled(!SaragramV3Config.isOfflineHtmlArchiveEnabled()); break;
            case ID_GIFT_WATCHLIST: SaragramChannelAdminV3.showGiftWatchlistDialog(getParentActivity(), this); return;
            case ID_SAFE_BROADCAST: SaragramChannelAdminV3.showSafeBroadcastDialog(getParentActivity(), this, currentAccount); return;
            case ID_AUDIT_TIMELINE: SaragramV3Config.setAuditTimelineEnabled(!SaragramV3Config.isAuditTimelineEnabled()); break;

            case ID_CF_DIAG: SaragramPrivacyNetworkV3.showCloudflareNetworkDiagnostics(getParentActivity(), this); return;
            case ID_CARRIER_PROXY: SaragramPrivacyNetworkV3.showCarrierProxyFilterDialog(getParentActivity(), this); return;
            case ID_PANIC_WIPE: SaragramV3Config.setPanicWipeTriggerEnabled(!SaragramV3Config.isPanicWipeTriggerEnabled()); break;
            case ID_LAYER2_AES: SaragramV3Config.setLayer2AesChatEnabled(!SaragramV3Config.isLayer2AesChatEnabled()); break;
            case ID_SANDBOX_BROWSER: SaragramV3Config.setPrivacySandboxBrowserEnabled(!SaragramV3Config.isPrivacySandboxBrowserEnabled()); break;
            case ID_MEDIA_FIREWALL: SaragramV3Config.setMediaFirewallEnabled(!SaragramV3Config.isMediaFirewallEnabled()); break;
            case ID_SGPACK: SaragramPrivacyNetworkV3.showSgPackDialog(getParentActivity(), this); return;
            case ID_NOBLOCKS_STYLE: SaragramPrivacyNetworkV3.showNoBlocksStyleDialog(getParentActivity(), this); return;
            case ID_RESOURCE_MONITOR: SaragramPrivacyNetworkV3.showResourceMonitorDialog(getParentActivity(), this); return;
            default: return;
        }
        getNotificationCenter().postNotificationName(NotificationCenter.updateInterfaces, 0);
        refresh();
    }
}

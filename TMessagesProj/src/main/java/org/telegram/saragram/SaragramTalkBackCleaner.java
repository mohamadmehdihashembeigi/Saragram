package org.telegram.saragram;

import android.text.TextUtils;

import java.util.regex.Pattern;

/**
 * Cleans repetitive decorative symbols and consecutive repeated emojis before TalkBack reads messages.
 */
public final class SaragramTalkBackCleaner {

    private static final Pattern DECORATIVE_RUNS = Pattern.compile("[═─━┄┈•·★☆✦✧❖◆◇■□▪▫●○▬▭~_*=\\-+#|]{3,}");
    private static final Pattern REPEATED_PUNCT = Pattern.compile("([!؟?.,،]){3,}");
    private static final Pattern REPEATED_SPACES = Pattern.compile("[ \\t]{2,}");

    private SaragramTalkBackCleaner() {
    }

    public static CharSequence cleanForSpeech(CharSequence raw) {
        if (TextUtils.isEmpty(raw) || !SaragramConfig.isTalkBackNoiseCleaner()) {
            return raw;
        }
        String s = raw.toString();
        s = DECORATIVE_RUNS.matcher(s).replaceAll(" ");
        s = REPEATED_PUNCT.matcher(s).replaceAll("$1");
        s = collapseRepeatedEmojis(s);
        s = s.replace('\u064A', '\u06CC').replace('\u0643', '\u06A9');
        s = REPEATED_SPACES.matcher(s).replaceAll(" ").trim();
        return s.isEmpty() ? raw : s;
    }

    private static String collapseRepeatedEmojis(String input) {
        StringBuilder sb = new StringBuilder(input.length());
        int prevCp = -1;
        int emojiStreak = 0;
        int i = 0;
        int len = input.length();
        while (i < len) {
            int cp = input.codePointAt(i);
            int charCount = Character.charCount(cp);
            if (isEmojiLike(cp)) {
                if (cp == prevCp || emojiStreak >= 2) {
                    emojiStreak++;
                    i += charCount;
                    continue;
                }
                emojiStreak++;
                prevCp = cp;
            } else if (cp != 0xFE0F && cp != 0x200D) {
                emojiStreak = 0;
                prevCp = -1;
            }
            sb.appendCodePoint(cp);
            i += charCount;
        }
        return sb.toString();
    }

    private static boolean isEmojiLike(int cp) {
        return (cp >= 0x1F300 && cp <= 0x1FAFF)
                || (cp >= 0x2600 && cp <= 0x27BF)
                || (cp >= 0x1F1E6 && cp <= 0x1F1FF);
    }
}

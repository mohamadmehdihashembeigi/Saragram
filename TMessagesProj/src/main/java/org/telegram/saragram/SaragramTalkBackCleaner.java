package org.telegram.saragram;

import android.net.Uri;
import android.text.TextUtils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Cleans repetitive decorative symbols, repeated emojis, long URLs, and hashtag walls before
 * screen readers (TalkBack / Jieshuo) read messages.
 */
public final class SaragramTalkBackCleaner {

    private static final Pattern DECORATIVE_RUNS = Pattern.compile("[═─━┄┈•·★☆✦✧❖◆◇■□▪▫●○▬▭~_*=\\-+#|]{3,}");
    private static final Pattern REPEATED_PUNCT = Pattern.compile("([!؟?.,،]){3,}");
    private static final Pattern REPEATED_SPACES = Pattern.compile("[ \\t]{2,}");
    private static final Pattern URL_PATTERN = Pattern.compile("https?://[^\\s]+", Pattern.CASE_INSENSITIVE);
    private static final Pattern HASHTAG_WALL_PATTERN = Pattern.compile("((?:#[\\p{L}\\p{N}_]+\\s*){4,})");

    private SaragramTalkBackCleaner() {
    }

    public static CharSequence cleanForSpeech(CharSequence raw) {
        if (TextUtils.isEmpty(raw)) {
            return raw;
        }
        boolean cleanNoise = SaragramConfig.isTalkBackNoiseCleaner();
        boolean summarize = SaragramConfig.isA11ySummarizeLinksHashtags();
        if (!cleanNoise && !summarize) {
            return raw;
        }
        String s = raw.toString();
        if (summarize) {
            s = summarizeLinksAndHashtags(s);
        }
        if (cleanNoise) {
            s = DECORATIVE_RUNS.matcher(s).replaceAll(" ");
            s = REPEATED_PUNCT.matcher(s).replaceAll("$1");
            s = collapseRepeatedEmojis(s);
            s = s.replace('\u064A', '\u06CC').replace('\u0643', '\u06A9');
        }
        s = REPEATED_SPACES.matcher(s).replaceAll(" ").trim();
        return s.isEmpty() ? raw : s;
    }

    public static String summarizeLinksAndHashtags(String input) {
        if (TextUtils.isEmpty(input)) return input;
        boolean fa = SaragramStrings.isPersian();
        String s = input;

        // Replace long URLs (> 32 chars) with clean readable host name
        Matcher um = URL_PATTERN.matcher(s);
        StringBuffer urlSb = new StringBuffer();
        while (um.find()) {
            String fullUrl = um.group();
            if (fullUrl.length() > 32) {
                String host = "";
                try {
                    Uri u = Uri.parse(fullUrl);
                    host = u.getHost() != null ? u.getHost().replaceFirst("^www\\.", "") : "";
                } catch (Throwable ignore) {
                }
                String repl = !host.isEmpty()
                        ? (fa ? (" لینک " + host + " ") : (" link " + host + " "))
                        : (fa ? " لینک وب " : " web link ");
                um.appendReplacement(urlSb, Matcher.quoteReplacement(repl));
            } else {
                um.appendReplacement(urlSb, Matcher.quoteReplacement(fullUrl));
            }
        }
        um.appendTail(urlSb);
        s = urlSb.toString();

        // Collapse walls of 4+ consecutive hashtags into the first 2 + count
        Matcher hm = HASHTAG_WALL_PATTERN.matcher(s);
        StringBuffer hashSb = new StringBuffer();
        while (hm.find()) {
            String wall = hm.group(1).trim();
            String[] tags = wall.split("\\s+");
            if (tags.length >= 4) {
                int extra = tags.length - 2;
                String repl = tags[0] + " " + tags[1]
                        + (fa ? (" و " + extra + " هشتگ دیگر ") : (" and " + extra + " more hashtags "));
                hm.appendReplacement(hashSb, Matcher.quoteReplacement(repl));
            } else {
                hm.appendReplacement(hashSb, Matcher.quoteReplacement(wall));
            }
        }
        hm.appendTail(hashSb);
        return hashSb.toString();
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

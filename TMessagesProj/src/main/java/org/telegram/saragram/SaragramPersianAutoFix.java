package org.telegram.saragram;

import android.text.TextUtils;

import java.util.regex.Pattern;

/**
 * Normalizes Persian typography on send: replaces Arabic yeh/kaf, inserts ZWNJ for
 * common Persian prefixes/suffixes (می‌, نمی‌, ‌ها, ‌های, ‌ترین), and cleans redundant spaces.
 */
public final class SaragramPersianAutoFix {

    private static final Pattern PREFIX_MI = Pattern.compile("(?<=^|[\\s(\\[«\"'])(ن?می)[ \\t]+([آ-ی]{2,})");
    private static final Pattern SUFFIX_HA = Pattern.compile("([آ-ی]{2,})[ \\t]+(ها(?:ی(?:ی|ش|ت|م|شان|تان|مان)?)?)(?=$|[\\s.,،؛:!?؟)\\]»\"'])");
    private static final Pattern SUFFIX_TAR = Pattern.compile("([آ-ی]{2,})[ \\t]+(تر(?:ین)?)(?=$|[\\s.,،؛:!?؟)\\]»\"'])");
    private static final Pattern SPACE_BEFORE_PUNCT = Pattern.compile("[ \\t]+([.,،؛:!?؟])");
    private static final Pattern MULTI_SPACE = Pattern.compile("[ \\t]{2,}");

    private SaragramPersianAutoFix() {
    }

    public static String normalize(String input) {
        if (TextUtils.isEmpty(input)) {
            return input;
        }
        // Preserve URLs/commands untouched
        if (input.startsWith("/") || input.contains("http://") || input.contains("https://")) {
            return input.replace('\u064A', '\u06CC').replace('\u0643', '\u06A9');
        }
        String s = input
                .replace('\u064A', '\u06CC')
                .replace('\u0643', '\u06A9')
                .replace('\u0649', '\u06CC')
                .replace('\u06C0', '\u0647');
        s = PREFIX_MI.matcher(s).replaceAll("$1\u200C$2");
        s = SUFFIX_HA.matcher(s).replaceAll("$1\u200C$2");
        s = SUFFIX_TAR.matcher(s).replaceAll("$1\u200C$2");
        s = SPACE_BEFORE_PUNCT.matcher(s).replaceAll("$1");
        s = MULTI_SPACE.matcher(s).replaceAll(" ");
        return s;
    }
}

package org.telegram.saragram;

import android.net.Uri;
import android.text.TextUtils;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public final class SaragramLinkCleaner {

    private static final Set<String> TRACKING_PARAMS = new HashSet<>(Arrays.asList(
            "fbclid", "gclid", "dclid", "gbraid", "wbraid", "msclkid", "yclid", "twclid", "ttclid",
            "igsh", "igshid", "si", "s", "t",
            "mc_cid", "mc_eid", "mkt_tok", "spm",
            "ref_src", "ref_url", "feature", "app",
            "_hsenc", "_hsmi", "hsctatracking", "vero_id", "oly_anon_id", "oly_enc_id"
    ));

    private SaragramLinkCleaner() {
    }

    public static Uri clean(Uri uri) {
        if (uri == null || !uri.isHierarchical()) {
            return uri;
        }
        String scheme = uri.getScheme();
        if (scheme == null) {
            return uri;
        }
        String lowerScheme = scheme.toLowerCase(Locale.US);
        if (!"http".equals(lowerScheme) && !"https".equals(lowerScheme)) {
            return uri;
        }
        String query = uri.getEncodedQuery();
        if (TextUtils.isEmpty(query)) {
            return uri;
        }

        String host = uri.getHost() != null ? uri.getHost().toLowerCase(Locale.US) : "";
        boolean isYoutube = host.endsWith("youtube.com") || host.equals("youtu.be");
        boolean isTwitter = host.endsWith("twitter.com") || host.endsWith("x.com");

        Set<String> names = uri.getQueryParameterNames();
        if (names == null || names.isEmpty()) {
            return uri;
        }

        boolean removedAny = false;
        Uri.Builder builder = uri.buildUpon().clearQuery();
        for (String name : names) {
            if (shouldStripParam(name, isYoutube, isTwitter)) {
                removedAny = true;
                continue;
            }
            for (String value : uri.getQueryParameters(name)) {
                builder.appendQueryParameter(name, value);
            }
        }
        return removedAny ? builder.build() : uri;
    }

    private static boolean shouldStripParam(String name, boolean isYoutube, boolean isTwitter) {
        if (TextUtils.isEmpty(name)) {
            return false;
        }
        String lower = name.toLowerCase(Locale.US);
        if (lower.startsWith("utm_") || lower.startsWith("ga_")) {
            return true;
        }
        // Keep timestamp "t" on YouTube links (e.g. youtu.be/abc?t=45) and generic "s" search params outside X/Twitter.
        if ("t".equals(lower)) {
            return isTwitter;
        }
        if ("s".equals(lower)) {
            return isTwitter;
        }
        if ("feature".equals(lower)) {
            return isYoutube;
        }
        if ("app".equals(lower)) {
            return isYoutube;
        }
        return TRACKING_PARAMS.contains(lower);
    }
}

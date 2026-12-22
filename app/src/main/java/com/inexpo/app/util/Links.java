package com.inexpo.app.util;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;

/** The GitHub pages InExpo points to. Plain Java, so the addresses can be unit tested. */
public final class Links {
    private Links() { }

    public static final String OWNER = "ideagrapher";
    public static final String PROFILE = "https://github.com/" + OWNER;
    public static final String REPO = PROFILE + "/InExpo";
    public static final String RELEASES = REPO + "/releases";
    public static final String ISSUES = REPO + "/issues";
    public static final String QA = REPO + "/discussions/categories/q-a";
    public static final String REVIEWS = REPO + "/discussions/categories/reviews";
    public static final String FEATURE = REPO + "/issues/new?template=feature.yml&labels=enhancement";
    public static final String SHARE_TEXT = "InExpo - Smart Expense Tracking. Better Financial Control.\n" + REPO;

    /** New bug report with the app and Android version filled in. Nothing personal is added. */
    public static String bug(String appVersion, String android) {
        return REPO + "/issues/new?template=bug.yml&labels=bug&version=" + enc(appVersion) + "&android=" + enc(android);
    }

    private static String enc(String s) {
        try {
            return URLEncoder.encode(s == null ? "" : s, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            return "";
        }
    }
}

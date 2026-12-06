package com.example.islandhub;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Extracts only explicit arrival estimates; never starts a countdown or guesses a value. */
final class ActivitySummary {
    private static final Pattern ARRIVAL_MINUTES = Pattern.compile("(?i)\\b(?:arriv(?:e|es|ing|al)?|deliver(?:y|ed|ing)?|eta|due)\\b[^\\n\\r]{0,28}?\\b([0-9]{1,3})\\s*(?:min(?:ute)?s?)\\b");
    private static final Pattern MINUTES_AWAY = Pattern.compile("(?i)\\b([0-9]{1,3})\\s*(?:min(?:ute)?s?)\\s*(?:away|until arrival)\\b");
    static String compact(String text, boolean hidden) {
        if (hidden || text == null) return "Update";
        Matcher m = ARRIVAL_MINUTES.matcher(text);
        if (!m.find()) { m = MINUTES_AWAY.matcher(text); if (!m.find()) return "Update"; }
        return m.group(1) + " min";
    }
    static String navigation(String title, String content, boolean hidden) {
        if (hidden) return "Update";
        String t = title == null ? "" : title.trim();
        String c = content == null ? "" : content.trim();
        if (t.isEmpty() || t.equalsIgnoreCase("Maps") || t.equalsIgnoreCase("Google Maps") || t.equalsIgnoreCase("Navigation")) return c.isEmpty() ? "Update" : c;
        return t;
    }
    private ActivitySummary() {}
}

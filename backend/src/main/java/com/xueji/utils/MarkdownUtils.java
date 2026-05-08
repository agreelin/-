package com.xueji.utils;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MarkdownUtils {

    private static final Pattern WIKI_LINK_PATTERN = Pattern.compile("\\[\\[([^\\[\\]|]+)(?:\\|[^\\[\\]]+)?\\]\\]");

    private MarkdownUtils() {
    }

    public static List<String> extractWikiLinks(String content) {
        List<String> results = new ArrayList<>();
        if (content == null || content.isBlank()) {
            return results;
        }
        Matcher matcher = WIKI_LINK_PATTERN.matcher(content);
        while (matcher.find()) {
            String title = matcher.group(1);
            if (title != null && !title.isBlank()) {
                results.add(title.trim());
            }
        }
        return results;
    }

    public static String extractPlainText(String markdown) {
        if (markdown == null) {
            return "";
        }
        String plain = markdown;
        plain = plain.replaceAll("```[\\s\\S]*?```", " ");
        plain = plain.replaceAll("`[^`]*`", " ");
        plain = plain.replaceAll("!\\[[^\\]]*\\]\\([^)]*\\)", " ");
        plain = plain.replaceAll("\\[([^\\]]+)\\]\\([^)]*\\)", "$1");
        plain = plain.replaceAll("\\[\\[([^\\[\\]|]+)(?:\\|[^\\[\\]]+)?\\]\\]", "$1");
        plain = plain.replaceAll("[#>*_~\\-]", " ");
        plain = plain.replaceAll("\\n+", " ");
        return plain.replaceAll("\\s+", " ").trim();
    }

    public static String generateSummary(String content, int maxLength) {
        String plain = extractPlainText(content);
        if (plain.length() <= maxLength) {
            return plain;
        }
        return plain.substring(0, maxLength);
    }

    public static int countWords(String content) {
        String plain = extractPlainText(content);
        if (plain.isBlank()) {
            return 0;
        }
        return plain.replaceAll("\\s+", "").length();
    }
}

package com.Houndacivic.fieldcraft;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
public class ArticleAnalyzer {
    private static final int WORDS_PER_MINUTE = 200;

    private ArticleAnalyzer() {
        //Prevent Instantiation
    }

    public static int estimateReadingTime(String text){
        if (text == null) {
            return 0;
        }

        String trimmed = text.trim();
        if (trimmed.isEmpty()) {
            return 0;
        }

        String[] parts = trimmed.split("\\s+");
        int wordCount = parts.length;
        int minutes = wordCount / WORDS_PER_MINUTE;
        if (minutes == 0 && wordCount > 0) {
            minutes = 1;
        }
        return minutes;
    }

    public static String buildSummary(String text, int maxChars) {
        if (text == null) {
            return "";
        }

        if (maxChars <= 0) {
            return "";
        }

        String trimmed = text.trim();
        if (trimmed.length() <= maxChars) {
            return trimmed;
        }

        int cut = maxChars;

        if (cut < trimmed.length()) {
            while (cut > 0 && !Character.isWhitespace(trimmed.charAt(cut - 1))) {
                cut = cut - 1;
            }
        }

        if (cut <= 0) {
            cut = maxChars;
        }

        String result = trimmed.substring(0, cut);
        return result + "...";
    }

    public static List<String> suggestTagsFromText(String text, int maxTags) {
        List<String> empty = new ArrayList<>();

        if (text == null) {
            return empty;
        }

        String lower = text.toLowerCase();

        String[] parts = lower.split("[^a-z0-9]+");

        HashMap<String, Integer> counts = new HashMap<>();

        for (String part : parts) {
            if (part == null) {
                continue;
            }

            String token = part.trim();
            if (token.isEmpty()) {
                continue;
            }

            if (isCommonStopWord(token)) {
                continue;
            }

            Integer existing = counts.get(token);
            if (existing == null) {
                counts.put(token, 1);
            } else {
                counts.put(token, existing + 1);
            }
        }

        List<HashMap.Entry<String, Integer>> list =
                new ArrayList<>(counts.entrySet());

        Collections.sort(list, new Comparator<HashMap.Entry<String, Integer>>() {
            @Override
            public int compare(HashMap.Entry<String, Integer> a,
                               HashMap.Entry<String, Integer> b) {
                int diff = b.getValue() - a.getValue();
                if (diff != 0) {
                    return diff;
                }
                return a.getKey().compareTo(b.getKey());
            }
        });

        List<String> result = new ArrayList<>();

        int limit = maxTags;
        if (limit <= 0) {
            limit = 5;
        }

        for (int i = 0; i < list.size() && i < limit; i = i + 1) {
            result.add(list.get(i).getKey());
        }

        return result;
    }

    private static boolean isCommonStopWord(String word) {
        if (word.length() <= 1) {
            return true;
        }

        String[] stops = new String[] {
                "the", "and", "a", "an", "to", "of", "in", "on", "for", "with",
                "is", "it", "that", "this", "as", "by", "at", "from", "or",
                "be", "are", "was", "were", "not", "but", "so", "if", "then",
                "about", "into", "up", "down", "out", "over", "under", "again",
                "once", "here", "there", "when", "where", "why", "how"
        };

        for (int i = 0; i < stops.length; i = i + 1) {
            if (stops[i].equals(word)) {
                return true;
            }
        }

        return false;
    }
}
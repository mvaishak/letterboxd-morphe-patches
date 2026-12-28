package app.template.extension.reviews;

import java.text.BreakIterator;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Local length heuristics; these do not attempt to classify a review's quality. */
public final class ReviewFilterRules {
    private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}]+(?:['’\\-][\\p{L}\\p{N}]+)*");

    private ReviewFilterRules() {}

    public static int words(String text) {
        if (text == null) return 0;
        Matcher matcher = WORD.matcher(text);
        int count = 0;
        while (matcher.find()) count++;
        return count;
    }

    public static int sentences(String text) {
        if (text == null || text.isEmpty()) return 0;
        BreakIterator iterator = BreakIterator.getSentenceInstance(Locale.ROOT);
        iterator.setText(text);
        int count = 0;
        int start = iterator.first();
        for (int end = iterator.next(); end != BreakIterator.DONE; start = end, end = iterator.next()) {
            if (WORD.matcher(text.substring(start, end)).find()) count++;
        }
        return count;
    }

    public static boolean keep(String text, boolean truncated, String mode, int minWords, int minSentences) {
        // Missing and shortened source text cannot establish the full review's length.
        if (text == null || truncated) return true;
        if ("sentences".equals(mode)) return sentences(text) >= minSentences;
        if ("both".equals(mode)) return words(text) >= minWords && sentences(text) >= minSentences;
        return words(text) >= minWords;
    }

    public static int threshold(String stored, int fallback, int maximum) {
        try {
            int value = Integer.parseInt(stored);
            return value >= 1 && value <= maximum ? value : fallback;
        } catch (RuntimeException ignored) { return fallback; }
    }
}

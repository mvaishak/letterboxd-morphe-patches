package app.template.extension.reviews;

import java.util.Objects;
import java.util.WeakHashMap;
import java.util.function.Function;

/** Counts live no longer than their source review; normalized HTML is never retained. */
final class ReviewMetrics {
    private final WeakHashMap<Object, Counts> counts = new WeakHashMap<>();

    boolean keep(Object review, String raw, boolean truncated, String mode,
                 int words, int sentences, Function<String, String> normalize) {
        if (raw == null || truncated) return true;
        Counts value = counts.get(review);
        if (value == null || !Objects.equals(value.raw.get(), raw)) {
            if (value == null && counts.size() >= 2048)
                counts.remove(counts.keySet().iterator().next());
            value = new Counts(raw);
            counts.put(review, value);
        }
        String plain = null;
        if (!"sentences".equals(mode)) {
            if (value.words < 0) {
                plain = normalize.apply(raw);
                value.words = ReviewFilterRules.words(plain);
            }
            if (value.words < words) return false; // Preserve Both mode\u2019s original short circuit.
        }
        if ("sentences".equals(mode) || "both".equals(mode)) {
            if (value.sentences < 0) {
                if (plain == null) plain = normalize.apply(raw);
                value.sentences = ReviewFilterRules.sentences(plain);
            }
            return value.sentences >= sentences;
        }
        return true;
    }

    private static final class Counts {
        final java.lang.ref.WeakReference<String> raw;
        int words = -1, sentences = -1;
        Counts(String raw) { this.raw = new java.lang.ref.WeakReference<>(raw); }
    }
}

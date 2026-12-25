package app.template.extension.reviews;

import java.util.List;
import java.util.Objects;

/** Reuse only within one synchronous native observer call; API review models are immutable. */
final class ReviewSnapshot {
    final List<?> filtered;
    private final Object[] rows;
    private final String mode;
    private final int words, sentences;

    ReviewSnapshot(List<?> source, List<?> filtered, String mode, int words, int sentences) {
        rows = source.toArray();
        this.filtered = filtered;
        this.mode = mode;
        this.words = words;
        this.sentences = sentences;
    }

    boolean matches(List<?> source, String mode, int words, int sentences) {
        if (rows.length != source.size() || !Objects.equals(this.mode, mode)
                || this.words != words || this.sentences != sentences) return false;
        int i = 0;
        for (Object row : source) if (rows[i++] != row) return false;
        return true;
    }
}

package app.template.extension.reviews;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

public final class ReviewCacheTest {
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
    private static class Parent { private String value() { return "parent"; } }
    private static class Child extends Parent { }
    private static class Other { private String value() { return "other"; } }

    public static void main(String[] args) throws Exception {
        ReviewMetrics cache = new ReviewMetrics();
        AtomicInteger parses = new AtomicInteger();
        Function<String, String> normalize = text -> { parses.incrementAndGet(); return text; };
        Object review = new Object();
        check(cache.keep(review, "One. Two. Three.", false, "words", 3, 3, normalize), "inclusive boundary");
        check(!cache.keep(review, "One. Two. Three.", false, "words", 4, 3, normalize), "criteria update");
        check(parses.get() == 1, "threshold changes reuse word count");
        check(cache.keep(review, "One. Two. Three.", false, "both", 3, 3, normalize), "lazy sentences");
        check(parses.get() == 2, "compute missing metric once");
        check(!cache.keep(review, "Short", false, "both", 3, 3, normalize), "edited text invalidates counts");
        int before = parses.get();
        check(cache.keep(review, "short", true, "both", 50, 3, normalize), "truncated text stays");
        check(cache.keep(review, null, false, "words", 50, 3, normalize), "unknown text stays");
        check(parses.get() == before, "unknown/truncated content is not parsed");
        Object a = new Object(), b = new Object();
        List<Object> source = new ArrayList<>(Arrays.asList(a, b));
        List<Object> kept = Collections.singletonList(b);
        ReviewSnapshot snapshot = new ReviewSnapshot(source, kept, "words", 50, 3);
        check(snapshot.matches(source, "words", 50, 3), "snapshot reuse");
        check(!snapshot.matches(source, "sentences", 50, 3), "mode invalidation");
        check(!snapshot.matches(source, "words", 51, 3), "threshold invalidation");
        Collections.reverse(source);
        check(!snapshot.matches(source, "words", 50, 3), "reorder invalidation");
        source.set(0, new Object());
        check(!snapshot.matches(source, "words", 50, 3), "same-size replacement invalidation");
        source.add(a);
        check(!snapshot.matches(source, "words", 50, 3), "pagination invalidation");
        check("parent".equals(ReviewMethods.call(new Child(), "value")), "inherited private method");
        check("other".equals(ReviewMethods.call(new Other(), "value")), "class-specific method");
        check(ReviewMethods.call(null, "value") == null, "null fail-open");
        for (int i = 0; i < 2; i++) {
            try { ReviewMethods.call(new Child(), "missing"); throw new AssertionError("missing method"); }
            catch (NoSuchMethodException expected) { }
        }
        List<Object> live = new ArrayList<>();
        for (int i = 0; i < 2500; i++) {
            Object owner = new Object(); live.add(owner);
            String text = i % 2 == 0 ? "One. Two. Three." : "A long unpunctuated paragraph with several words";
            for (String method : Arrays.asList("words", "sentences", "both", "unknown")) {
                boolean expected = ReviewFilterRules.keep(text, false, method, 5, 3);
                check(cache.keep(owner, text, false, method, 5, 3, Function.identity()) == expected,
                        "cached and uncached rules agree across modes and eviction");
            }
        }
        java.lang.reflect.Field stored = ReviewMetrics.class.getDeclaredField("counts");
        stored.setAccessible(true);
        check(((Map<?, ?>) stored.get(cache)).size() <= 2048, "live-review cache stays bounded");
        System.out.println("Review memoization/invalidation/reflection checks passed");
    }
}

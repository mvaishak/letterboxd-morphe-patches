package app.template.extension.reviews;

public final class ReviewFilterRulesTest {
    private static void check(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
    }

    public static void main(String[] args) {
        check(ReviewFilterRules.words("  café\ncan't well-made 42 🙂  ") == 4, "Unicode, apostrophes, hyphens and emoji");
        check(ReviewFilterRules.words("... 🙂 !") == 0, "Punctuation is not words");
        check(ReviewFilterRules.sentences("A quiet opening. A tense middle! A gentle ending?") == 3, "Three sentences");
        check(ReviewFilterRules.sentences("... !!! 🙂") == 0, "Punctuation is not sentences");
        check(ReviewFilterRules.sentences("One unpunctuated paragraph") == 1, "Unpunctuated paragraph");
        String fifty = String.join(" ", java.util.Collections.nCopies(50, "word"));
        check(ReviewFilterRules.keep(fifty, false, "words", 50, 3), "Inclusive word boundary");
        check(!ReviewFilterRules.keep(fifty, false, "words", 51, 3), "Below word boundary");
        check(ReviewFilterRules.keep("One. Two! Three?", false, "sentences", 50, 3), "Sentence-only ignores words");
        check(!ReviewFilterRules.keep(fifty, false, "both", 50, 3), "Both requires sentences too");
        check(!ReviewFilterRules.keep("One. Two! Three?", false, "both", 50, 3), "Both requires words too");
        check(ReviewFilterRules.keep(fifty + ". Two. Three.", false, "both", 50, 3), "Both criteria met");
        check(ReviewFilterRules.keep("short", true, "both", 50, 3), "Truncated content stays visible");
        check(ReviewFilterRules.keep(null, false, "both", 50, 3), "Unavailable content stays visible");
        check(!ReviewFilterRules.keep("", false, "words", 50, 3), "Known empty content is short");
        check(ReviewFilterRules.threshold("0", 50, 10000) == 50, "Invalid imported threshold");
        check(ReviewFilterRules.threshold("2147483648", 50, 10000) == 50, "Overflow imported threshold");
        check(ReviewFilterRules.threshold("10000", 50, 10000) == 10000, "Maximum valid threshold");
        ReviewPageBudget budget = new ReviewPageBudget();
        for (int page = 0; page < 5; page++) {
            check(budget.canRequest(), "Five additional pages allowed");
            budget.requested();
            budget.observe((page + 1) * 20, 0);
            budget.observe((page + 1) * 20, 0); // loading row removed, review count unchanged
        }
        check(!budget.canRequest(), "Loading row removal does not reset limit");
        budget.observe(0, 0);
        check(budget.canRequest(), "Native reload resets budget");
        for (int i = 0; i < 5; i++) budget.requested();
        budget.reset();
        check(budget.canRequest(), "Explicit Load more or criteria change resets budget");
        budget.observe(20, 10);
        check(!budget.needsMore(), "Enough matches fill the first screen");
        budget.observe(40, 10);
        check(budget.needsMore(), "A later page with no matches also gets a top-up");
        for (int i = 0; i < 5; i++) budget.requested();
        check(!budget.canRequest(), "Later-page top-up is bounded too");
        budget.observe(60, 11);
        check(budget.canRequest() && !budget.needsMore(), "New matches end the empty-page streak");
        System.out.println("Review filter rules and pagination budget passed");
    }
}

package app.template.extension.reviews;

/** Bounds consecutive top-up requests, including filtered pages after the initial screen. */
final class ReviewPageBudget {
    private int requests;
    private int reviews;
    private int visible;
    private boolean pageWithoutMatches;

    void observe(int count, int matches) {
        if (count < reviews || matches > visible) reset();
        if (count != reviews) pageWithoutMatches = count > reviews && matches == visible;
        reviews = count;
        visible = matches;
    }
    boolean needsMore() { return visible < 5 || pageWithoutMatches; }
    boolean canRequest() { return requests < 5; }
    void requested() { requests++; }
    void reset() { requests = 0; pageWithoutMatches = false; }
}

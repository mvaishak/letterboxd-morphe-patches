package app.template.extension.reviews;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.text.Html;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import androidx.fragment.app.Fragment;
import app.template.extension.settings.Prefs;
import java.lang.ref.WeakReference;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleEventObserver;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Filters only UI snapshots. The native loader retains its items, cursor and retry state. */
public final class ReviewFilter {
    public static final String ENABLED = "detailed_reviews_enabled";
    public static final String MODE = "detailed_reviews_mode";
    public static final String WORDS = "detailed_reviews_words";
    public static final String SENTENCES = "detailed_reviews_sentences";
    private static final Map<Fragment, Session> sessions = new WeakHashMap<>();
    private static final Handler main = new Handler(Looper.getMainLooper());
    private static boolean available;

    private ReviewFilter() {}
    public static void enable() { available = true; }
    public static boolean available() { return available; }
    public static boolean enabled() { return Prefs.getBoolean(ENABLED, false); }
    public static int minWords() { return ReviewFilterRules.threshold(Prefs.getString(WORDS, "50"), 50, 10000); }
    public static int minSentences() { return ReviewFilterRules.threshold(Prefs.getString(SENTENCES, "3"), 3, 100); }

    private static Session session(Fragment fragment) {
        Session result = sessions.get(fragment);
        if (result == null) {
            result = new Session(fragment);
            sessions.put(fragment, result);
        }
        return result;
    }

    /** Called at the start of the host's event observer, before any casts or binds. */
    public static void event(Fragment fragment, Object event) {
        Session state = session(fragment);
        state.event = event;
        state.snapshot = null;
        state.error = event != null && event.getClass().getSimpleName().equals("ListLoaderError");
    }

    /** Called for each event snapshot, including the host empty-state check. */
    public static List<?> filter(Fragment fragment, List<?> source) {
        if (source == null) return null;
        Session state = session(fragment);
        if (!enabled()) {
            state.snapshot = null;
            state.hidden = state.visible = 0;
            state.budget.reset();
            queueUpdate(state);
            return source; // No reflection, HTML conversion, counting, or result allocation when Off.
        }
        String mode = Prefs.getString(MODE, "words");
        int words = minWords(), sentences = minSentences();
        if (state.snapshot != null && state.snapshot.matches(source, mode, words, sentences))
            return state.snapshot.filtered;
        List<Object> result = new ArrayList<>(source.size());
        int reviews = 0, hidden = 0;
        for (Object row : source) {
            boolean keep = true;
            try {
                if (row != null && row.getClass().getSimpleName().equals("ModelItemValue")) {
                    Object review = call(call(row, "getValue"), "getReview");
                    if (review != null) {
                        reviews++;
                        Object text = call(review, "getText");
                        keep = state.metrics.keep(review, text instanceof String ? (String) text : null,
                                Boolean.TRUE.equals(call(review, "getTruncated")), mode, words, sentences,
                                raw -> Html.fromHtml(raw, Html.FROM_HTML_MODE_LEGACY).toString());
                    }
                }
            } catch (Exception ignored) { /* Unknown row/model shapes remain visible. */ }
            if (keep) result.add(row); else hidden++;
        }
        state.budget.observe(reviews, reviews - hidden);
        state.hidden = hidden;
        state.visible = reviews - hidden;
        state.snapshot = new ReviewSnapshot(source, result, mode, words, sentences);
        queueUpdate(state);
        return result;
    }

    private static void queueUpdate(Session state) {
        if (state.queued) return;
        state.queued = true;
        main.post(() -> { state.queued = false; state.update(); });
    }

    public static void screen(Fragment fragment, View root) {
        try {
            Prefs.load(root.getContext());
            Session state = session(fragment);
            if (state.root.get() == root) return;
            state.root = new WeakReference<>(root);
            fragment.getViewLifecycleOwner().getLifecycle().addObserver((LifecycleEventObserver) (owner, event) -> {
                if (event == Lifecycle.Event.ON_RESUME) main.post(state::update);
                if (event == Lifecycle.Event.ON_DESTROY) {
                    state.root.clear();
                    state.more.clear();
                }
            });
            Context context = root.getContext();
            LinearLayout controls = new LinearLayout(context);
            controls.setOrientation(LinearLayout.VERTICAL);
            controls.setId(View.generateViewId());
            Button more = button(context);
            controls.addView(more, new LinearLayout.LayoutParams(-1, -2));
            more.setText("Load more reviews");
            more.setVisibility(View.GONE);
            more.setOnClickListener(v -> {
                state.budget.reset();
                state.error = false;
                state.requestNext();
            });
            int id = context.getResources().getIdentifier("list_view", "id", context.getPackageName());
            View list = root.findViewById(id);
            if (list == null || !(list.getParent() instanceof ViewGroup)) return;
            ViewGroup parent = (ViewGroup) list.getParent();
            if (parent instanceof LinearLayout && ((LinearLayout) parent).getOrientation() == LinearLayout.VERTICAL) {
                parent.addView(controls, parent.indexOfChild(list), new LinearLayout.LayoutParams(-1, -2));
            } else {
                Class<?> type = Class.forName("androidx.constraintlayout.widget.ConstraintLayout$LayoutParams");
                ViewGroup.LayoutParams listParams = list.getLayoutParams();
                if (!type.isInstance(listParams)) return;
                ViewGroup.LayoutParams params = (ViewGroup.LayoutParams) type.getConstructor(int.class, int.class).newInstance(0, -2);
                // Follow any existing translation control rather than overlap it.
                type.getField("topToTop").setInt(params, type.getField("topToTop").getInt(listParams));
                type.getField("topToBottom").setInt(params, type.getField("topToBottom").getInt(listParams));
                type.getField("startToStart").setInt(params, 0);
                type.getField("endToEnd").setInt(params, 0);
                parent.addView(controls, params);
                type.getField("topToTop").setInt(listParams, -1);
                type.getField("topToBottom").setInt(listParams, controls.getId());
                list.setLayoutParams(listParams);
            }
            state.more = new WeakReference<>(more);
            state.update();
        } catch (Exception ignored) { /* Settings entry remains available on unsupported layouts. */ }
    }

/** Add a stock text/chevron row only to the native filters for review requests. */
    public static void filters(Fragment fragment, View root) {
        root.post(() -> {
            if (fragment.isAdded() && fragment.getView() == root) attachFilters(fragment, root);
        });
    }

    private static void attachFilters(Fragment fragment, View root) {
        try {
            Object request = call(call(fragment, "getViewModel"), "getRequest");
            if (request == null || !request.getClass().getSimpleName().equals("LogEntriesRequestBuilder")
                    || !"Yes".equals(String.valueOf(call(request, "getHasReview")))) return;
            Context context = root.getContext();
            int listId = context.getResources().getIdentifier("listView", "id", context.getPackageName());
            View list = root.findViewById(listId);
            if (list == null || !(list.getParent() instanceof ViewGroup)) return;
            ViewGroup parent = (ViewGroup) list.getParent();
            int layout = context.getResources().getIdentifier("item_text_row", "layout", context.getPackageName());
            if (layout == 0) return;
            View row = android.view.LayoutInflater.from(context).inflate(layout, parent, false);
            row.setId(View.generateViewId());
            android.widget.TextView label = row.findViewById(context.getResources().getIdentifier("leftLabel", "id", context.getPackageName()));
            android.widget.TextView value = row.findViewById(context.getResources().getIdentifier("rightLabel", "id", context.getPackageName()));
            if (label == null || value == null) return;
            label.setText("Detailed reviews only");
            value.setText(enabled() ? "On" : "Off");
            row.setFocusable(true);
            row.setOnClickListener(v -> ReviewFilterPage.open(fragment));
            Class<?> type = Class.forName("androidx.constraintlayout.widget.ConstraintLayout$LayoutParams");
            ViewGroup.LayoutParams listParams = list.getLayoutParams();
            if (!type.isInstance(listParams)) return;
            int height = row.getLayoutParams().height;
            if (height <= 0) height = Math.round(48 * context.getResources().getDisplayMetrics().density);
            ViewGroup.LayoutParams params = (ViewGroup.LayoutParams) type.getConstructor(int.class, int.class).newInstance(0, height);
            type.getField("topToTop").setInt(params, type.getField("topToTop").getInt(listParams));
            type.getField("topToBottom").setInt(params, type.getField("topToBottom").getInt(listParams));
            type.getField("startToStart").setInt(params, 0);
            type.getField("endToEnd").setInt(params, 0);
            parent.addView(row, params);
            type.getField("topToTop").setInt(listParams, -1);
            type.getField("topToBottom").setInt(listParams, row.getId());
            list.setLayoutParams(listParams);
        } catch (Exception ignored) { /* Unsupported request/layout: leave the native filters intact. */ }
    }

    private static Button button(Context context) {
        Button button = new Button(context);
        button.setAllCaps(false);
        button.setMinHeight(Math.round(48 * context.getResources().getDisplayMetrics().density));
        button.setStateListAnimator(null);
        int style = context.getResources().getIdentifier("TextAppearance.Letterboxd.BodyMedium", "style", context.getPackageName());
        if (style != 0) button.setTextAppearance(style);
        android.util.TypedValue ripple = new android.util.TypedValue();
        if (context.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, ripple, true)
                && ripple.resourceId != 0) button.setBackgroundResource(ripple.resourceId);
        return button;
    }

    public static void refresh() {
        for (Session state : new ArrayList<>(sessions.values())) {
            state.budget.reset();
            Fragment fragment = state.fragment.get();
            if (fragment == null || fragment.getView() == null || state.event == null) continue;
            try {
                for (Method method : fragment.getClass().getDeclaredMethods()) {
                    Class<?>[] types = method.getParameterTypes();
                    if (types.length == 2 && types[0] == fragment.getClass()
                            && types[1].getSimpleName().equals("ListLoaderViewEvent")) {
                        method.setAccessible(true);
                        method.invoke(null, fragment, state.event);
                        break;
                    }
                }
            } catch (Exception ignored) { /* Leave the current snapshot in place. */ }
            state.update();
        }
    }

    private static Object call(Object object, String name) throws Exception {
        return ReviewMethods.call(object, name);
    }

    private static final class Session {
        final WeakReference<Fragment> fragment;
        WeakReference<View> root = new WeakReference<>(null);
        WeakReference<Button> more = new WeakReference<>(null);
        Object event;
        boolean error, queued;
        final ReviewPageBudget budget = new ReviewPageBudget();
        final ReviewMetrics metrics = new ReviewMetrics();
        ReviewSnapshot snapshot;
        int visible, hidden;

        Session(Fragment fragment) { this.fragment = new WeakReference<>(fragment); }

        Object loader() throws Exception {
            Fragment owner = fragment.get();
            return owner == null ? null : call(call(owner, "getViewModel"), "getLoader");
        }

        void update() {
            View view = root.get();
            Fragment owner = fragment.get();
            if (view == null || owner == null || !owner.isAdded()) return;
            if (!enabled()) {
                Button next = more.get();
                if (next != null) next.setVisibility(View.GONE);
                return;
            }
            try {
                Object loader = loader();
                boolean end = Boolean.TRUE.equals(call(loader, "isAtEnd"));
                boolean loading = Boolean.TRUE.equals(call(call(loader, "isLoading"), "getValue"));
                boolean needsMore = enabled() && budget.needsMore() && !end && !loading;
                Button next = more.get();
                if (next != null) next.setVisibility(needsMore && (!budget.canRequest() || error) ? View.VISIBLE : View.GONE);
                if (needsMore && !error && budget.canRequest() && owner.isResumed() && event != null) requestNext();
                if (enabled() && visible == 0 && !loading) {
                    int id = view.getResources().getIdentifier("empty_view", "id", view.getContext().getPackageName());
                    View empty = view.findViewById(id);
                    if (empty != null) empty.getClass().getMethod("setHeaderText", String.class)
                            .invoke(empty, end ? "No matching reviews" : "No matches yet");
                }
            } catch (Exception ignored) { /* Never take over native pagination if its shape changes. */ }
        }

        void requestNext() {
            Fragment owner = fragment.get();
            if (owner == null || !owner.isAdded() || !owner.isResumed()) return;
            try {
                Object loader = loader();
                if (Boolean.TRUE.equals(call(loader, "isAtEnd"))
                        || Boolean.TRUE.equals(call(call(loader, "isLoading"), "getValue"))) return;
                budget.requested();
                // Native loading/end guards, cursor advancement, and error rows remain authoritative.
                Method next = loader.getClass().getMethod("getNextPage", Class.forName("kotlin.jvm.functions.Function0"));
                next.invoke(loader, new Object[]{null});
            } catch (Exception ignored) { }
        }
    }
}

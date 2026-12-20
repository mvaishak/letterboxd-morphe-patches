package app.template.extension.settings;

import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import com.google.android.material.tabs.TabLayout;
import java.util.Collections;
import java.util.Set;
import java.util.HashSet;

/** Saved film-page visibility and hooks for stock views that update after initial inflation. */
public final class FilmSections {
    public static final String[] SECTION_KEYS = {
            "description", "histogram", "relationship", "watchedby", "watchlisted",
            "wheretowatch", "showtimes_and_tickets", "statistics", "news", "extra_details",
            "reviewtabs", "related", "similar_to", "recentStories", "openin", "external_ratings"
    };
    public static final String[] SECTION_LABELS = {
            "Description", "Ratings histogram", "Your film activity", "Watched by", "Watchlisted by",
            "Where to Watch", "Showtimes and tickets", "Statistics", "News", "Film details",
            "Reviews", "Related films", "Similar films", "Recent stories", "Open in", "External ratings"
    };
    public static final String[] TAB_KEYS = {"cast", "crew", "details", "genre", "releases", "trivia"};
    public static final String[] TAB_LABELS = {"Cast", "Crew", "Details", "Genre", "Releases", "Trivia"};
    private static final int WATCH_TAG = 0x4d465701;
    private static final int TABS_TAG = 0x4d465702;
    private static final int ORIGINAL_VISIBILITY_TAG = 0x4d465703;

    private FilmSections() {}

    private static final class VisibilityOverride {
        int original;
        int applied;

        VisibilityOverride(int original) {
            this.original = original;
        }
    }

    private static Set<String> hidden(String key) {
        String csv = Prefs.getString(key, "-");
        if ("-".equals(csv)) return Collections.emptySet();
        Set<String> result = new HashSet<>();
        for (String item : csv.split(",")) result.add(item);
        return result;
    }

    public static boolean sectionShown(String key) {
        if (!Prefs.has(Prefs.KEY_FILM_HIDDEN_SECTIONS) && "wheretowatch".equals(key))
            return !Prefs.getBoolean(Prefs.KEY_HIDE_WHERE_TO_WATCH, false);
        return !hidden(Prefs.KEY_FILM_HIDDEN_SECTIONS).contains(key);
    }

    public static boolean tabShown(String key) {
        if (!Prefs.has(Prefs.KEY_FILM_HIDDEN_TABS) && "trivia".equals(key))
            return Prefs.getBoolean(Prefs.KEY_IMDB_TRIVIA, true);
        return !hidden(Prefs.KEY_FILM_HIDDEN_TABS).contains(key);
    }

    public static void save(Set<String> hiddenSections, Set<String> hiddenTabs) {
        Prefs.putString(Prefs.KEY_FILM_HIDDEN_SECTIONS, hiddenSections.isEmpty() ? "-" : String.join(",", hiddenSections));
        Prefs.putString(Prefs.KEY_FILM_HIDDEN_TABS, hiddenTabs.isEmpty() ? "-" : String.join(",", hiddenTabs));
        Prefs.putBoolean(Prefs.KEY_HIDE_WHERE_TO_WATCH, !sectionShown("wheretowatch"));
        Prefs.putBoolean(Prefs.KEY_IMDB_TRIVIA, tabShown("trivia"));
    }

    public static void bindPage(View root) {
        if (root == null || root.getTag(WATCH_TAG) != null) return;
        root.setTag(WATCH_TAG, Boolean.TRUE);
        ViewTreeObserver.OnGlobalLayoutListener listener = () -> applyPage(root);
        root.getViewTreeObserver().addOnGlobalLayoutListener(listener);
        root.post(() -> applyPage(root));
    }

    private static void applyPage(View root) {
        boolean editing = FilmSectionsEditor.active();
        for (String key : SECTION_KEYS) {
            if ("external_ratings".equals(key) || "wheretowatch".equals(key)) continue;
            int id = root.getResources().getIdentifier("film_" + key, "id", root.getContext().getPackageName());
            View section = id == 0 ? null : root.findViewById(id);
            if (section != null)
                overrideVisibility(section, !editing && !sectionShown(key) ? View.GONE : null);
        }
        if (editing) FilmSectionsEditor.applyPage(root);
    }

    static void overrideVisibility(View view, Integer override) {
        VisibilityOverride state = (VisibilityOverride) view.getTag(ORIGINAL_VISIBILITY_TAG);
        int current = view.getVisibility();
        if (override == null) {
            if (state != null) {
                view.setTag(ORIGINAL_VISIBILITY_TAG, null);
                if (current == state.applied && current != state.original)
                    view.setVisibility(state.original);
            }
            return;
        }
        if (state == null) {
            if (current == override) return;
            state = new VisibilityOverride(current);
            view.setTag(ORIGINAL_VISIBILITY_TAG, state);
        } else if (current != state.applied) {
            state.original = current;
        }
        state.applied = override;
        if (current != override) view.setVisibility(override);
    }

    public static void bindTabs(View root) {
        if (root == null || root.getTag(TABS_TAG) != null) return;
        root.setTag(TABS_TAG, Boolean.TRUE);
        int id = root.getResources().getIdentifier("extra_details_tabs", "id", root.getContext().getPackageName());
        View found = id == 0 ? null : root.findViewById(id);
        if (!(found instanceof TabLayout)) return;
        TabLayout tabs = (TabLayout) found;
        tabs.getViewTreeObserver().addOnGlobalLayoutListener(() -> applyTabs(tabs));
        tabs.post(() -> applyTabs(tabs));
    }

    private static void applyTabs(TabLayout tabs) {
        if (FilmSectionsEditor.active()) {
            if (tabs.getChildAt(0) instanceof ViewGroup) {
                ViewGroup strip = (ViewGroup) tabs.getChildAt(0);
                for (int i = 0; i < strip.getChildCount(); i++)
                    overrideVisibility(strip.getChildAt(i), null);
            }
            View parent = (View) tabs.getParent();
            View details = parent == null ? null : (View) parent.getParent();
            if (details != null) FilmSectionsEditor.applyTabs(details, tabs);
            return;
        }
        if (!(tabs.getChildAt(0) instanceof ViewGroup)) return;
        ViewGroup strip = (ViewGroup) tabs.getChildAt(0);
        int first = -1;
        for (int i = 0; i < tabs.getTabCount(); i++) {
            TabLayout.Tab tab = tabs.getTabAt(i);
            CharSequence label = tab == null ? null : tab.getText();
            boolean show = label == null || tabShown(label.toString().toLowerCase(java.util.Locale.ROOT));
            if (show && first < 0) first = i;
            if (i < strip.getChildCount()) {
                View child = strip.getChildAt(i);
                overrideVisibility(child, show ? null : View.GONE);
            }
        }
        if (first < 0 && tabs.getTabCount() > 0 && strip.getChildCount() > 0) {
            strip.getChildAt(0).setVisibility(View.VISIBLE);
            first = 0;
        }
        int selected = tabs.getSelectedTabPosition();
        if (first >= 0 && selected >= 0 && selected < strip.getChildCount()
                && strip.getChildAt(selected).getVisibility() == View.GONE)
            tabs.selectTab(tabs.getTabAt(first));
    }

    public static void refreshEditor(View root) {
        if (!FilmSectionsEditor.active()) return;
        applyPage(root);
        int id = root.getResources().getIdentifier("extra_details_tabs", "id", root.getContext().getPackageName());
        View found = id == 0 ? null : root.findViewById(id);
        if (found instanceof TabLayout) {
            applyTabs((TabLayout) found);
        }
    }
}

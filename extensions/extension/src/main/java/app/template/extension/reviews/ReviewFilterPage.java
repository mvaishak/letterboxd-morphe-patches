package app.template.extension.reviews;

import android.content.Context;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.NavGraph;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.FragmentNavigator;
import androidx.navigation.fragment.NavHostFragment;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import app.template.extension.settings.Prefs;
import app.template.extension.settings.AccentPresets;
import app.template.extension.settings.SurfaceColors;

/** A destination inside Letterboxd's own filter navigation graph, using its native layouts. */
public final class ReviewFilterPage extends Fragment {
    static final String ROUTE = "morphe/review-filter";
    private static final String[] MODES = {"words", "sentences", "both"};
    private boolean enabled;
    private String mode, words, sentences;
    private View[] choices;
    private TextInputLayout wordField, sentenceField;

    /** Called before setGraph, including during restoration of the native filter activity. */
    public static void register(NavController controller, NavGraph graph) {
        FragmentNavigator navigator = controller.getNavigatorProvider().getNavigator(FragmentNavigator.class);
        FragmentNavigator.Destination destination = navigator.createDestination();
        destination.setRoute(ROUTE);
        destination.setClassName(ReviewFilterPage.class.getName());
        graph.addDestination(destination);
    }

    public static void open(Fragment owner) {
        NavController controller = NavHostFragment.findNavController(owner);
        androidx.navigation.NavDestination destination = controller.getGraph().findNode(ROUTE);
        if (destination == null || owner.getParentFragmentManager().isStateSaved()) return;
        Context context = owner.requireContext();
        NavOptions.Builder options = new NavOptions.Builder().setLaunchSingleTop(true);
        int enter = resource(context, "nav_enter", "anim");
        int exit = resource(context, "nav_exit", "anim");
        int popEnter = resource(context, "nav_pop_enter", "anim");
        int popExit = resource(context, "nav_pop_exit", "anim");
        if (android.animation.ValueAnimator.areAnimatorsEnabled()
                && enter != 0 && exit != 0 && popEnter != 0 && popExit != 0) {
            options.setEnterAnim(enter).setExitAnim(exit).setPopEnterAnim(popEnter).setPopExitAnim(popExit);
        }
        controller.navigate(destination.getId(), null, options.build());
    }

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        Prefs.load(requireContext());
        enabled = saved == null ? ReviewFilter.enabled() : saved.getBoolean("enabled");
        mode = saved == null ? Prefs.getString(ReviewFilter.MODE, "words") : saved.getString("mode", "words");
        if (!"sentences".equals(mode) && !"both".equals(mode)) mode = "words";
        words = saved == null ? Integer.toString(ReviewFilter.minWords()) : saved.getString("words", "50");
        sentences = saved == null ? Integer.toString(ReviewFilter.minSentences()) : saved.getString("sentences", "3");
    }

    @Override public View onCreateView(LayoutInflater inflater, ViewGroup parent, Bundle saved) {
        return inflater.inflate(resource(requireContext(), "fragment_filter", "layout"), parent, false);
    }

    @Override public void onViewCreated(View root, Bundle saved) {
        Context context = root.getContext();
        MaterialToolbar toolbar = root.findViewById(resource(context, "toolbar", "id"));
        toolbar.setTitle("Review filter");
        toolbar.inflateMenu(resource(context, "save", "menu"));
        toolbar.setNavigationOnClickListener(v -> back());
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() != resource(context, "action_save", "id")) return false;
            save();
            return true;
        });

        View list = root.findViewById(resource(context, "listView", "id"));
        ViewGroup container = (ViewGroup) list.getParent();
        int index = container.indexOfChild(list);
        ViewGroup.LayoutParams params = list.getLayoutParams();
        container.removeView(list);
        ScrollView scroll = new ScrollView(context);
        scroll.setId(list.getId());
        scroll.setFillViewport(true);
        container.addView(scroll, index, params);
        LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(column, new ScrollView.LayoutParams(-1, -2));

        View toggleRow = row(column, "item_text_switcher_row");
        label(toggleRow, "leftLabel").setText("Detailed reviews only");
        CompoundButton toggle = toggleRow.findViewById(resource(context, "fadeWatchedSwitch", "id"));
        toggle.setContentDescription("Detailed reviews only");
        if (toggle instanceof androidx.appcompat.widget.SwitchCompat) {
            int accent = 0xFF000000 | AccentPresets.previewColor(context,
                    Prefs.getString(Prefs.KEY_THEME_ACCENT, AccentPresets.defaultAccent(context)),
                    Prefs.getString(Prefs.KEY_THEME_ACCENT_HEX, ""));
            int neutral = SurfaceColors.secondaryText(context);
            // The native checked tint uses a dim accent; its off tint is fixed orange.
            // Keep the host switch/track, with the same readable selection color as Mods.
            ((androidx.appcompat.widget.SwitchCompat) toggle).setThumbTintList(
                    new android.content.res.ColorStateList(
                            new int[][]{{-android.R.attr.state_enabled}, {android.R.attr.state_checked}, {}},
                            new int[]{(neutral & 0x00FFFFFF) | 0x61000000,
                                    AccentPresets.readableText(accent, SurfaceColors.elevated(context)), neutral}));
        }
        toggle.setChecked(enabled);
        toggle.setOnCheckedChangeListener((button, checked) -> enabled = checked);
        toggleRow.setOnClickListener(v -> toggle.setChecked(!toggle.isChecked()));

        heading(column, "FILTER BY");
        choices = new View[3];
        String[] labels = {"Minimum word count", "Minimum sentence count", "Both"};
        for (int i = 0; i < choices.length; i++) {
            final String value = MODES[i];
            View choice = row(column, "item_check_row");
            label(choice, "leftLabel").setText(labels[i]);
            choice.setFocusable(true);
            choice.setContentDescription(labels[i]);
            choice.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
            choice.findViewById(resource(context, "checkmark", "id"))
                    .setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            choice.setAccessibilityDelegate(new View.AccessibilityDelegate() {
                @Override public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo info) {
                    super.onInitializeAccessibilityNodeInfo(host, info);
                    info.setClassName("android.widget.RadioButton");
                    info.setCheckable(true);
                    info.setChecked(value.equals(mode));
                }
            });
            choice.setOnClickListener(v -> { mode = value; updateChoices(); });
            choices[i] = choice;
        }
        heading(column, "MINIMUM LENGTH");
        wordField = number(column, "Minimum words", words, "1–10000", true);
        sentenceField = number(column, "Minimum sentences", sentences, "1–100", false);
        View hint = row(column, "item_hint_row");
        label(hint, "hint_label").setText("Reviews with shortened or unavailable text stay visible.");
        updateChoices();
        try {
            Class.forName("com.letterboxd.letterboxd.helpers.WindowInsetExtensionsKt")
                    .getMethod("addNavigationBarPadding", View.class).invoke(null, scroll);
        } catch (ReflectiveOperationException ignored) { }
    }

    private void updateChoices() {
        if (choices == null) return;
        for (int i = 0; i < choices.length; i++) {
            boolean selected = MODES[i].equals(mode);
            choices[i].setSelected(selected);
            choices[i].findViewById(resource(requireContext(), "checkmark", "id"))
                    .setVisibility(selected ? View.VISIBLE : View.INVISIBLE);
        }
        wordField.setVisibility("sentences".equals(mode) ? View.GONE : View.VISIBLE);
        sentenceField.setVisibility("words".equals(mode) ? View.GONE : View.VISIBLE);
    }

    private void save() {
        int wordCount = ReviewFilterRules.threshold(words, -1, 10000);
        int sentenceCount = ReviewFilterRules.threshold(sentences, -1, 100);
        if (!"sentences".equals(mode) && wordCount < 0) {
            wordField.setError("Enter a number from 1 to 10000");
            wordField.getEditText().requestFocus();
            return;
        }
        if (!"words".equals(mode) && sentenceCount < 0) {
            sentenceField.setError("Enter a number from 1 to 100");
            sentenceField.getEditText().requestFocus();
            return;
        }
        Prefs.putBoolean(ReviewFilter.ENABLED, enabled);
        Prefs.putString(ReviewFilter.MODE, mode);
        Prefs.putString(ReviewFilter.WORDS, Integer.toString(wordCount < 0 ? ReviewFilter.minWords() : wordCount));
        Prefs.putString(ReviewFilter.SENTENCES, Integer.toString(sentenceCount < 0 ? ReviewFilter.minSentences() : sentenceCount));
        ReviewFilter.refresh();
        back();
    }

    private void back() {
        View view = getView();
        if (view != null) {
            InputMethodManager keyboard = (InputMethodManager) requireContext().getSystemService(Context.INPUT_METHOD_SERVICE);
            if (keyboard != null) keyboard.hideSoftInputFromWindow(view.getWindowToken(), 0);
        }
        if (!NavHostFragment.findNavController(this).popBackStack()) requireActivity().finish();
    }

    private TextInputLayout number(LinearLayout column, String title, String value, String range, boolean isWords) {
        Context context = column.getContext();
        TextInputLayout field = new TextInputLayout(context);
        field.setHint(title);
        field.setHelperText(range);
        TextInputEditText input = new TextInputEditText(field.getContext());
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setSingleLine(true);
        input.setSaveEnabled(false); // Draft restoration is explicit, including invalid input.
        input.setText(value);
        field.addView(input, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(dp(context, 16), dp(context, 12), dp(context, 16), dp(context, 12));
        column.addView(field, params);
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (isWords) words = s.toString(); else sentences = s.toString();
                field.setError(null);
            }
            @Override public void afterTextChanged(Editable value) { }
        });
        return field;
    }

    private static View row(LinearLayout column, String layout) {
        View row = LayoutInflater.from(column.getContext()).inflate(resource(column.getContext(), layout, "layout"), column, false);
        row.setMinimumHeight(dp(column.getContext(), 48));
        column.addView(row);
        return row;
    }

    private static TextView label(View row, String name) {
        return row.findViewById(resource(row.getContext(), name, "id"));
    }

    private static void heading(LinearLayout column, String text) {
        label(row(column, "item_text_header"), "leftLabel").setText(text);
    }

    private static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    private static int resource(Context context, String name, String type) {
        return context.getResources().getIdentifier(name, type, context.getPackageName());
    }

    @Override public void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putBoolean("enabled", enabled);
        out.putString("mode", mode);
        out.putString("words", words);
        out.putString("sentences", sentences);
    }

    @Override public void onDestroyView() {
        choices = null;
        wordField = sentenceField = null;
        super.onDestroyView();
    }
}

package app.template.extension.reviews;

import android.content.Context;
import android.text.InputType;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import app.template.extension.settings.Prefs;

/** Shared by Mods and the full review list. Changes apply to loaded snapshots immediately. */
public final class ReviewFilterDialog {
    private ReviewFilterDialog() {}

    public static void show(Context context) {
        Prefs.load(context);
        int overlay = context.getResources().getIdentifier("ThemeOverlay.Letterboxd.MaterialAlertDialog", "style", context.getPackageName());
        int hostTheme = context.getResources().getIdentifier("Theme.Letterboxd", "style", context.getPackageName());
        Context host = hostTheme == 0 ? context : new android.view.ContextThemeWrapper(context, hostTheme);
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(host, overlay);
        Context themed = builder.getContext();
        int padding = Math.round(24 * themed.getResources().getDisplayMetrics().density);
        LinearLayout form = new LinearLayout(themed);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(padding, 0, padding, padding / 2);
        TextView explanation = new TextView(themed);
        explanation.setText("Hide reviews below your chosen length in full film and member review lists. "
                + "Short reviews can still be insightful. Reviews with truncated or unavailable text stay visible.");
        form.addView(explanation);
        CheckBox enabled = new CheckBox(themed);
        enabled.setText("Detailed reviews only");
        enabled.setChecked(ReviewFilter.enabled());
        form.addView(enabled);
        RadioGroup mode = new RadioGroup(themed);
        String[] values = {"words", "sentences", "both"};
        String[] labels = {"Minimum word count", "Minimum sentence count", "Both"};
        String saved = Prefs.getString(ReviewFilter.MODE, "words");
        for (int i = 0; i < values.length; i++) {
            RadioButton choice = new RadioButton(themed);
            choice.setId(View.generateViewId());
            choice.setText(labels[i]);
            choice.setTag(values[i]);
            mode.addView(choice);
            if (values[i].equals(saved)) mode.check(choice.getId());
        }
        if (mode.getCheckedRadioButtonId() == -1) mode.check(mode.getChildAt(0).getId());
        form.addView(mode);
        EditText words = number(themed, form, "Minimum words (1–10000)", ReviewFilter.minWords());
        EditText sentences = number(themed, form, "Minimum sentences (1–100)", ReviewFilter.minSentences());
        Runnable update = () -> {
            RadioButton selected = mode.findViewById(mode.getCheckedRadioButtonId());
            String value = (String) selected.getTag();
            words.setEnabled(enabled.isChecked() && !"sentences".equals(value));
            sentences.setEnabled(enabled.isChecked() && !"words".equals(value));
        };
        enabled.setOnCheckedChangeListener((button, checked) -> update.run());
        mode.setOnCheckedChangeListener((group, id) -> update.run());
        update.run();
        ScrollView scroll = new ScrollView(themed);
        scroll.addView(form);
        AlertDialog dialog = builder.setTitle("Review filter").setView(scroll)
                .setNegativeButton("Cancel", null).setPositiveButton("Apply", null).create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            RadioButton selected = mode.findViewById(mode.getCheckedRadioButtonId());
            String value = (String) selected.getTag();
            int wordCount = ReviewFilterRules.threshold(words.getText().toString(), -1, 10000);
            int sentenceCount = ReviewFilterRules.threshold(sentences.getText().toString(), -1, 100);
            if (words.isEnabled() && wordCount < 0) { words.setError("Enter a number from 1 to 10000"); return; }
            if (sentences.isEnabled() && sentenceCount < 0) { sentences.setError("Enter a number from 1 to 100"); return; }
            Prefs.putString(ReviewFilter.MODE, value);
            Prefs.putString(ReviewFilter.WORDS, Integer.toString(wordCount < 0 ? ReviewFilter.minWords() : wordCount));
            Prefs.putString(ReviewFilter.SENTENCES, Integer.toString(sentenceCount < 0 ? ReviewFilter.minSentences() : sentenceCount));
            Prefs.putBoolean(ReviewFilter.ENABLED, enabled.isChecked());
            dialog.dismiss();
            ReviewFilter.refresh();
        }));
        dialog.show();
    }

    private static EditText number(Context context, LinearLayout form, String label, int value) {
        TextView title = new TextView(context);
        title.setText(label);
        title.setId(View.generateViewId());
        form.addView(title);
        EditText field = new EditText(context);
        field.setId(View.generateViewId());
        title.setLabelFor(field.getId());
        field.setInputType(InputType.TYPE_CLASS_NUMBER);
        field.setSingleLine(true);
        field.setText(Integer.toString(value));
        form.addView(field);
        return field;
    }
}

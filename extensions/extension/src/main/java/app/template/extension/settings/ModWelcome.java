package app.template.extension.settings;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.style.ClickableSpan;
import android.text.style.ForegroundColorSpan;
import android.text.style.LeadingMarginSpan;
import android.text.style.StyleSpan;
import android.view.View;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * One-time "what's new" dialog, shown once after each patch. Injected into
 * {@code MainActivity.onResume} (not {@code onCreate}) so it fires after the splash / login flow,
 * and it is only marked seen once the user actually dismisses it.
 *
 * <p>Per release: prepend the changes since the preceding version to the bundled history,
 * retain five versions, and bump {@link #BUILD}. CI stamps the actual release version.
 * {@link #FOOTER} and its general releases link are permanent.
 */
public final class ModWelcome {

    private ModWelcome() {}

    /** Bump whenever the release history changes so returning users see it once more. */
    private static final int BUILD = 27;
    private static final String KEY = "welcome_build";

    private static final String TITLE = "What's new";

    private static final String RELEASES_URL =
            "https://github.com/mvaishak/letterboxd-morphe-patches/releases";

    private static final String HISTORY_ASSET = "morphe/whats-new.json";
    private static volatile UpdateHistory history;

    private static UpdateHistory history(Context context) throws Exception {
        UpdateHistory value = history;
        if (value != null) return value;
        try (InputStream input = context.getAssets().open(HISTORY_ASSET);
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int size;
            while ((size = input.read(buffer)) != -1) output.write(buffer, 0, size);
            value = UpdateHistory.parse(new String(output.toByteArray(), StandardCharsets.UTF_8));
        }
        history = value;
        return value;
    }

    private static String marker(Context context) {
        try {
            UpdateHistory value = history(context);
            return BUILD + ":" + value.version + (value.pending ? ":preview" : "");
        } catch (Exception ignored) {
            return String.valueOf(BUILD);
        }
    }

    private static String body(Context context) {
        try {
            return history(context).text;
        } catch (Exception ignored) {
            return "Update history couldn’t be loaded. You can view all releases below.";
        }
    }

    /** Permanent closer — every release. New-to-this-version users still need this. */
    private static final String FOOTER =
            "View all releases (Stable & Dev):\n" + RELEASES_URL;

    private static volatile boolean shown = false;
    private static volatile boolean scheduled = false;

    static void open(Context context) {
        show(context, null);
    }

    private static void show(Context context, Runnable onDismiss) {
        ModDialog.show(context, TITLE, format(context), "Got it", null, null, null, onDismiss);
    }

    /** Injected at the top of {@code MainActivity.onResume} (fires repeatedly — guarded). */
    public static void maybeShow(final Activity activity) {
        try {
            if (shown || scheduled || activity == null) return;
            Prefs.load(activity);
            final String marker = marker(activity);
            if (marker.equals(Prefs.getString(KEY, ""))) {
                shown = true;
                return;
            }

            scheduled = true;
            activity.getWindow().getDecorView().postDelayed(new Runnable() {
                @Override
                public void run() {
                    try {
                        if (shown) return;
                        if (activity.isFinishing() || activity.isDestroyed()) {
                            scheduled = false; // a later onResume (real MainActivity) retries
                            return;
                        }
                        shown = true;
                        show(activity, () -> Prefs.putString(KEY, marker));
                    } catch (Throwable t) {
                        scheduled = false;
                    }
                }
            }, 2200L);
        } catch (Throwable ignored) {
        }
    }

    /**
     * Builds the styled dialog text: a line that has bullets under it becomes a bold white
     * heading; bullet lines get a hanging indent so wrapped text lines up under the first word.
     * Markdown headings are styled too. Ends with the releases footer and tappable URL.
     */
    private static CharSequence format(Context ctx) {
        String body = body(ctx);
        try {
            float d = ctx.getResources().getDisplayMetrics().density;
            int hang = Math.round(16 * d);

            String[] lines = body.split("\n", -1);
            SpannableStringBuilder sb = new SpannableStringBuilder();
            for (int i = 0; i < lines.length; i++) {
                String line = lines[i];
                boolean heading = line.startsWith("## ");
                if (line.startsWith("### ")) {
                    heading = true;
                    line = line.substring(4);
                } else if (heading) {
                    line = line.substring(3);
                }
                if (line.startsWith("- ")) line = "•  " + line.substring(2);
                int start = sb.length();
                sb.append(line);
                if (i < lines.length - 1) sb.append('\n');
                int end = start + line.length();
                if (line.startsWith("•")) {
                    sb.setSpan(new LeadingMarginSpan.Standard(0, hang), start, end,
                            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                } else if (heading || (!line.isEmpty() && i + 1 < lines.length && lines[i + 1].startsWith("•"))) {
                    sb.setSpan(new StyleSpan(Typeface.BOLD), start, end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                    sb.setSpan(new ForegroundColorSpan(0xFFFFFFFF), start, end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
            }

            sb.append("\n\n");
            int footerStart = sb.length();
            sb.append("View all releases (Stable & Dev):");
            sb.setSpan(new StyleSpan(Typeface.BOLD), footerStart, sb.length(),
                    Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            sb.append('\n');
            int linkStart = sb.length();
            sb.append(RELEASES_URL);
            sb.setSpan(new ClickableSpan() {
                @Override public void onClick(View widget) {
                    try {
                        widget.getContext().startActivity(
                                new Intent(Intent.ACTION_VIEW, Uri.parse(RELEASES_URL))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                    } catch (Throwable ignored) {
                    }
                }
            }, linkStart, sb.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            return sb;
        } catch (Throwable t) {
            return body + "\n\n" + FOOTER;
        }
    }
}

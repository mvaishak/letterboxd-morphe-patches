package app.template.extension.settings;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.HashSet;
import java.util.Set;

/** Local release history, newest first. The full archive stays on GitHub. */
final class UpdateHistory {
    static final int LIMIT = 5;
    final String version;
    final boolean pending;
    final String text;

    private UpdateHistory(String version, boolean pending, String text) {
        this.version = version;
        this.pending = pending;
        this.text = text;
    }

    static UpdateHistory parse(String json) throws JSONException {
        JSONObject root = new JSONObject(json);
        if (root.getInt("format") != 1) throw new JSONException("Unsupported release history format");
        JSONArray entries = root.getJSONArray("entries");
        if (entries.length() == 0) throw new JSONException("Empty release history");
        StringBuilder text = new StringBuilder();
        Set<String> versions = new HashSet<>();
        int count = Math.min(LIMIT, entries.length());
        for (int i = 0; i < count; i++) {
            JSONObject entry = entries.getJSONObject(i);
            String version = entry.getString("version");
            if (!version.matches("[0-9]+\\.[0-9]+\\.[0-9]+(?:-[0-9A-Za-z.-]+)?(?:\\+[0-9A-Za-z.-]+)?")
                    || !versions.add(version)) throw new JSONException("Invalid or duplicate version");
            if (entry.optBoolean("pending", false) && i != 0) throw new JSONException("Historical draft");
            if (i > 0) text.append("\n\n");
            text.append("## v").append(version);
            if (entry.optBoolean("pending", false)) text.append(" (preview)");
            JSONArray changes = entry.getJSONArray("changes");
            if (changes.length() == 0 || changes.length() > 6) throw new JSONException("Invalid change count");
            for (int j = 0; j < changes.length(); j++) {
                String change = changes.getString(j).trim();
                if (change.isEmpty() || change.indexOf('\n') >= 0 || change.indexOf('\r') >= 0)
                    throw new JSONException("Invalid release change");
                text.append("\n•  ").append(change);
            }
        }
        String instructions = root.getString("instructions").trim();
        if (instructions.isEmpty()) throw new JSONException("Missing Mods instructions");
        text.append("\n\n").append(instructions);
        JSONObject current = entries.getJSONObject(0);
        return new UpdateHistory(current.getString("version"), current.optBoolean("pending", false), text.toString());
    }
}

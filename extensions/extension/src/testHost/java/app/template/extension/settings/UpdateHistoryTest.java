package app.template.extension.settings;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

public final class UpdateHistoryTest {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static JSONObject fixture(int count) throws JSONException {
        JSONArray entries = new JSONArray();
        for (int i = count; i > 0; i--) {
            entries.put(new JSONObject().put("version", i + ".0.0")
                    .put("changes", new JSONArray().put("Change " + i)));
        }
        return new JSONObject().put("format", 1).put("instructions", "Open Mods here.").put("entries", entries);
    }

    private static void invalid(JSONObject root) throws JSONException {
        try {
            UpdateHistory.parse(root.toString());
            throw new AssertionError("Invalid history accepted");
        } catch (JSONException expected) { }
    }

    public static void main(String[] args) throws Exception {
        String json = new String(Files.readAllBytes(Paths.get(args[0])), StandardCharsets.UTF_8);
        UpdateHistory actual = UpdateHistory.parse(json);
        check(actual.version.equals("3.3.0-dev.1") && actual.pending, "Preview version preserved");
        check(actual.text.split("## v", -1).length - 1 == 5, "Five version headings");
        check(actual.text.contains("## v3.2.0-dev.4"), "Fifth version available");
        check(actual.text.split("To open Letterboxd Mods", -1).length - 1 == 1, "Instructions only once");
        UpdateHistory clipped = UpdateHistory.parse(fixture(6).toString());
        check(clipped.text.split("## v", -1).length - 1 == 5, "Runtime caps a longer asset at five");
        check(!clipped.text.contains("## v1.0.0"), "Oldest extra entry omitted");
        JSONObject wrong = fixture(2); wrong.put("format", 2); invalid(wrong);
        wrong = fixture(2); wrong.getJSONArray("entries").getJSONObject(1).put("version", "2.0.0"); invalid(wrong);
        wrong = fixture(2); wrong.getJSONArray("entries").getJSONObject(1).put("pending", true); invalid(wrong);
        wrong = fixture(2); wrong.getJSONArray("entries").getJSONObject(0).put("changes", new JSONArray()); invalid(wrong);
        System.out.println("Update history: five-version rendering, preview marker, instructions and invalid-data checks passed");
    }
}
